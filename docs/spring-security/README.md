# 스프링 시큐리티 위키

> 강의: 14181 - 스프링부트, 인증, 인가
> 범위: **90강 ~ 132강** (공부한 만큼 계속 추가)
> 마지막 갱신: 2026-12-16

## 한 줄 요약
**인증은 우리 필터가(apiKey·accessToken), 인가는 시큐리티가(URL 규칙) 한다.**
컨트롤러에 흩어져 있던 "로그인했나? 관리자인가?" 검사를 컨트롤러 앞 한 곳으로 모았다.
인증 결과는 SecurityContext 한 곳에만 두고, 컨트롤러는 `rq.getActor()`로 거기서 꺼내 쓴다.

## 최종 요청 흐름 (132강 기준)

```
요청 (브라우저, 다른 출처면 먼저 preflight OPTIONS)
 │
 ▼
CorsFilter ── 허용 출처 확인, preflight는 여기서 바로 응답 ──────────── [14]
 │
 ▼
CustomAuthenticationFilter ── 우리 방식 인증 ─────────────────────── [04]
 │  · 토큰 없음 → 그냥 통과
 │  · 토큰 틀림 → 401-2 / 401-3 바로 응답 (Ut.json으로 JSON)          [11]
 │  · 성공 → SecurityUser(member.getAuthorities()) → SecurityContext   [06][12]
 │  · accessToken 무효면 재발급해서 쿠키로 (Secure, SameSite=Strict)   [13]
 ▼
AuthorizationFilter ── SecurityConfig의 URL 규칙 검사 ─────────────── [07]
 │  · 인증 필요한데 없음 → authenticationEntryPoint → 401-1          [02]
 │  · 인증은 됐는데 권한 없음 → accessDeniedHandler → 403-1          [02]
 ▼
DispatcherServlet → 컨트롤러
    · rq.getActor() = SecurityContext의 principal로 Member 복원       [09]
    · "작성자만 수정" 같은 데이터 단위 권한은 여기(엔티티)서 검사     [05]
```

## 문서 목차

| # | 문서 | 다루는 강 | 핵심 질문 |
|---|---|---|---|
| 01 | [왜 스프링 시큐리티인가](01-why-security.md) | 90~97 | 컨트롤러마다 관리자 검사를 넣으면 뭐가 문제지? |
| 02 | [SecurityConfig 기본 구조](02-security-config.md) | 97, 105, 119, 129, 132 | 설정 파일의 각 줄은 무슨 뜻이지? 안 쓰는 기능은 왜 끄지? |
| 03 | [비밀번호 암호화 (PasswordEncoder)](03-password-encoder.md) | 104 | 왜 `equals`로 비교하면 안 되지? |
| 04 | [필터와 필터 체인](04-filter.md) | 105~113 | 우리 필터는 언제, 무엇을 하지? |
| 05 | [인증·인가·로그인, 401 vs 403](05-authn-authz.md) | 116~117 | 세 단어의 차이는? 시큐리티는 어디까지 해 주지? |
| 06 | [SecurityContext, SecurityUser, 권한](06-security-context.md) | 114, 115, 118, 124 | 시큐리티에게 "이 사람 인증됐어"를 어떻게 알리지? |
| 07 | [선언적 인가 규칙 (requestMatchers)](07-authorization-rules.md) | 119~121 | 규칙 순서, `*`와 `**`, 어떤 요청이 몇 번에 걸리지? |
| 08 | [순환참조와 해결](08-circular-reference.md) | 108~109 | 왜 앱이 안 떴고 어떻게 고쳤지? |
| 09 | [Rq와 actor](09-rq-and-actor.md) | 122~124 | actor를 어디에 두지? Rq는 왜 RequestScope였다가 다시 싱글톤이 됐지? |
| 10 | [시큐리티와 테스트](10-testing.md) | 96~132 | 입구컷, 쿠키, CORS를 테스트로 어떻게 증명하지? |
| 11 | [JSON 응답은 잭슨에게 (ObjectMapper, Ut.json)](11-json-objectmapper.md) | 125~127 | 왜 JSON을 손으로 만들면 안 되지? 유틸은 왜 스프링을 몰라야 하지? |
| 12 | [UserDetailsService와 @WithUserDetails](12-user-details-service.md) | 130 | 테스트에서 로그인 상태를 어떻게 간단히 만들지? |
| 13 | [쿠키 보안 속성](13-cookie-security.md) | 131 | HttpOnly, Secure, SameSite는 각각 무엇을 막지? |
| 14 | [CORS는 시큐리티에서](14-cors.md) | 132 | WebMvcConfig의 CORS 설정은 왜 부족했지? |
| 15 | [액션메서드 점검](15-action-method-checklist.md) | 128 | `@Transactional`은 언제 readOnly? `@Operation`은? |
| - | [용어 사전](glossary.md) | 전체 | 이 단어 뭐였지? |

