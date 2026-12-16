# 14. CORS는 시큐리티에서 (132강)

[← 목차로](README.md)

## CORS란
- **출처(origin)** = 프로토콜 + 도메인 + 포트입니다. 예: `http://localhost:3000`
- 브라우저는 보안을 위해 **다른 출처로 보내는 자바스크립트 요청(fetch)** 의 응답을 기본적으로 막습니다(동일 출처 정책, SOP).
- **CORS(Cross-Origin Resource Sharing)**: 서버가 응답 헤더로 "이 출처는 허락한다"고 알려 주면 브라우저가 막지 않는 규칙입니다.
- 막는 주체는 **브라우저**입니다. Postman이나 서버끼리의 요청은 CORS와 상관없습니다.

| 프론트 | API 서버 | 출처 |
|---|---|---|
| `http://localhost:3000` | `http://localhost:8080` | **포트가 달라서 다른 출처** → CORS 필요 |
| `https://cdpn.io` (CodePen) | `http://localhost:8080` | 다른 출처 → CORS 필요 |

## Preflight (사전 요청)
- `Authorization` 헤더를 붙이거나 `PUT`/`DELETE`를 쓰거나 JSON을 보내는 요청 같은 "단순하지 않은 요청"이 있습니다.
- 이런 요청 전에 브라우저는 먼저 **`OPTIONS` 요청으로 허락을 구합니다**.

```
OPTIONS /api/v1/posts
Origin: http://localhost:3000
Access-Control-Request-Method: POST
Access-Control-Request-Headers: Authorization, Content-Type
```

- 서버가 `Access-Control-Allow-Origin: http://localhost:3000` 등으로 답해야 본 요청이 나갑니다.
- **preflight에는 인증 정보(쿠키, Authorization)가 실리지 않습니다.**

## 문제: WebMvcConfig의 CORS 설정 (132강 이전)
```java
// WebMvcConfig (스프링 MVC 단계)
registry.addMapping("/api/**").allowedOrigins(...)...
```
- 스프링 MVC의 CORS 처리는 **DispatcherServlet 안**에서 일어납니다.
- 그런데 시큐리티 필터는 **그보다 먼저** 실행됩니다([04](04-filter.md)).
- 그러면 로그인이 필요한 `/api/v1/posts`(POST)의 preflight는 이렇게 흘러갑니다.
  1. 인증 정보가 없는 OPTIONS 요청이 옵니다.
  2. 시큐리티 인가 규칙 `/api/*/**` authenticated에 걸립니다.
  3. **401로 입구컷**되어 MVC의 CORS 처리까지 가지 못합니다.
  4. 브라우저는 CORS 실패로 보고 본 요청을 보내지 않습니다.

### 직접 확인 (131 코드 + 132의 CorsTest)
| 테스트 | 131 (WebMvcConfig) | 132 (시큐리티 CORS) |
|---|---|---|
| 허용 오리진 preflight → 로그인 필요 API | ❌ **401** | ✅ 200 + Allow-Origin |
| 허용 안 된 오리진 preflight | ❌ 401 | ✅ 403, Allow-Origin 없음 |
| 허용 오리진의 실제 GET (permitAll API) | ✅ | ✅ |

## 해결: 시큐리티에 CORS 등록 (132강)
```java
http.cors(cors -> cors.configurationSource(corsConfigurationSource()))

@Bean
public UrlBasedCorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(List.of("https://cdpn.io", "http://localhost:3000"));
    configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    configuration.setAllowCredentials(true);
    configuration.setAllowedHeaders(List.of("*"));

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", configuration);
    return source;
}
```
- `.cors(...)`를 켜면 시큐리티 필터 체인 **앞쪽에 `CorsFilter`** 가 들어갑니다.
  - preflight는 인증·인가 전에 CorsFilter가 처리해 바로 응답합니다.
  - 허용 안 된 오리진은 403으로 거부합니다.
- 이제 필요 없어진 `WebMvcConfig.java`는 삭제했습니다.

## 설정 항목
| 설정 | 의미 |
|---|---|
| `allowedOrigins` | 허용할 출처 목록 |
| `allowedMethods` | 허용할 HTTP 메서드. preflight 자체인 `OPTIONS`도 포함 |
| `allowedHeaders("*")` | 프론트가 보낼 수 있는 요청 헤더 (`Authorization`, `Content-Type` 등) |
| `allowCredentials(true)` | 쿠키를 주고받는 요청 허용. 프론트도 `fetch(..., { credentials: "include" })`를 써야 함 |
| `registerCorsConfiguration("/api/**", ...)` | 이 설정을 적용할 경로 |

- `allowCredentials(true)`일 때는 `allowedOrigins`에 `"*"`를 쓸 수 없습니다. 아무 사이트나 쿠키를 들고 요청하게 되어 위험하기 때문입니다. 출처를 명시해야 합니다.

## CORS vs SameSite (헷갈리기 쉬움)
| | CORS | SameSite 쿠키 |
|---|---|---|
| 판단 기준 | **출처**(프로토콜+도메인+포트) | **사이트**(대략 등록 도메인) |
| 누가 막나 | 브라우저가 **응답 읽기**를 막음 | 브라우저가 **쿠키 전송**을 막음 |
| 설정 위치 | 서버 응답 헤더 (`SecurityConfig`) | 쿠키 속성 (`Rq.setCookie`) |
| 주 목적 | 다른 출처 JS가 우리 API 응답을 읽는 것 제어 | CSRF 방어 |

## 이어서 볼 것
- [13. 쿠키 보안 속성](13-cookie-security.md)
- [02. SecurityConfig](02-security-config.md)
