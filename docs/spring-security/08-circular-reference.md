# 08. 순환참조와 해결 (108~109강)

[← 목차로](README.md)

## 순환참조란
- 스프링은 빈을 만들 때 생성자에 필요한 다른 빈을 **먼저** 만듭니다.
- A를 만들려면 B가 필요하고, B를 만들려면 … A가 필요하면 **어느 것도 먼저 만들 수 없습니다**.
- 스프링 부트는 기본으로 순환참조를 금지합니다. 그래서 앱이 **시작 단계에서 실패**합니다(`BeanCurrentlyInCreationException`, "The dependencies of some of the beans form a cycle").

## 우리 프로젝트에서 생긴 고리 (108강)

```
SecurityConfig
   └─ 필요: CustomAuthenticationFilter
          └─ 필요: Rq (그리고 MemberService)
                 └─ 필요: MemberService
                        └─ 필요: PasswordEncoder
                               └─ 정의된 곳: SecurityConfig  ← 처음으로 돌아옴!
```

- 원인: `PasswordEncoder` 빈을 `SecurityConfig` 안에 `@Bean`으로 정의했기 때문입니다.
- `SecurityConfig`가 만들어지려면 필터가 필요한데, 그 필터의 의존 끝에 `SecurityConfig`가 가진 빈이 있습니다.

## 해결 (109강)
- `PasswordEncoder` 빈을 **의존 고리와 상관없는 `AppConfig`로 이동**했습니다.

```
SecurityConfig → Filter → Rq/MemberService → PasswordEncoder (AppConfig)  ✔ 고리 끊김
```

## 일반적인 해결 방법들
| 방법 | 설명 |
|---|---|
| **빈 정의 위치 옮기기** (우리 선택) | 가장 깔끔. 설정 클래스가 너무 많은 걸 들고 있지 않게 |
| 책임 분리 | 서로를 필요로 하는 구조 자체를 다시 설계 |
| `@Lazy` | 실제 사용 시점까지 생성을 미룸. 근본 해결은 아님 |
| `spring.main.allow-circular-references=true` | 허용. 권장하지 않음 |

## 이어서 볼 것
- [03. PasswordEncoder](03-password-encoder.md)