## 강의 지도

| 강 | 태그 | 내용 | 문서 |
|---|---|---|---|
| 90 | `090` | 관리자 회원 다건조회, `MemberWithUsernameDto` | [01](01-why-security.md) |
| 91 | `091` | 내 정보 응답 간소화 | [01](01-why-security.md) |
| 92 | `092` | 관리자 회원 단건조회 | [01](01-why-security.md) |
| 93 | `093` | 관리자만 접근(컨트롤러에서 수동 403-1) | [01](01-why-security.md) |
| 94 | `094` | 관리자 게시물 통계 | [01](01-why-security.md) |
| 95 | - | (개념) | |
| 96 | `096` | 시큐리티 의존성 추가 → 전부 막힘 | [01](01-why-security.md), [10](10-testing.md) |
| 97 | `097` | 설정 추가: 전부 허용, h2-console, csrf off | [02](02-security-config.md) |
| 98~103 | - | (개념·되돌림) | |
| 104 | `104` | BCrypt 비밀번호 암호화 | [03](03-password-encoder.md) |
| 105 | `105` | CustomAuthenticationFilter 추가 | [04](04-filter.md) |
| 106 | `106` | 로그 레벨 DEBUG | [04](04-filter.md) |
| 107 | - | (개념) | |
| 108 | `108` | 필터에서 apiKey·accessToken 얻기 (순환참조 발생) | [04](04-filter.md), [08](08-circular-reference.md) |
| 109 | `109` | 순환참조 해결 (PasswordEncoder → AppConfig) | [08](08-circular-reference.md) |
| 110 | `110` | 토큰 없는 요청은 통과 | [04](04-filter.md) |
| 111 | `111` | 토큰 있으면 인증 수행 | [04](04-filter.md) |
| 112 | `112` | 필터 예외를 직접 JSON 응답 | [04](04-filter.md) |
| 113 | - | (개념) 필터를 기본 인증 필터 앞에 두는 이유 | [04](04-filter.md) |
| 114 | `114` | SecurityContextHolder에 Authentication 등록 | [06](06-security-context.md) |
| 115 | `115` | SecurityUser (id, name) | [06](06-security-context.md) |
| 116 | - | (개념) JWT 방식에선 시큐리티 인가만 사용 | [05](05-authn-authz.md) |
| 117 | - | (개념) 인증·인가·로그인 | [05](05-authn-authz.md) |
| 118 | `118` | 관리자에게 ROLE_ADMIN | [06](06-security-context.md) |
| 119 | `119` | 관리자 인가 선언, 401·403 응답 양식, 수동 검사 제거 | [07](07-authorization-rules.md), [02](02-security-config.md) |
| 120 | `120` | 로그인 필요 여부 선언 (조회·로그인·가입만 허용) | [07](07-authorization-rules.md) |
| 121 | - | (실험) 상세조회 로그인 요구 → 되돌림 | [07](07-authorization-rules.md) |
| 122 | `122` | Rq 자체 인증 제거, actor 보관, @RequestScope | [09](09-rq-and-actor.md) |
| 123 | `123` | `Rq.getActor()`가 SecurityContext의 principal에서 회원 복원, @RequestScope 제거 | [09](09-rq-and-actor.md) |
| 124 | - | (개념) SecurityContext는 요청마다 따로 | [06](06-security-context.md) |
| 125 | `125` | 필터·시큐리티의 JSON 응답을 ObjectMapper로 | [11](11-json-objectmapper.md) |
| 126 | `126` | `Ut.json.toString` 도입 | [11](11-json-objectmapper.md) |
| 127 | `127` | 스프링부트의 ObjectMapper를 `Ut.json`에 주입 (@PostConstruct) | [11](11-json-objectmapper.md) |
| 128 | `128` | `@Transactional`, `@Operation` 점검 | [15](15-action-method-checklist.md) |
| 129 | `129` | formLogin, logout, httpBasic, sessionManagement 비활성화 | [02](02-security-config.md) |
| 130 | `130` | CustomUserDetailsService, `Member.getAuthorities`, 테스트에 @WithUserDetails | [12](12-user-details-service.md) |
| 131 | `131` | 쿠키 Secure, SameSite=Strict, Domain, MaxAge 1년 | [13](13-cookie-security.md) |
| 132 | `132` | CORS를 시큐리티로 이동, WebMvcConfig 삭제 | [14](14-cors.md) |

"-"는 개념 설명만 하거나 변경 후 되돌려서 코드 커밋이 없는 강의입니다. 강사 저장소의 `125-2`, `127-2`, `130-3` 같은 중간 단계는 강의 번호 하나의 커밋으로 합쳤습니다.

## 관련 코드

