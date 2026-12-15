# 09. Rq와 @RequestScope — 인증은 필터에서 한 번만 (122강)

[← 목차로](README.md)

## Rq의 변천

| 시점 | Rq가 하던 일 | 스코프 |
|---|---|---|
| 31~33강 | 요청 정보 접근 + `getActor()`에서 apiKey로 인증 | `@RequestScope` |
| 35강 | 상태(필드)가 없어서 싱글톤으로 변경 | 싱글톤 |
| 76~88강 | `getActor()`가 쿠키·헤더, apiKey·accessToken, 재발급까지 처리 | 싱글톤 |
| 105~112강 | 같은 인증 로직이 **필터에도** 생김 → **중복** | 싱글톤 |
| **122강** | 인증 로직 삭제. 필터가 넣어준 `actor`만 보관 | **`@RequestScope`** |

## 122강 이후 코드

```java
@RequestScope
@Component
@RequiredArgsConstructor
public class Rq {
    private final HttpServletRequest req;
    private final HttpServletResponse res;

    @Getter @Setter
    private Member actor;   // 필터가 rq.setActor(member)로 넣어줌

    // getHeader, getCookie, setHeader, setCookie, deleteCookie ...
}
```

```java
// CustomAuthenticationFilter
rq.setActor(member);
```

- 컨트롤러의 `rq.getActor()` 호출은 그대로입니다. 이제는 Lombok 게터가 그 역할을 합니다.
- `Rq`는 더 이상 `MemberService`에 의존하지 않습니다.

## 왜 다시 @RequestScope가 필수인가
- **싱글톤**: 앱 전체에 인스턴스가 하나뿐입니다. 모든 요청(모든 사용자)이 **같은 객체**를 공유합니다.
- `actor` 같은 **요청마다 다른 값**을 필드로 가지면, 동시에 들어온 A와 B의 요청이 서로의 actor를 덮어쓸 수 있습니다. A의 요청이 B로 처리되는 치명적인 보안 사고가 납니다.
- **`@RequestScope`**: HTTP 요청마다 **새 인스턴스**를 만들고 요청이 끝나면 버립니다.

> 규칙: **상태(필드)가 없는 빈은 싱글톤, 요청별 상태가 있는 빈은 @RequestScope.**
> 35강에서 싱글톤으로 바꾼 것과 122강에서 되돌린 것은 같은 규칙을 적용한 결과입니다.

### 싱글톤(필터)에 RequestScope 빈(Rq)을 주입해도 되나?
- 필터는 싱글톤이라 앱 시작 때 한 번 만들어지는데, 그때는 요청이 없습니다.
- 스프링은 `@RequestScope` 빈 자리에 **프록시**를 주입합니다. 메서드를 호출하는 순간 **현재 요청의 진짜 Rq**를 찾아 연결해 줍니다(32강에서 본 Rq 프록시).
- `HttpServletRequest` 주입도 같은 원리입니다.

## 동작이 바뀐 점
- 이전: `Rq.getActor()`가 "apiKey가 비면 401-1"을 던졌습니다.
- 이후: 인증은 필터가 합니다. **apiKey 없이 유효한 accessToken만 있어도 인증됩니다.**
  - 테스트 t25를 "401 → 200"으로 수정했습니다.
  - "accessToken도 무효, apiKey도 없음 → 401-3" 테스트 t36을 추가했습니다.

## 남은 고민
- `permitAll` URL(예: 글 목록)에 비로그인으로 오면 필터가 `setActor`를 호출하지 않습니다. 그래서 `rq.getActor()`는 `null`입니다.
- 로그인이 필요한 URL은 인가 규칙이 미리 막으니 컨트롤러에서 `null`이 될 일은 없습니다. 하지만 permitAll URL에서 actor를 쓰면 null 처리가 필요합니다.

## 이어서 볼 것
- [04. 필터](04-filter.md)
