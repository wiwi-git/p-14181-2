package com.back.global.security;

import com.back.global.rsData.RsData;
import com.back.standard.util.Ut;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {
    private final CustomAuthenticationFilter customAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http
                .authorizeHttpRequests(
                        auth -> auth
                                // 로그인 없이 볼 수 있는 조회 API
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/api/*/posts",
                                        "/api/*/posts/{id:\\d+}",
                                        "/api/*/posts/{postId:\\d+}/comments",
                                        "/api/*/posts/{postId:\\d+}/comments/{id:\\d+}"
                                ).permitAll()
                                // 로그인, 로그아웃, 회원가입은 로그인 전에 쓰는 API
                                .requestMatchers(
                                        "/api/*/members/login",
                                        "/api/*/members/logout"
                                ).permitAll()
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/api/*/members"
                                ).permitAll()
                                // 위에 있는 룰이 먼저 적용된다.
                                .requestMatchers("/api/*/adm/**").hasRole("ADMIN")
                                // 나머지 API는 모두 로그인 필요
                                .requestMatchers("/api/*/**").authenticated()
                                // API가 아닌 요청(홈, h2-console, swagger 등)은 허용
                                .anyRequest().permitAll()
                )
                .headers(
                        headers -> headers
                                .frameOptions(
                                        HeadersConfigurer.FrameOptionsConfig::sameOrigin
                                )
                )
                .csrf(AbstractHttpConfigurer::disable)
                // REST API 방식에서는 쓰지 않는 기능들. 꺼두지 않아도 동작은 하지만, 안 쓴다는 걸 명시하면 읽기 좋다.
                .formLogin(AbstractHttpConfigurer::disable)          // 기본 로그인 폼(/login) 안 씀, 로그인은 우리 API
                .logout(AbstractHttpConfigurer::disable)             // 기본 /logout 안 씀, 로그아웃도 우리 API
                .httpBasic(AbstractHttpConfigurer::disable)          // 매 요청 아이디:비번을 헤더로 보내는 Basic 인증 안 씀
                .sessionManagement(AbstractHttpConfigurer::disable)  // 세션으로 로그인 상태를 기억하지 않음(stateless)
                .addFilterBefore(customAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                // 시큐리티가 인증/인가에 실패했을 때의 응답을 우리 RsData 양식에 맞춘다.
                .exceptionHandling(
                        exceptionHandling -> exceptionHandling
                                .authenticationEntryPoint(
                                        (request, response, authException) -> {
                                            response.setContentType("application/json;charset=UTF-8");

                                            response.setStatus(401);
                                            response.getWriter().write(
                                                    Ut.json.toString(
                                                            new RsData<Void>(
                                                                    "401-1",
                                                                    "로그인 후 이용해주세요."
                                                            )
                                                    )
                                            );
                                        }
                                )
                                .accessDeniedHandler(
                                        (request, response, accessDeniedException) -> {
                                            response.setContentType("application/json;charset=UTF-8");

                                            response.setStatus(403);
                                            response.getWriter().write(
                                                    Ut.json.toString(
                                                            new RsData<Void>(
                                                                    "403-1",
                                                                    "권한이 없습니다."
                                                            )
                                                    )
                                            );
                                        }
                                )
                );

        return http.build();
    }
}
