package com.back.global.rq;

import com.back.domain.member.member.entity.Member;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

import java.util.Arrays;
import java.util.Optional;

@RequestScope
@Component
@RequiredArgsConstructor
public class Rq {
    private final HttpServletRequest req;
    private final HttpServletResponse res;

    // 요청마다 CustomAuthenticationFilter가 인증한 회원을 넣어준다. 요청마다 값이 달라야 하므로 @RequestScope가 필수.
    @Getter
    @Setter
    private Member actor;

    public void setHeader(String name, String value) {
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

    public String getCookie(String name, String defaultValue) {
        return Optional.ofNullable(req.getCookies())
                .flatMap(cookies -> Arrays.stream(cookies)
                        .filter(cookie -> cookie.getName().equals(name))
                        .map(Cookie::getValue)
                        .filter(value -> !value.isBlank())
                        .findFirst()
                ).orElse(defaultValue);
    }

    public String getHeader(String name, String defaultValue) {
        return Optional
                .ofNullable(req.getHeader(name))
                .filter(headerValue -> !headerValue.isBlank())
                .orElse(defaultValue);
    }

    public void deleteCookie(String name) {
        setCookie(name,null);
    }
}
