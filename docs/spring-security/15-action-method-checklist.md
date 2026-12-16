# 15. 액션메서드 점검 — @Transactional, @Operation (128강)

[← 목차로](README.md)

시큐리티 자체는 아니지만, 시큐리티 작업으로 컨트롤러를 많이 고친 뒤 **주기적으로 꼭 해야 하는 점검**입니다.

## @Transactional 기준

| 액션메서드가 하는 DB 작업 | 붙일 것 | 예 |
|---|---|---|
| 쓰기·수정·삭제가 하나라도 있음 | `@Transactional` | 가입, 글 작성·수정·삭제, 댓글 작성·수정·삭제 |
| 조회만 함 | `@Transactional(readOnly = true)` | 목록·상세 조회, 로그인, 내 정보, 관리자 조회 |
| DB 작업 없음 | 없음 | 로그아웃(쿠키만 지움) |

- `readOnly = true`를 쓰면 JPA가 변경 감지(더티 체킹)용 스냅샷을 만들지 않아 가볍고, "조회 전용"이라는 의도가 드러납니다.
- 로그인이 `readOnly`인 이유: 회원을 조회하고 비밀번호를 비교하고 토큰을 만들 뿐, DB에 쓰지 않습니다.

## @Operation
- Swagger(springdoc) 문서에 표시될 API 설명입니다. **무조건 달아 줍니다**.

```java
@GetMapping("/me")
@Transactional(readOnly = true)
@Operation(summary = "내 정보")
public MemberWithUsernameDto me() { ... }
```

### 128강에서 추가한 것
| 컨트롤러 | 메서드 | summary |
|---|---|---|
| ApiV1MemberController | `me` | 내 정보 |
| ApiV1MemberController | `logout` | 로그아웃 |
| ApiV1AdmMemberController | `getItems` | 다건 조회 |
| ApiV1AdmMemberController | `getItem` | 단건 조회 |
| ApiV1AdmPostController | `count` | 전체 글 개수 |

- `@Transactional`은 점검 결과 모두 올바르게 붙어 있어서 바꾸지 않았습니다.

## 점검 방법
```bash
grep -nE "@(Get|Post|Put|Delete)Mapping|@Transactional|@Operation" src/main/java/com/back/domain/*/*/controller/*.java
```
매핑 애너테이션마다 `@Transactional` 판단과 `@Operation`이 짝지어 있는지 확인합니다.
