package com.back.global.rq;

import com.back.domain.member.member.entity.Member;
import com.back.domain.member.member.service.MemberService;
import com.back.global.exception.ServiceException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class Rq {
    private final MemberService memberService;
    private final HttpServletRequest req;
    private final HttpServletResponse res;

    public Member getActor() {
        String apiKey;
        String accessToken;

        String headerAuthorization = getHeader("Authorization", "");

        if (!headerAuthorization.isBlank()) {
            if (!headerAuthorization.startsWith("Bearer "))
                throw new ServiceException("401-2", "Authorization 헤더가 Bearer 형식이 아닙니다.");
//            apiKey = headerAuthorization.substring("Bearer ".length()).trim();
            String [] headerAuthorizationBits = headerAuthorization.split(" ", 3);
            apiKey = headerAuthorizationBits[1];
            accessToken = headerAuthorizationBits.length == 3 ? headerAuthorizationBits[2] : "";
        } else {
            apiKey = getCookie("apiKey", "");
            accessToken = getCookie("accessToken", "");
        }

        if (apiKey.isBlank()) throw new ServiceException("401-1", "로그인 후 이용해주세요.");

        Member member = null;
        boolean isAccessTokenExists = !accessToken.isBlank();
        boolean isAccessTokenValid = false;

        if (isAccessTokenExists) {
            Map<String, Object> payload = memberService.payload(accessToken);
            if (payload != null) {
                int id = (int) payload.get("id");

                String username = (String) payload.get("username");
                String name = (String) payload.get("name");
                member = new Member(id, username, name);
                isAccessTokenValid  = true;
            }
        }

        if (member == null) {
            member = memberService.findByApiKey(apiKey).orElseThrow(
                    () -> new ServiceException("401-3", "API 키가 유효하지 않습니다.")
            );
        }

        if (isAccessTokenExists && !isAccessTokenValid) {
            String actorAccessToken = memberService.genAccessToken(member);

            setCookie("accessToken", actorAccessToken);
            setHeader("Authorization", actorAccessToken);
        }

        return member;
    }

    private void setHeader(String name, String value) {
        if (value == null) value = "";
        if (value.isBlank()) {
            req.removeAttribute(name);
        } else {
            res.setHeader(name, value);
        }
    }

    public void setCookie(String name, String value) {
        if (value == null) { value = ""; }

        Cookie cookie = new Cookie(name, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);

        if (value.isBlank()) {
            cookie.setMaxAge(0);
        }

        res.addCookie(cookie);
    }

    private String getCookie(String name, String defaultValue) {
        return Optional.ofNullable(req.getCookies())
                .flatMap(cookies -> Arrays.stream(cookies)
                        .filter(cookie -> cookie.getName().equals(name))
                        .map(Cookie::getValue)
                        .filter(value -> !value.isBlank())
                        .findFirst()
                ).orElse(defaultValue);
    }

    private String getHeader(String name, String defaultValue) {
        return Optional
                .ofNullable(req.getHeader(name))
                .filter(headerValue -> !headerValue.isBlank())
                .orElse(defaultValue);
    }

    public void deleteCookie(String name) {
        setCookie(name,null);
    }


}
