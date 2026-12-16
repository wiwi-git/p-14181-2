# 04. 필터와 필터 체인, CustomAuthenticationFilter (105~113강, 이후 갱신)

[← 목차로](README.md)

## 필터란
- **서블릿 필터(Filter)**: 요청이 `DispatcherServlet`(스프링 MVC 입구, 컨트롤러로 보내는 곳)에 **도달하기 전에** 요청과 응답을 가로채는 컴포넌트입니다.
- 여러 필터가 줄지어 실행되는데, 이 줄이 **필터 체인**입니다. 각 필터는 일을 마치고 `filterChain.doFilter(request, response)`로 다음 필터에 넘깁니다.
  - `doFilter`를 호출하지 않으면 요청은 **거기서 멈춥니다**. 이것이 "입구컷"입니다.
- 스프링 시큐리티의 정체는 **필터 여러 개의 묶음**입니다.

```
클라이언트
  → [서블릿 필터들 ... 시큐리티 필터 체인(여러 필터)] → DispatcherServlet → 컨트롤러
                                                        ↑ @ControllerAdvice는 여기 안쪽만 담당
```

## 시큐리티 필터 체인에서 우리가 신경 쓰는 순서

```
CustomAuthenticationFilter (우리, 인증)
→ UsernamePasswordAuthenticationFilter (시큐리티 기본 폼 로그인 인증)
→ ... 
→ AuthorizationFilter (인가: SecurityConfig의 URL 규칙 검사)
→ DispatcherServlet → 컨트롤러
```

## OncePerRequestFilter (105강)
- 필터 부모 클래스이며 **요청당 딱 한 번** 실행되도록 보장합니다. forward나 error 디스패치로 같은 요청이 필터를 다시 지날 때 중복 실행되지 않습니다.
- `doFilterInternal(request, response, filterChain)`을 구현합니다.
- `@Component`로 등록하고 `SecurityConfig`에서 `addFilterBefore(...)`로 위치를 지정합니다.

## 왜 UsernamePasswordAuthenticationFilter "앞"인가 (113강)
- 기본 인증 필터는 **아이디·비밀번호 폼 로그인**만 압니다. 우리의 apiKey나 accessToken은 모릅니다.
- 그래서 우리 필터가 **먼저** 우리 방식으로 인증합니다. 그 결과를 시큐리티에게 알려주면([06 문서](06-security-context.md)), 뒤의 필터들은 "이미 인증됨"으로 보고 넘어갑니다.

## CustomAuthenticationFilter의 흐름 (108~112강, 130강 기준)

```
1. /api/ 로 시작하지 않음                    → 통과 (홈, h2-console 등)
2. /members/login, logout, join             → 통과 (로그인 전에 쓰는 API)
3. Authorization 헤더 또는 쿠키에서 apiKey, accessToken 꺼내기
     헤더가 있는데 "Bearer "가 아님           → 401-2
4. 둘 다 없음                                → 통과 (110강: 로그인 필요 여부는 인가 단계가 판단)
5. accessToken이 유효 → payload(id, username, name)로 Member 생성 (DB 조회 없음)
   아니면 apiKey로 DB 조회, 없으면           → 401-3
6. accessToken이 있었는데 무효였다면 새로 발급해서 쿠키·헤더로 내려줌
7. SecurityUser(member.getAuthorities()) → SecurityContext 등록 (114·115·118·130강)
   (122강엔 rq.setActor(member)도 했지만, 123강부터 Rq가 SecurityContext에서 꺼내 쓰므로 삭제)
8. filterChain.doFilter → 다음 필터로
```

| 강 | 추가된 것 |
|---|---|
| 105 | 필터 뼈대, `addFilterBefore` |
| 106 | `com.back` 로그 레벨 DEBUG → 필터의 `logger.debug` 확인 |
| 108 | 인증 필요 없는 요청 패스, 헤더·쿠키에서 apiKey·accessToken 얻기 |
| 109 | 순환참조 해결 → [08 문서](08-circular-reference.md) |
| 110 | 둘 다 없으면 통과 |
| 111 | 하나라도 있으면 인증 수행 |
| 112 | 필터 예외를 직접 JSON 응답으로 |

## 필터 예외는 @ControllerAdvice가 못 잡는다 (112강)
- `GlobalExceptionHandler`(`@RestControllerAdvice`)는 **DispatcherServlet 안쪽**, 즉 컨트롤러에서 난 예외만 처리합니다.
- 필터는 그보다 바깥에서 실행됩니다. 그래서 필터에서 `ServiceException`을 던지면 우리 JSON 응답이 나가지 않습니다.
- 해결: 필터 안에서 `try/catch`로 잡아 응답을 직접 씁니다.

```java
try {
    work(request, response, filterChain);
} catch (ServiceException e) {
    RsData<Void> rsData = e.getRsData();
    response.setContentType("application/json;charset=UTF-8");
    response.setStatus(rsData.statusCode());
    response.getWriter().write(Ut.json.toString(rsData));   // 125~126강: 잭슨으로 JSON 생성
}
```
- 112강에는 `"""{"resultCode": "%s", ...}""".formatted(...)`로 손수 만들었지만, 이스케이프 문제 때문에 잭슨으로 바꿨습니다 → [11. JSON](11-json-objectmapper.md)

## 필터의 역할 경계
- 필터는 **"이 사람이 누구인가"만** 판단합니다(인증).
- **"들어와도 되는가"는 판단하지 않습니다.** 그래서 인증 정보가 없는 요청도 통과시킵니다(110강). 막는 일은 인가 규칙이 합니다([07 문서](07-authorization-rules.md)).
- 단, **인증 정보가 있는데 틀린 경우**(Bearer 형식 아님, apiKey 무효)는 필터가 바로 401로 막습니다.

## 이어서 볼 것
- [06. SecurityContext](06-security-context.md)
