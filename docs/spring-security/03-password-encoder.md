# 03. 비밀번호 암호화 — PasswordEncoder (104강)

[← 목차로](README.md)

## 왜
- DB에 비밀번호를 **평문**으로 저장하면 DB가 유출됐을 때 그대로 노출됩니다.
- 사람들은 여러 사이트에 같은 비밀번호를 쓰는 경우가 많아서 피해가 다른 서비스로 번집니다.
- 그래서 **원래 값으로 되돌릴 수 없는(단방향) 해시**로 바꿔 저장합니다.

## BCryptPasswordEncoder

```java
// AppConfig.java (109강에서 이 위치로 옮김, 이유는 08 문서)
@Bean
public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

| 메서드 | 하는 일 | 사용처 |
|---|---|---|
| `encode(raw)` | 평문 → 해시 문자열 (`$2a$10$...`) | 회원가입 `MemberService.join` |
| `matches(raw, encoded)` | 평문과 저장된 해시가 같은 비밀번호인지 확인 | 로그인 `MemberService.checkPassword` |

```java
public void checkPassword(Member member, String password) {
    if (!passwordEncoder.matches(password, member.getPassword()))
        throw new ServiceException("401-2", "비밀번호가 일치하지 않습니다.");
}
```

## 꼭 알아둘 점
- **솔트(salt)**: BCrypt는 해시할 때마다 랜덤 값을 섞습니다. 그래서 **같은 비밀번호를 encode해도 매번 결과가 다릅니다**.
  - 따라서 `encode(입력값).equals(저장값)`으로 비교하면 **항상 실패**합니다. 반드시 `matches`를 써야 합니다.
  - 솔트는 해시 문자열 안에 함께 저장됩니다. `matches`가 그 솔트를 꺼내 같은 방식으로 다시 계산합니다.
- **일부러 느립니다**: 해시 문자열의 `$10$`는 cost(반복 강도)입니다. 공격자가 무차별 대입(브루트포스)을 하기 어렵게 만듭니다.
- 시큐리티 의존성 안에 들어 있는 기능이지만, **인증·인가 흐름과는 별개인 도구**입니다. 우리는 이것만 가져다 씁니다.

## 이어서 볼 것
- [08. 순환참조](08-circular-reference.md) — 이 빈의 위치 때문에 생긴 문제
