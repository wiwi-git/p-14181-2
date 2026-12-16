# p-14181 스프링부트, 인증, 인가 실습

강의 **14181 - 스프링부트, 인증, 인가**를 따라가며 만든 게시판 REST API 실습 저장소입니다.

## 학습 노트 (위키)

| 주제 | 범위 | 링크 |
|---|---|---|
| 스프링 시큐리티 | 90강 ~ 132강 | [docs/spring-security](docs/spring-security/README.md) |

공부한 강의만큼 계속 추가합니다.

## 기술 스택
- Java 25, Spring Boot 4.2
- Spring Web MVC, Spring Data JPA, H2
- Spring Security
- JWT (jjwt)
- springdoc-openapi (Swagger UI)

## 커밋과 태그 규칙
- 커밋 메시지는 `NNN 설명` 형식이고, NNN은 강의 번호입니다.
- 각 커밋에는 강의 번호(3자리) 태그가 붙어 있습니다. 예: `git checkout 120`
- 빠진 번호는 개념 설명만 하거나 바꿨다가 되돌린 강의라서 코드 변경이 없는 것입니다.

## 실행
```bash
./gradlew bootRun
```
- Swagger UI: http://localhost:8080/swagger-ui/index.html
- H2 콘솔: http://localhost:8080/h2-console

## 테스트
```bash
./gradlew test
```

## 주요 API

| 구분 | 엔드포인트 | 로그인 |
|---|---|---|
| 회원 | `POST /api/v1/members` (가입), `POST /api/v1/members/login`, `DELETE /api/v1/members/logout` | 불필요 |
| 회원 | `GET /api/v1/members/me` | 필요 |
| 글 | `GET /api/v1/posts`, `GET /api/v1/posts/{id}` | 불필요 |
| 글 | `POST`, `PUT`, `DELETE /api/v1/posts/{id}` | 필요 |
| 댓글 | `GET /api/v1/posts/{postId}/comments[/{id}]` | 불필요 |
| 댓글 | `POST`, `PUT`, `DELETE /api/v1/posts/{postId}/comments/{id}` | 필요 |
| 관리자 | `GET /api/v1/adm/members[/{id}]`, `GET /api/v1/adm/posts/count` | 관리자 |

인증은 `Authorization: Bearer {apiKey} {accessToken}` 헤더 또는 `apiKey`, `accessToken` 쿠키로 합니다.
