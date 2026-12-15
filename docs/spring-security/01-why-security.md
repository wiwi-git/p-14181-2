# 01. 왜 스프링 시큐리티인가 (90~97강)

[← 목차로](README.md)

## 출발점: 관리자 API (90~94강)

| 강 | 한 일 |
|---|---|
| 90 | 관리자용 회원 다건조회 `GET /api/v1/adm/members`, `MemberWithUsernameDto` 추가 |
| 91 | 내 정보 조회 응답을 `MemberWithUsernameDto`로 간소화 |
| 92 | 관리자용 회원 단건조회 `GET /api/v1/adm/members/{id}` |
| 93 | 관리자만 쓸 수 있도록 제한 (403-1) |
| 94 | 관리자용 게시물 통계 `GET /api/v1/adm/posts/count` |

- `MemberWithUsernameDto`는 username까지 보여주는 DTO입니다. username은 로그인 아이디라서 관리자나 본인에게만 보여줍니다.
- `Member.isAdmin()`은 username이 `system`이나 `admin`이면 true를 돌려줍니다.

93강에서는 관리자 검사를 컨트롤러마다 직접 넣었습니다.

```java
Member actor = rq.getActor();
if (!actor.isAdmin()) throw new ServiceException("403-1", "권한이 없습니다.");
```

### 문제의식
- 관리자 API가 늘어날 때마다 **같은 코드를 복붙**해야 합니다.
- 한 곳만 빠뜨려도 **보안 구멍**이 생깁니다. 게다가 테스트를 하지 않으면 알아차리기 어렵습니다.
- 이 검사는 비즈니스 로직이 아니라 "이 URL에 들어와도 되나"라는 **입구 검사**입니다.

→ 입구 검사를 **컨트롤러 앞, 한 곳**에서 처리하자. 이것이 스프링 시큐리티를 쓰는 이유입니다.

## 시큐리티 도입 (96강)

```kotlin
implementation("org.springframework.boot:spring-boot-starter-security")
```

의존성만 추가해도 다음 일이 생깁니다.
- **모든 요청이 막힙니다.** 기본 정책이 "전부 인증 필요"이기 때문입니다.
- 기본 로그인 폼(`/login`)이 생기고, 콘솔에 임시 비밀번호가 찍힙니다.
- 그래서 기존 테스트 66개가 실패했습니다. 시큐리티가 컨트롤러 앞에서 막았기 때문입니다.

> 시큐리티의 기본값은 **"안전한 쪽"**입니다. 열어줄 곳을 우리가 직접 선언해야 합니다.

## 기본 설정으로 다시 열기 (97강)

`SecurityFilterChain` 빈을 만들어 기본 설정을 덮어씁니다. 자세한 내용은 [02. SecurityConfig](02-security-config.md)에 있습니다.

- 일단 **모든 요청을 허용**해서 이전 상태로 되돌립니다.
- `h2-console`이 보이도록 `frameOptions(sameOrigin)`을 설정합니다.
- REST API이므로 `csrf`를 끕니다.

이 시점에는 시큐리티가 있지만 아무것도 하지 않습니다. 이후 강의에서 하나씩 일을 맡깁니다.

## 이어서 볼 것
- [02. SecurityConfig 기본 구조](02-security-config.md)
- [04. 필터와 필터 체인](04-filter.md)
