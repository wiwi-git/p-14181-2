# 06. 시큐리티에게 인증 결과 알려주기 — SecurityContext, SecurityUser, 권한 (114·115·118·124·130강)

[← 목차로](README.md)

## 문제
- 우리 필터가 `Member`를 찾았어도 **시큐리티는 `Member`를 모릅니다**.
- 시큐리티에게 알려주지 않으면, 시큐리티 입장에서는 모든 요청이 **익명 사용자**입니다. 그러면 `authenticated()`나 `hasRole()` 규칙을 쓸 수 없습니다.

## 해결 흐름 (필터 마지막 부분)

```java
// 115강: 시큐리티가 이해하는 사용자 형식으로 변환
// 118강: 관리자면 ROLE_ADMIN 권한 (130강부터 규칙은 Member.getAuthorities()에)
UserDetails user = new SecurityUser(member.getId(), member.getUsername(), member.getName(), member.getAuthorities());

// 114강: "인증된 사람" 객체를 만들어 메모장에 기록
Authentication authentication = new UsernamePasswordAuthenticationToken(
        user,                 // principal   : 누구인가
        user.getPassword(),   // credentials : 비밀번호 ("" — 쓰이지 않음)
        user.getAuthorities() // authorities : 권한 목록
);
SecurityContextHolder.getContext().setAuthentication(authentication);
```

## 용어 하나씩

### SecurityContextHolder / SecurityContext (114강)
- **SecurityContext**: "지금 이 요청을 보낸 사람이 누구인지" 적어 두는 **요청 전용 메모장**입니다. 안에 `Authentication` 하나가 들어갑니다.
- **SecurityContextHolder**: 그 메모장을 보관하는 곳입니다. 기본적으로 **스레드별(ThreadLocal)** 로 보관합니다. 요청 하나는 스레드 하나가 처리하니 사용자끼리 섞이지 않습니다.
- 수명: 요청 시작 시 비어 있음 → 우리 필터가 기록 → 인가 필터가 참고 → **요청이 끝나면 비워짐**.
- 우리는 세션에 저장하지 않습니다. 그래서 **매 요청마다 필터가 다시 인증해서 다시 기록**합니다. 이것이 stateless(무상태) 방식입니다.

### Authentication
- "인증된 사람"을 표현하는 인터페이스입니다. 세 가지를 담습니다.
  - **principal**: 누구인가 → 우리 `SecurityUser`
  - **credentials**: 증명 수단(비밀번호) → `""`
  - **authorities**: 권한 목록
- `UsernamePasswordAuthenticationToken`은 그 구현체입니다. **권한 목록을 넘기는 생성자**로 만들면 "인증 완료" 상태가 됩니다.

### UserDetails / User / SecurityUser (115강)
- **UserDetails**: 시큐리티가 이해하는 사용자 정보 인터페이스입니다(username, password, authorities 등).
- **User**: 시큐리티가 제공하는 기본 구현입니다. 그런데 **id와 name 필드가 없습니다**.
- **SecurityUser**: `User`를 상속해 id와 name을 추가한 우리 클래스입니다.

```java
@Getter
public class SecurityUser extends User {
    private int id;
    private String name;

    public SecurityUser(int id, String username, String name,
                        Collection<? extends GrantedAuthority> authorities) {
        super(username, "", authorities); // 비밀번호는 쓰지 않으므로 ""
        this.id = id;
        this.name = name;
    }
}
```

### GrantedAuthority / SimpleGrantedAuthority / ROLE_ (118강)
- **GrantedAuthority**: 권한 하나를 나타냅니다. 실체는 문자열입니다.
- **SimpleGrantedAuthority**: 그 기본 구현입니다. `new SimpleGrantedAuthority("ROLE_ADMIN")`.
- **ROLE_ 접두사 규칙**: `hasRole("ADMIN")`은 내부에서 `ROLE_`을 붙여 `ROLE_ADMIN` 권한이 있는지 봅니다.
  - `hasRole("ADMIN")` == `hasAuthority("ROLE_ADMIN")`
  - 그래서 권한을 줄 때는 `ROLE_ADMIN`, 규칙에는 `ADMIN`이라고 씁니다.
- 일반 회원은 빈 권한 목록 `List.of()`입니다. 그래도 "인증된 사용자"이므로 `authenticated()` 규칙은 통과합니다.
- 130강부터 권한 규칙은 `Member.getAuthorities()`에 있습니다. 필터와 `CustomUserDetailsService`가 같은 규칙을 쓰게 하려고 모았습니다 → [12](12-user-details-service.md)

## 정리 그림

```
Member (우리 도메인)
   │  isAdmin() ? ROLE_ADMIN : 없음
   ▼
SecurityUser (UserDetails)  ──►  UsernamePasswordAuthenticationToken (Authentication)
                                            │
                                            ▼
                         SecurityContextHolder.getContext().setAuthentication(...)
                                            │
                                            ▼
                         AuthorizationFilter가 보고 permitAll/authenticated/hasRole 판단
```

## (124강) SecurityContext는 요청마다 따로
- 동시에 여러 사람이 요청해도 각자의 SecurityContext가 **따로** 관리되어 섞이지 않습니다(스레드별 보관).
- 요청 처리가 끝나면 비워지고, 다음 요청은 처음(익명)부터 다시 시작합니다.
- 이 성질 덕분에 123강부터 `Rq`는 actor를 필드에 담지 않고 **SecurityContext에서 꺼내 씁니다**. 그래서 `Rq`가 다시 싱글톤이 될 수 있었습니다 → [09](09-rq-and-actor.md)

## (123강) 컨트롤러에서 principal 꺼내 쓰기
```java
SecurityContextHolder.getContext().getAuthentication().getPrincipal()  // → SecurityUser
```
- `Rq.getActor()`가 이 principal(`SecurityUser`)의 id, username, name으로 `Member`를 복원합니다.

## 이어서 볼 것
- [07. 인가 규칙](07-authorization-rules.md)
- [10. 시큐리티 테스트](10-testing.md) — `authenticated()` 매처가 안 통했던 이유