| 파일 | 역할 |
|---|---|
| `src/main/java/com/back/global/security/SecurityConfig.java` | 인가 규칙, 필터 등록, 401·403 응답, CORS, 안 쓰는 기능 끄기 |
| `src/main/java/com/back/global/security/CustomAuthenticationFilter.java` | 우리 방식 인증 |
| `src/main/java/com/back/global/security/SecurityUser.java` | 시큐리티용 사용자 (id, name 포함) |
| `src/main/java/com/back/global/security/CustomUserDetailsService.java` | username → SecurityUser (`@WithUserDetails`용) |
| `src/main/java/com/back/global/app/AppConfig.java` | PasswordEncoder 빈, ObjectMapper를 `Ut.json`에 주입 |
| `src/main/java/com/back/global/rq/Rq.java` | `getActor()`(SecurityContext에서 복원), 쿠키·헤더 도우미 |
| `src/main/java/com/back/standard/util/Ut.java` | `Ut.jwt`, `Ut.json` (스프링을 모르는 유틸) |
| `src/main/java/com/back/domain/member/member/entity/Member.java` | `isAdmin()`, `getAuthorities()` |

## 셀프 체크
답은 링크된 문서에 있습니다.

1. 시큐리티 의존성만 추가했을 때 왜 테스트가 대량으로 실패했나? → [01](01-why-security.md)
2. BCrypt로 같은 비밀번호를 두 번 encode하면 결과가 같은가? 비교는 어떻게? → [03](03-password-encoder.md)
3. 필터에서 던진 예외가 GlobalExceptionHandler로 가지 않는 이유는? → [04](04-filter.md)
4. 우리 필터를 `UsernamePasswordAuthenticationFilter` **앞**에 두는 이유는? → [04](04-filter.md)
5. 토큰이 없는 요청을 필터가 막지 않고 통과시키는 이유는? → [04](04-filter.md)
6. 로그인과 인증은 어떻게 다른가? → [05](05-authn-authz.md)
7. "글 수정은 작성자만"은 시큐리티 규칙으로 처리하나? → [05](05-authn-authz.md)
8. `SecurityUser`의 비밀번호가 `""`여도 괜찮은 이유는? → [06](06-security-context.md)
9. `hasRole("ADMIN")`이 실제로 찾는 권한 문자열은? → [06](06-security-context.md)
10. `.requestMatchers("/**").permitAll()`이 adm 규칙보다 위에 있으면? → [07](07-authorization-rules.md)
11. 비로그인 `POST /api/v1/posts`와 일반 회원의 `GET /api/v1/adm/members`의 응답은? → [07](07-authorization-rules.md)
12. 108강의 순환참조 고리는? 어떻게 끊었나? → [08](08-circular-reference.md)
13. Rq는 122강에 @RequestScope였다가 123강에 다시 싱글톤이 됐다. 각각 왜? → [09](09-rq-and-actor.md)
14. `rq.getActor()`가 null을 돌려주는 경우는? → [09](09-rq-and-actor.md)
15. 입구컷을 MockMvc 테스트로 어떻게 증명하나? → [10](10-testing.md)
16. JSON을 `"""{"msg": "%s"}""".formatted(...)`로 만들면 생기는 문제는? → [11](11-json-objectmapper.md)
17. `new ObjectMapper()` 대신 스프링부트의 ObjectMapper를 쓰는 진짜 이유는? → [11](11-json-objectmapper.md)
18. `Ut`가 `AppConfig`를 부르면 안 되는 이유와, 대신 쓴 방법은? → [11](11-json-objectmapper.md)
19. `@WithUserDetails("user1")`가 동작하려면 무엇이 필요한가? → [12](12-user-details-service.md)
20. 모든 테스트를 `@WithUserDetails`로 바꾸지 않은 이유는? → [12](12-user-details-service.md)
21. `Secure`인데 `http://localhost`에서도 쿠키가 동작하는 이유는? → [13](13-cookie-security.md)
22. csrf를 끈 대신 무엇으로 CSRF를 막고 있나? → [13](13-cookie-security.md)
23. CORS를 WebMvcConfig에만 두면 어떤 요청이 왜 실패하나? → [14](14-cors.md)
24. `allowCredentials(true)`일 때 `allowedOrigins("*")`를 못 쓰는 이유는? → [14](14-cors.md)
25. 로그아웃 액션메서드에 `@Transactional`이 없는 이유는? → [15](15-action-method-checklist.md)

## 추가하는 방법 (다음 강의부터)
1. 새 개념이면 `16-주제.md` 파일을 만들고 맨 위에 `[← 목차로](README.md)` 링크를 넣습니다.
2. 기존 개념의 확장이면 해당 문서에 `## (NNN강) 제목` 섹션을 덧붙입니다.
3. 이 README의 **문서 목차**, **강의 지도**, 필요하면 **최종 요청 흐름**을 갱신합니다.
4. 새 용어는 [용어 사전](glossary.md)에 한 줄 추가합니다.
