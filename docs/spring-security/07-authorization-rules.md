# 07. 선언적 인가 규칙 — requestMatchers (119~121강)

[← 목차로](README.md)

## 선언적 vs 명령형
| 방식 | 모습 | 예 |
|---|---|---|
| 명령형 (93강) | 컨트롤러마다 `if`/`throw` 직접 작성 | `if (!actor.isAdmin()) throw 403` |
| **선언적** (119강~) | 설정에 **규칙만 선언**, 실행은 시큐리티가 | `.requestMatchers("/api/*/adm/**").hasRole("ADMIN")` |

- 장점: 검사 코드가 한 곳에 모이고, 빠뜨릴 일이 없으며, 정책 변경이 **설정 한 줄**로 끝납니다(121강 실험).
- 119강에서 관리자 컨트롤러 2개의 수동 검사 코드와 `Rq` 의존을 **삭제**했습니다.

## 현재 규칙 (120강)

```java
.authorizeHttpRequests(auth -> auth
    // 1) 로그인 없이 볼 수 있는 조회 API
    .requestMatchers(HttpMethod.GET,
            "/api/*/posts",
            "/api/*/posts/{id:\\d+}",
            "/api/*/posts/{postId:\\d+}/comments",
            "/api/*/posts/{postId:\\d+}/comments/{id:\\d+}"
    ).permitAll()
    // 2) 로그인 전에 쓰는 API
    .requestMatchers("/api/*/members/login", "/api/*/members/logout").permitAll()
    .requestMatchers(HttpMethod.POST, "/api/*/members").permitAll()   // 회원가입
    // 3) 관리자 API
    .requestMatchers("/api/*/adm/**").hasRole("ADMIN")
    // 4) 나머지 API는 로그인 필요
    .requestMatchers("/api/*/**").authenticated()
    // 5) API가 아닌 요청(홈, h2-console 등)
    .anyRequest().permitAll()
)
```

## 규칙 문법

### 접근 조건
| 메서드 | 통과 조건 | 실패 시 |
|---|---|---|
| `permitAll()` | 누구나 (익명 포함) | - |
| `authenticated()` | 인증만 되어 있으면 | 401 (entryPoint) |
| `hasRole("ADMIN")` | `ROLE_ADMIN` 권한 보유 | 미인증이면 401, 인증됐는데 권한 없으면 403 |
| `hasAuthority("X")` | `X` 권한 보유 (접두사 없음) | 위와 같음 |
| `denyAll()` | 아무도 못 감 | 403 |

### 순서: 위에서부터, 처음 맞는 규칙 하나만
- 시큐리티는 규칙을 **위에서 아래로** 훑고 **처음 매칭된 규칙만** 적용합니다. 뒤 규칙은 보지 않습니다.
- 그래서 **좁은(구체적인) 규칙을 위에, 넓은 규칙을 아래에** 둡니다.
- 잘못된 예:
  ```java
  .requestMatchers("/**").permitAll()                 // 모든 URL이 여기서 매칭
  .requestMatchers("/api/*/adm/**").hasRole("ADMIN")  // ← 절대 도달 못 함
  ```

### 경로 패턴
| 패턴 | 의미 | `/api/v1/adm/members/1` 매칭? |
|---|---|---|
| `*` | 경로 **한 칸**(슬래시 사이 한 덩어리) | `/api/*/adm/**`의 `*` = `v1` |
| `**` | 경로 **여러 칸** (0칸 이상) | `/api/*/adm/**`의 `**` = `members/1` |
| `{id:\\d+}` | 경로 변수 + 정규식. 숫자일 때만 매칭 | - |

- `{id:\\d+}`를 쓰는 이유: `/api/v1/posts/abc` 같은 이상한 경로까지 허용하지 않으려고 입니다.

### HTTP 메서드 지정
- `requestMatchers(HttpMethod.GET, ...)`: **GET일 때만** 매칭됩니다.
- 그래서 같은 `/api/v1/posts`라도 GET(목록)은 1번 규칙에서 permitAll이 되고, POST(작성)는 1번을 건너뛰어 4번에서 authenticated가 됩니다.
- 회원가입이 `POST /api/*/members`만 열린 이유도 같습니다. `GET /api/*/members`가 있다면 그건 열리지 않습니다.

## 요청별 판정 예시

| 요청 | 매칭 규칙 | 결과 (비로그인) | 결과 (일반 회원) | 결과 (관리자) |
|---|---|---|---|---|
| `GET /api/v1/posts` | 1 | 200 | 200 | 200 |
| `POST /api/v1/posts` | 4 | **401-1** | 201 | 201 |
| `POST /api/v1/members/login` | 2 | 200 | 200 | 200 |
| `GET /api/v1/members/me` | 4 | **401-1** | 200 | 200 |
| `GET /api/v1/adm/members` | 3 | **401-1** | **403-1** | 200 |
| `GET /h2-console` | 5 | 허용 | 허용 | 허용 |

## 121강 실험: 상세 조회에 로그인 요구 → 되돌림
- `"/api/*/posts/{id:\\d+}"`를 허용 목록에서 빼면, 비로그인 상세 조회가 4번 규칙에 걸려 401이 됩니다.
- 직접 해보니 "글 단건조회" 테스트 2개가 컨트롤러에 도달하지 못해 실패했습니다. 확인 후 원복했습니다.
- 교훈: **정책 변경 = 설정 한 줄**. 컨트롤러는 건드릴 필요가 없습니다.

## 필터의 통과 목록과 헷갈리지 말 것
- 필터의 "패스"(`/members/login` 등)는 **인증을 시도하지 않겠다**는 뜻입니다.
- 인가 규칙의 `permitAll`은 **인증 없이도 들어와도 된다**는 뜻입니다.
- 둘은 별개의 설정입니다. 필터 목록의 `"/api/v1/members/join"`은 실제 경로(`POST /api/v1/members`)와 달라서 의미가 없습니다. 하지만 가입 요청에는 보통 토큰이 없으니 필터는 4단계("둘 다 없음 → 통과")로 지나가고, 인가 규칙 2번이 허용하므로 문제없습니다.

## 이어서 볼 것
- [05. 401 vs 403](05-authn-authz.md)
- [10. 시큐리티 테스트](10-testing.md)
