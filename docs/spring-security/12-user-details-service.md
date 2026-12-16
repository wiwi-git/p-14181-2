# 12. UserDetailsService와 @WithUserDetails (130강)

[← 목차로](README.md)

## 테스트의 보일러플레이트
인증이 필요한 API를 테스트할 때마다 같은 세 줄이 반복됐습니다.

```java
Member actor = memberService.findByUsername("user1").get();
String actorApiKey = actor.getApiKey();
...
.header("Authorization", "Bearer " + actorApiKey)
```

## @WithUserDetails
```java
@Test
@WithUserDetails("user1")   // 이 테스트는 user1로 인증된 상태에서 실행
void t1() throws Exception {
    mvc.perform(post("/api/v1/posts") ... )   // 헤더 없음
```

- 테스트 실행 전에 시큐리티가 **SecurityContext에 user1의 인증 정보를 미리 넣어 둡니다**.
- 우리 필터는 토큰이 없으니 그냥 통과시킵니다([04](04-filter.md)). 인가 단계는 이미 들어 있는 인증 정보를 봅니다. `Rq.getActor()`도 그 principal에서 회원을 꺼냅니다([09](09-rq-and-actor.md)).

## 그런데 user1의 정보는 어디서 오나? → UserDetailsService
- `@WithUserDetails("user1")`은 **`UserDetailsService` 빈의 `loadUserByUsername("user1")`** 을 불러 사용자 정보를 얻습니다.
- 구현체가 없으면 "user1이 누군지 알 수 없어서" 테스트가 실패합니다. 130강 1차 커밋이 실제로 이 상태였습니다.

```java
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final MemberService memberService;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Member member = memberService.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("사용자를 찾을 수 없습니다."));

        return new SecurityUser(member.getId(), member.getUsername(), member.getName(), member.getAuthorities());
    }
}
```

### UserDetailsService의 원래 역할 (폼 로그인)
1. 사용자가 로그인 폼에 아이디·비밀번호를 입력합니다.
2. 시큐리티가 `loadUserByUsername(아이디)`로 **회원 명부에서 그 사람을 찾습니다**. 없으면 `UsernameNotFoundException`을 던집니다.
3. 돌려받은 `UserDetails`의 password와 입력된 password를 `PasswordEncoder`로 비교합니다.

- 우리는 REST API 방식이라 인증을 필터에서 직접 하므로, **운영 코드에서는 이 서비스를 쓰지 않습니다**. 테스트의 `@WithUserDetails`를 위해 등록합니다.
- 참고: 이 빈이 생기면 스프링부트는 기본 사용자(`user` + 콘솔의 임시 비밀번호)를 더 이상 만들지 않습니다.

## 권한 규칙을 Member로 모으기
필터와 `CustomUserDetailsService`가 **같은 권한 규칙**을 써야 하므로 `Member`에 모았습니다.

```java
public Collection<? extends GrantedAuthority> getAuthorities() {
    return getAuthoritiesAsStringList().stream().map(SimpleGrantedAuthority::new).toList();
}

private List<String> getAuthoritiesAsStringList() {
    List<String> authorities = new ArrayList<>();
    if (isAdmin()) authorities.add("ROLE_ADMIN");
    return authorities;
}
```

- 필터: `member.isAdmin() ? List.of(new SimpleGrantedAuthority("ROLE_ADMIN")) : List.of()` → `member.getAuthorities()`
- 나중에 권한이 늘어나도 `getAuthoritiesAsStringList()`만 고치면 됩니다.

## 어떤 테스트를 바꾸고, 어떤 테스트는 그대로 뒀나

| 종류 | 예 | 처리 |
|---|---|---|
| 인증은 **수단**일 뿐인 테스트 | 글 작성·수정·삭제, 댓글, 관리자 API, `/me` 기본 | `@WithUserDetails`로 교체 (20개) |
| 인증 **방식 자체**를 검증하는 테스트 | 헤더 vs 쿠키, apiKey vs accessToken, 틀린 키, 재발급, Bearer 형식 | **그대로 유지** |

- 두 번째 종류는 실제로 헤더와 쿠키를 보내 필터를 거쳐야 의미가 있습니다. `@WithUserDetails`는 필터의 인증을 **건너뛰므로** 그 테스트들을 대신할 수 없습니다.
- 사용자 선택: 1번 글·1번 댓글의 작성자는 `user1`입니다. 그래서 "권한 없음" 테스트는 `user2`를 씁니다(`BaseInitData` 기준).

## 이어서 볼 것
- [06. SecurityContext](06-security-context.md)
- [10. 시큐리티와 테스트](10-testing.md)
