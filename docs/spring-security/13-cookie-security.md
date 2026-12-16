# 13. 쿠키 보안 속성 — HttpOnly, Secure, SameSite, Domain, MaxAge (131강)

[← 목차로](README.md)

## 현재 `Rq.setCookie`

```java
Cookie cookie = new Cookie(name, value);
cookie.setPath("/");
cookie.setHttpOnly(true);
cookie.setDomain("localhost");
cookie.setSecure(true);
cookie.setAttribute("SameSite", "Strict");

if (value.isBlank()) cookie.setMaxAge(0);
else cookie.setMaxAge(60 * 60 * 24 * 365);
```

## 속성별 의미

| 속성 | 값 | 의미 | 막는 공격·문제 |
|---|---|---|---|
| `Path` | `/` | 이 경로 아래 모든 요청에 쿠키 전송 | `/api/v1/members`에서 받은 쿠키가 `/api/v1/posts`에 안 가는 문제 |
| `HttpOnly` | true | 자바스크립트(`document.cookie`)로 읽을 수 없음 | **XSS**로 토큰 탈취 |
| `Secure` | true | **HTTPS 요청에만** 쿠키 전송 | 평문 HTTP 도청(중간자 공격) |
| `SameSite` | `Strict` | **다른 사이트에서 시작된 요청**에는 쿠키를 보내지 않음 | **CSRF** |
| `Domain` | `localhost` | 이 도메인으로 가는 요청에만 전송 | - |
| `Max-Age` | 1년 / 0 | 쿠키 수명(초). 0이면 즉시 삭제 | 브라우저를 닫으면 로그인이 풀리는 문제 |

### Secure와 localhost
- `Secure`면 HTTPS에서만 전송되는데, 개발 서버는 `http://localhost`입니다.
- 브라우저들은 **localhost를 안전한 출처로 예외 취급**하므로 개발 중에도 동작합니다.
- 배포 환경은 HTTPS여야 합니다.

### SameSite 세 가지
| 값 | 다른 사이트에서 시작된 요청에 쿠키 전송 |
|---|---|
| `Strict` | 전혀 안 보냄 (링크 클릭으로 넘어와도 안 보냄) |
| `Lax` | 최상위 이동(링크 클릭)의 GET만 보냄. 요즘 브라우저 기본값 |
| `None` | 항상 보냄. 반드시 `Secure`와 함께 써야 함 |

- [02 문서](02-security-config.md)에서 "csrf를 끄면 쿠키 인증에서 다른 방어가 필요하다"고 했는데, 그 방어가 바로 `SameSite=Strict`입니다.
- "사이트(site)"는 대략 등록 도메인 단위입니다. 예를 들어 `localhost:3000`과 `localhost:8080`은 **포트만 달라서 같은 사이트**입니다. 그래서 같은 사이트의 프론트에서 보낸 요청에는 쿠키가 갑니다(CORS의 "출처(origin)"와는 기준이 다릅니다. [14 문서](14-cors.md)).

### Max-Age
- 지정하지 않으면 **세션 쿠키**가 되어 브라우저를 닫을 때 사라집니다.
- 1년으로 주면 로그인이 오래 유지됩니다.
  - apiKey는 수명이 길어도 서버에서 언제든 바꿀 수 있습니다.
  - accessToken은 쿠키가 남아 있어도 **JWT 자체의 만료 시간**이 지나면 무효입니다. 그러면 필터가 apiKey로 재발급합니다([04](04-filter.md)).

### Domain = localhost
- 강의 실습 기준의 값입니다. 실제 배포에서는 서비스 도메인으로 바꾸거나 설정 파일로 빼야 합니다.

## 쿠키 삭제도 같은 속성으로
- 브라우저는 **이름 + Domain + Path**가 같아야 같은 쿠키로 봅니다.
- 그래서 로그아웃 때 보내는 삭제용 쿠키(`Max-Age=0`, 빈 값)도 같은 `setCookie`를 거쳐 같은 속성을 갖게 합니다(`deleteCookie` → `setCookie(name, null)`).

## 테스트 (로그인·로그아웃)
```java
.andExpect(cookie().domain("apiKey", "localhost"))
.andExpect(cookie().secure("apiKey", true))
.andExpect(cookie().attribute("apiKey", "SameSite", "Strict"))
.andExpect(cookie().maxAge("apiKey", 60 * 60 * 24 * 365))   // 로그아웃은 0
```

## 이어서 볼 것
- [14. CORS](14-cors.md)
