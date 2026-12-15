# 10. 시큐리티와 테스트 (96·112·119·120·122강)

[← 목차로](README.md)

## 시큐리티를 넣으면 MockMvc 테스트도 필터를 탄다
- `@AutoConfigureMockMvc`의 MockMvc는 **시큐리티 필터 체인을 포함**해서 요청을 보냅니다.
- 그래서 96강에서 의존성만 추가했는데도 테스트 66개가 실패했습니다.

## "입구컷"을 테스트로 증명하기 — `getHandler()`가 null

```java
resultActions
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.resultCode").value("401-1"))
        .andExpect(result -> assertThat(result.getHandler()).isNull()); // 컨트롤러 미도달
```

- `handler()`는 **요청을 처리한 컨트롤러 메서드**입니다. DispatcherServlet이 정합니다.
- 시큐리티나 필터가 컨트롤러 전에 막으면 핸들러가 정해지지 않아서 **null**입니다.
- 그래서 119·120강에서 입구컷이 된 테스트들은:
  - `handler().handlerType(...)`, `handler().methodName(...)` 검사를 **삭제**했습니다. 남겨 두면 "No handler"로 실패합니다.
  - 대신 `getHandler()`가 null인지 확인해 **"컨트롤러 전에 막혔다"**를 증명했습니다.

| 강 | 입구컷이 된 테스트 |
|---|---|
| 112 | 잘못된 apiKey → 401-3 (필터) |
| 119 | 일반 회원의 관리자 API → 403-1 |
| 120 | 비로그인 `/me`, 비로그인 글 작성 등 → 401-1. 비로그인 댓글 작성 테스트(t9) 추가 |
| 122 | accessToken·apiKey 모두 무효 → 401-3 (t36 추가) |

## 막히면 안 되는 것도 테스트하기
- 비로그인 댓글 목록 조회 → 200, 핸들러 = `getItems` (120강 t10)
- 규칙 순서나 패턴을 잘못 쓰면 **열려야 할 곳이 닫히는** 실수도 생기므로 양쪽 모두 확인합니다.

## 상태 변화 없음도 확인
- 입구컷 테스트에서 "댓글 수가 그대로인지"까지 검사하면, 막힌 요청이 **아무것도 바꾸지 않았음**을 보장할 수 있습니다.

## 시도했지만 안 된 것: `SecurityMockMvcResultMatchers.authenticated()` (114강)
- 요청이 **끝난 뒤** SecurityContext 저장소(세션 등)에서 인증 정보를 찾는 매처입니다.
- 우리 필터는 요청 처리 중에 메모장(SecurityContextHolder)에 적기만 하고 **저장하지 않습니다**(stateless). 요청이 끝나면 비워집니다.
- 그래서 "Authentication should not be null"로 실패합니다.
- 대신 관리자 인가가 동작하는지(119강 테스트)로 **간접 확인**합니다. 시큐리티가 권한을 봤다는 것은 인증 정보를 받았다는 뜻이기 때문입니다.

## 이어서 볼 것
- [07. 인가 규칙](07-authorization-rules.md)
