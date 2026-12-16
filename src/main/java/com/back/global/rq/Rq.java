package com.back.global.rq;

import com.back.domain.member.member.entity.Member;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import com.back.global.security.SecurityUser;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class Rq {
    private final HttpServletRequest req;
    private final HttpServletResponse res;

    // 필터가 SecurityContext에 등록한 principal(SecurityUser)로부터 회원을 복원한다.
    // SecurityContext가 이미 요청(스레드)마다 따로 관리되므로 Rq는 상태가 없고, 다시 싱글톤이어도 된다.
    // 비로그인 요청이면 null.
    public Member getActor() {
        return Optional.ofNullable(
                        SecurityContextHolder
                                .getContext()
                                .getAuthentication()
                )
                .map(Authentication::getPrincipal)
                .filter(principal -> principal instanceof SecurityUser)
                .map(principal -> (SecurityUser) principal)
                .map(securityUser -> new Member(securityUser.getId(), securityUser.getUsername(), securityUser.getName()))
                .orElse(null);
    }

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
