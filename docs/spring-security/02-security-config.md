# 02. SecurityConfig 기본 구조 (97강 ~ 120강)

[← 목차로](README.md)

파일 위치: `src/main/java/com/back/global/security/SecurityConfig.java`

## 뼈대

```java
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {
    private final CustomAuthenticationFilter customAuthenticationFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) {
        http
                .authorizeHttpRequests(auth -> auth ...)   // ① URL별 접근 규칙
                .headers(h -> h.frameOptions(...sameOrigin)) // ② h2-console용
                .csrf(AbstractHttpConfigurer::disable)      // ③ REST API라서 끔
                .addFilterBefore(customAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class) // ④ 우리 인증 필터
                .exceptionHandling(...);                     // ⑤ 실패 응답 양식
        return http.build();
    }
}
```

| 번호 | 설정 | 의미 | 처음 나온 강 |
|---|---|---|---|
| ① | `authorizeHttpRequests` | 어떤 URL에 누가 들어올 수 있나 (인가 규칙) | 97, 119, 120 |
| ② | `frameOptions(sameOrigin)` | 같은 출처의 iframe만 허용. h2-console이 iframe을 씀 | 97 |
| ③ | `csrf.disable` | CSRF 방어 끄기 | 97 |
| ④ | `addFilterBefore` | 우리 필터를 기본 인증 필터 앞에 꽂기 | 105 |
| ⑤ | `exceptionHandling` | 401·403 응답을 우리 JSON 양식으로 | 119 |

## ② frameOptions
- 시큐리티는 기본으로 `X-Frame-Options: DENY` 헤더를 붙여 **클릭재킹**(다른 사이트가 우리 페이지를 iframe에 숨겨 클릭을 유도하는 공격)을 막습니다.
- h2-console 화면은 내부적으로 iframe을 씁니다. 그래서 `sameOrigin`으로 같은 출처만 허용합니다.

## ③ CSRF
- **CSRF(Cross-Site Request Forgery)**: 사용자가 로그인한 상태에서 악성 사이트가 그 사용자의 브라우저로 우리 서버에 요청을 보내게 만드는 공격입니다. 브라우저는 쿠키를 자동으로 실어 보냅니다.
- 시큐리티의 기본 방어는 폼마다 CSRF 토큰을 요구하는 방식입니다.
- 우리는 폼이 없는 REST API이고 테스트도 간단해야 해서 끕니다(강의 방침).
  - 참고: 쿠키로 인증하는 구조에서는 `SameSite` 쿠키 설정 같은 다른 방어를 고민해야 합니다. 이후 강의에서 다룰 수 있습니다.

## ① 인가 규칙 — 핵심은 [07. 인가 규칙](07-authorization-rules.md)

현재(120강) 규칙의 요약입니다.

```java
.requestMatchers(HttpMethod.GET, "/api/*/posts", "/api/*/posts/{id:\\d+}", ...).permitAll()
.requestMatchers("/api/*/members/login", "/api/*/members/logout").permitAll()
.requestMatchers(HttpMethod.POST, "/api/*/members").permitAll()
.requestMatchers("/api/*/adm/**").hasRole("ADMIN")
.requestMatchers("/api/*/**").authenticated()
.anyRequest().permitAll()
```

## ⑤ exceptionHandling — 자세히는 [05. 인증·인가·로그인](05-authn-authz.md)

| 핸들러 | 언제 | 우리 응답 |
|---|---|---|
| `authenticationEntryPoint` | 인증이 필요한데 **인증 정보가 없음** | 401 `{"resultCode":"401-1","msg":"로그인 후 이용해주세요."}` |
| `accessDeniedHandler` | 인증은 됐는데 **권한이 없음** | 403 `{"resultCode":"403-1","msg":"권한이 없습니다."}` |

- 이 설정이 없으면 시큐리티 기본 응답(빈 본문 401/403 등)이 나갑니다. 프론트가 우리 `RsData` 형식으로 처리할 수 없게 됩니다.
- `response.setContentType("application/json;charset=UTF-8")`을 꼭 써야 한글이 깨지지 않습니다.

## 이어서 볼 것
- [04. 필터와 필터 체인](04-filter.md)
- [07. 인가 규칙](07-authorization-rules.md)
