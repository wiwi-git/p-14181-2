# 용어 사전 (가나다·ABC 순 아님, 주제별)

[← 목차로](README.md)

각 용어 옆 링크로 가면 자세한 설명이 있습니다.

## 기본 개념
| 용어 | 한 줄 정의 | 자세히 |
|---|---|---|
| 인증 (Authentication) | 너는 누구냐. 요청자의 신원 확인 | [05](05-authn-authz.md) |
| 인가 (Authorization) | 그 신분으로 여기 들어와도 되냐 | [05](05-authn-authz.md) |
| 로그인 | 아이디·비밀번호로 인증 수단(apiKey, accessToken)을 발급받는 행위 | [05](05-authn-authz.md) |
| 401 Unauthorized | 누군지 모름 (인증 실패) | [05](05-authn-authz.md) |
| 403 Forbidden | 누군지 알지만 권한 없음 (인가 실패) | [05](05-authn-authz.md) |
| 입구컷 | 컨트롤러에 도달하기 전에 필터·시큐리티가 막는 것 | [04](04-filter.md), [10](10-testing.md) |
| 선언적 vs 명령형 | 설정에 규칙만 선언 vs 코드로 if/throw 직접 작성 | [07](07-authorization-rules.md) |
| stateless (무상태) | 서버가 로그인 상태를 저장하지 않고 매 요청마다 다시 인증 | [06](06-security-context.md) |

## 필터
| 용어 | 한 줄 정의 | 자세히 |
|---|---|---|
| 필터 (Filter) | DispatcherServlet 앞에서 요청·응답을 가로채는 서블릿 컴포넌트 | [04](04-filter.md) |
| 필터 체인 | 필터들이 순서대로 실행되는 줄. `doFilter`로 다음에 넘김 | [04](04-filter.md) |
| DispatcherServlet | 스프링 MVC의 입구. 요청을 알맞은 컨트롤러로 보냄 | [04](04-filter.md) |
| OncePerRequestFilter | 요청당 한 번만 실행되도록 보장하는 필터 부모 클래스 | [04](04-filter.md) |
| `addFilterBefore` | 특정 필터 앞에 우리 필터를 끼워 넣기 | [04](04-filter.md) |
| UsernamePasswordAuthenticationFilter | 시큐리티 기본 폼 로그인 인증 필터 | [04](04-filter.md) |
| CustomAuthenticationFilter | apiKey·accessToken으로 인증하는 우리 필터 | [04](04-filter.md) |
| @ControllerAdvice의 한계 | 필터 예외는 못 잡음 → 필터 안 try/catch | [04](04-filter.md) |

## 시큐리티 설정
| 용어 | 한 줄 정의 | 자세히 |
|---|---|---|
| SecurityFilterChain | 시큐리티 설정을 담는 빈 | [02](02-security-config.md) |
| authorizeHttpRequests | URL별 접근 규칙 설정 블록 | [07](07-authorization-rules.md) |
| requestMatchers | URL(+HTTP 메서드) 패턴 매칭. 위에서 처음 맞는 규칙만 적용 | [07](07-authorization-rules.md) |
| permitAll / authenticated / hasRole | 누구나 / 인증만 되면 / 특정 역할만 | [07](07-authorization-rules.md) |
| anyRequest | 위에서 매칭되지 않은 나머지 모든 요청 | [07](07-authorization-rules.md) |
| `*` / `**` | 경로 한 칸 / 여러 칸 | [07](07-authorization-rules.md) |
| `{id:\\d+}` | 숫자일 때만 매칭되는 경로 변수 | [07](07-authorization-rules.md) |
| AuthenticationEntryPoint | 인증 안 됨일 때 응답 (우리: 401-1) | [02](02-security-config.md) |
| AccessDeniedHandler | 권한 없음일 때 응답 (우리: 403-1) | [02](02-security-config.md) |
| CSRF | 브라우저의 자동 쿠키 전송을 악용한 위조 요청 공격 | [02](02-security-config.md) |
| X-Frame-Options / sameOrigin | iframe 삽입 제한 / 같은 출처만 허용 (h2-console용) | [02](02-security-config.md) |
| 클릭재킹 | 우리 페이지를 투명 iframe에 숨겨 클릭을 유도하는 공격 | [02](02-security-config.md) |

## 인증 정보 객체
| 용어 | 한 줄 정의 | 자세히 |
|---|---|---|
| SecurityContextHolder | 요청(스레드)별 SecurityContext 보관소 | [06](06-security-context.md) |
| SecurityContext | 이 요청을 보낸 사람이 누구인지 적는 요청 전용 메모장 | [06](06-security-context.md) |
| Authentication | 인증된 사람 객체: principal, credentials, authorities | [06](06-security-context.md) |
| UsernamePasswordAuthenticationToken | Authentication 구현체. 권한을 넘기면 인증 완료 상태 | [06](06-security-context.md) |
| principal | 누구인가 (우리: SecurityUser) | [06](06-security-context.md) |
| credentials | 증명 수단(비밀번호). 우리는 `""` | [06](06-security-context.md) |
| UserDetails / User | 시큐리티가 아는 사용자 형식 / 기본 구현 | [06](06-security-context.md) |
| SecurityUser | User + id, name | [06](06-security-context.md) |
| GrantedAuthority / SimpleGrantedAuthority | 권한 하나 / 그 기본 구현 | [06](06-security-context.md) |
| ROLE_ 접두사 | `hasRole("ADMIN")` = `hasAuthority("ROLE_ADMIN")` | [06](06-security-context.md) |
| ThreadLocal | 스레드마다 따로 값을 보관하는 저장소 | [06](06-security-context.md) |

## 그 밖
| 용어 | 한 줄 정의 | 자세히 |
|---|---|---|
| PasswordEncoder / BCrypt | 단방향 해시. 비교는 `matches` | [03](03-password-encoder.md) |
| 솔트 (salt) | 해시 전에 섞는 랜덤 값. 같은 비번도 결과가 매번 다름 | [03](03-password-encoder.md) |
| 순환참조 | 빈 생성 의존이 고리를 이룸 → 앱 시작 실패 | [08](08-circular-reference.md) |
| @RequestScope | 요청마다 새 빈 인스턴스. 요청별 상태가 있을 때 필수 | [09](09-rq-request-scope.md) |
| 스코프 프록시 | 싱글톤에 주입된 RequestScope 빈의 대리 객체. 호출 시 현재 요청의 진짜 빈으로 연결 | [09](09-rq-request-scope.md) |
| Bearer | `Authorization: Bearer <토큰>` 형식의 인증 헤더 규약 | [04](04-filter.md) |
| `result.getHandler()` null | MockMvc에서 컨트롤러에 도달하지 못했다는 증거 | [10](10-testing.md) |
