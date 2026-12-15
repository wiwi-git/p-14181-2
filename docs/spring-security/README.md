# 스프링 시큐리티 위키

> 강의: 14181 - 스프링부트, 인증, 인가
> 범위: **90강 ~ 122강** (공부한 만큼 계속 추가)
> 마지막 갱신: 2026-12-15

## 한 줄 요약
**인증은 우리 필터가(apiKey·accessToken), 인가는 시큐리티가(URL 규칙) 한다.**
컨트롤러에 흩어져 있던 "로그인했나? 관리자인가?" 검사를 컨트롤러 앞 한 곳으로 모았다.

## 최종 요청 흐름 (122강 기준)

```
요청
 │
 ▼
CustomAuthenticationFilter ── 우리 방식 인증 ─────────────────────── [04]
 │  · 토큰 없음 → 그냥 통과
 │  · 토큰 틀림 → 401-2 / 401-3 바로 응답 (입구컷)
 │  · 성공 → rq.setActor(member)                                    [09]
 │         → SecurityUser + ROLE_ADMIN → SecurityContext 등록       [06]
 ▼
AuthorizationFilter ── SecurityConfig의 URL 규칙 검사 ─────────────── [07]
 │  · 인증 필요한데 없음 → authenticationEntryPoint → 401-1          [02]
 │  · 인증은 됐는데 권한 없음 → accessDeniedHandler → 403-1          [02]
 ▼
DispatcherServlet → 컨트롤러
    · rq.getActor()로 회원 사용
    · "작성자만 수정" 같은 데이터 단위 권한은 여기(엔티티)서 검사     [05]
```

## 문서 목차

| # | 문서 | 다루는 강 | 핵심 질문 |
|---|---|---|---|
| 01 | [왜 스프링 시큐리티인가](01-why-security.md) | 90~97 | 컨트롤러마다 관리자 검사를 넣으면 뭐가 문제지? |
| 02 | [SecurityConfig 기본 구조](02-security-config.md) | 97, 105, 119 | 설정 파일의 각 줄은 무슨 뜻이지? |
| 03 | [비밀번호 암호화 (PasswordEncoder)](03-password-encoder.md) | 104 | 왜 `equals`로 비교하면 안 되지? |
| 04 | [필터와 필터 체인](04-filter.md) | 105~113 | 우리 필터는 언제, 무엇을 하지? |
| 05 | [인증·인가·로그인, 401 vs 403](05-authn-authz.md) | 116~117 | 세 단어의 차이는? 시큐리티는 어디까지 해 주지? |
| 06 | [SecurityContext, SecurityUser, 권한](06-security-context.md) | 114, 115, 118 | 시큐리티에게 "이 사람 인증됐어"를 어떻게 알리지? |
| 07 | [선언적 인가 규칙 (requestMatchers)](07-authorization-rules.md) | 119~121 | 규칙 순서, `*`와 `**`, 어떤 요청이 몇 번에 걸리지? |
| 08 | [순환참조와 해결](08-circular-reference.md) | 108~109 | 왜 앱이 안 떴고 어떻게 고쳤지? |
| 09 | [Rq와 @RequestScope](09-rq-request-scope.md) | 122 | 왜 Rq가 다시 RequestScope가 됐지? |
| 10 | [시큐리티와 테스트](10-testing.md) | 96, 112, 119, 120, 122 | 입구컷을 테스트로 어떻게 증명하지? |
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
| 122 | `122` | Rq 자체 인증 제거, actor 보관, @RequestScope | [09](09-rq-request-scope.md) |

"-"는 개념 설명만 하거나 변경 후 되돌려서 코드 커밋이 없는 강의입니다.

## 관련 코드

| 파일 | 역할 |
|---|---|
| `src/main/java/com/back/global/security/SecurityConfig.java` | 인가 규칙, 필터 등록, 401·403 응답 |
| `src/main/java/com/back/global/security/CustomAuthenticationFilter.java` | 우리 방식 인증 |
| `src/main/java/com/back/global/security/SecurityUser.java` | 시큐리티용 사용자 (id, name 포함) |
| `src/main/java/com/back/global/app/AppConfig.java` | PasswordEncoder 빈 |
| `src/main/java/com/back/global/rq/Rq.java` | 요청별 actor 보관, 쿠키·헤더 도우미 |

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
13. 35강엔 싱글톤이던 Rq가 122강에서 다시 @RequestScope가 된 이유는? → [09](09-rq-request-scope.md)
14. 입구컷을 MockMvc 테스트로 어떻게 증명하나? → [10](10-testing.md)

## 추가하는 방법 (다음 강의부터)
1. 새 개념이면 `11-주제.md` 파일을 만들고 맨 위에 `[← 목차로](README.md)` 링크를 넣습니다.
2. 기존 개념의 확장이면 해당 문서에 `## (NNN강) 제목` 섹션을 덧붙입니다.
3. 이 README의 **문서 목차**, **강의 지도**, 필요하면 **최종 요청 흐름**을 갱신합니다.
4. 새 용어는 [용어 사전](glossary.md)에 한 줄 추가합니다.
