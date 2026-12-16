# 09. Rq와 actor — @RequestScope에서 SecurityContext로 (122~124강)

[← 목차로](README.md)

## Rq의 변천

| 시점 | Rq가 하던 일 | 스코프 |
|---|---|---|
| 31~33강 | 요청 정보 접근 + `getActor()`에서 apiKey로 인증 | `@RequestScope` |
| 35강 | 상태(필드)가 없어서 싱글톤으로 변경 | 싱글톤 |
| 76~88강 | `getActor()`가 쿠키·헤더, apiKey·accessToken, 재발급까지 처리 | 싱글톤 |
| 105~112강 | 같은 인증 로직이 **필터에도** 생김 → **중복** | 싱글톤 |
| 122강 | 인증 로직 삭제. 필터가 `rq.setActor(member)`로 넣어준 `actor` 필드 보관 | `@RequestScope` |
| **123강** | `actor` 필드도 삭제. `getActor()`가 **SecurityContext의 principal에서 회원을 복원** | **싱글톤** |

## 122강: 필터가 actor를 넣어 준다
- `Rq`는 인증 로직을 버리고 `@Getter @Setter Member actor` 필드만 가졌습니다.
- 필터가 `rq.setActor(member)`로 넣어 줍니다.
- 요청마다 값이 다른 필드를 가지므로 **`@RequestScope`가 필수**였습니다.
  - 싱글톤이면 동시에 들어온 A와 B의 요청이 서로의 actor를 덮어쓸 수 있습니다.

> 규칙: **상태(필드)가 없는 빈은 싱글톤, 요청별 상태가 있는 빈은 @RequestScope.**

### 싱글톤(필터)에 RequestScope 빈(Rq)을 주입해도 되나?
- 스프링은 `@RequestScope` 빈 자리에 **프록시**를 주입합니다. 메서드를 호출하는 순간 **현재 요청의 진짜 Rq**로 연결해 줍니다(32강의 Rq 프록시).
- `HttpServletRequest` 주입도 같은 원리입니다.

## 123강: actor는 이미 SecurityContext에 있다
- 필터는 이미 인증한 회원을 `SecurityUser`(id, username, name, 권한)로 만들어 **SecurityContext에 기록**합니다([06](06-security-context.md)).
- 같은 정보를 `Rq.actor`에도 따로 담는 건 중복입니다. 그래서 **principal에서 꺼내 `Member`로 복원**합니다.

```java
@Component            // @RequestScope 제거
@RequiredArgsConstructor
public class Rq {
    private final HttpServletRequest req;
    private final HttpServletResponse res;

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
    ...
}
```

- 필터의 `rq.setActor(member)`는 삭제했습니다.
- 컨트롤러의 `rq.getActor()` 호출은 그대로입니다.

### Optional 체인 읽기
| 단계 | 하는 일 | 비어 있게 되는 경우 |
|---|---|---|
| `getAuthentication()` | 인증 정보 꺼내기 | 비로그인으로 permitAll API에 온 경우 (null) |
| `getPrincipal()` | "누구"를 꺼내기 | - |
| `instanceof SecurityUser` | 우리가 넣은 사용자인지 확인 | 익명 사용자(`"anonymousUser"` 문자열) 등 |
| `new Member(id, username, name)` | 도메인 객체로 복원 | - |
| `orElse(null)` | 없으면 null | - |

### 왜 Rq가 다시 싱글톤이어도 되나 (124강)
- `Rq`에 더 이상 요청별 필드가 없습니다. 매번 `SecurityContextHolder`에서 꺼내 옵니다.
- **SecurityContext 자체가 이미 요청마다(스레드마다) 따로 관리**됩니다. 사용자끼리 섞이지 않습니다.
- 그래서 35강의 규칙대로 상태 없는 `Rq`는 싱글톤입니다.

### 복원된 Member는 "가짜" 엔티티
- `new Member(id, username, name)`는 DB에서 조회한 엔티티가 아니라 **id·username·name만 채운 객체**입니다(accessToken payload로 만든 것과 같음, 87강).
- 작성자 비교(`BaseEntity.equals`는 id 비교)나 `isAdmin()`(username 기준)에는 충분합니다.
- 다른 필드(apiKey, createDate 등)가 필요하면 DB에서 다시 조회합니다.
  - 예: `/me`는 `memberService.findById(rq.getActor().getId())`로 최신 정보를 가져옵니다.

## 동작 변화 요약
| 상황 | 122 이전 | 122~123 이후 |
|---|---|---|
| apiKey 없이 유효한 accessToken 쿠키만 | Rq가 401-1 | **인증됨** (필터가 토큰으로 인증) |
| 비로그인으로 permitAll API | `getActor()` 호출 시 401 | `getActor()`가 **null** |
| 비로그인으로 로그인 필요 API | Rq가 401-1 | 시큐리티 인가에서 401-1 (컨트롤러 미도달) |

- 로그인이 필요한 URL은 인가 규칙이 미리 막으니, 그런 컨트롤러에서 `getActor()`가 null일 일은 없습니다. permitAll URL에서 actor를 쓰려면 null 처리가 필요합니다.

## 이어서 볼 것
- [06. SecurityContext](06-security-context.md)
- [12. @WithUserDetails](12-user-details-service.md) — 테스트에서도 principal이 SecurityUser라서 `getActor()`가 그대로 동작
