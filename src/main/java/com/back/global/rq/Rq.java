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
        cookie.setHttpOnly(true);                    // 자바스크립트(XSS)로 읽을 수 없게
        cookie.setDomain("localhost");               // 이 도메인으로 가는 요청에만 전송 (강의 실습 기준, 배포 시 실제 도메인으로)
        cookie.setSecure(true);                      // HTTPS 요청에만 전송 (localhost는 브라우저가 예외로 허용)
        cookie.setAttribute("SameSite", "Strict");   // 다른 사이트에서 시작된 요청에는 전송하지 않음 (CSRF 방어)

        // 값이 없으면 쿠키 삭제, 있으면 1년 유지 (MaxAge를 안 주면 브라우저를 닫을 때 사라지는 세션 쿠키)
        if (value.isBlank()) cookie.setMaxAge(0);
        else cookie.setMaxAge(60 * 60 * 24 * 365);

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
