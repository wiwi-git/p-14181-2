# 11. JSON 응답은 잭슨에게 — ObjectMapper, Ut.json (125~127강)

[← 목차로](README.md)

## 문제: 손으로 만든 JSON (125강 이전)
필터와 시큐리티의 401/403 응답을 문자열로 직접 만들고 있었습니다.

```java
response.getWriter().write("""
        {
            "resultCode": "%s",
            "msg": "%s"
        }
        """.formatted(rsData.resultCode(), rsData.msg()));
```

- `msg`에 `"`나 줄바꿈이 들어가면 **JSON이 깨집니다**. 이스케이프를 우리가 직접 챙겨야 합니다.
- 컨트롤러 응답은 잭슨이 만드는데, 필터 응답만 손으로 만들면 **두 응답의 모양이 달라질 수 있습니다**.

## 125강: ObjectMapper 주입
- **잭슨(Jackson)**: 자바 객체 ↔ JSON 변환 라이브러리입니다. 스프링 MVC가 컨트롤러의 리턴값을 JSON으로 바꿀 때 쓰는 것도 잭슨입니다.
- **ObjectMapper**: 잭슨의 변환기 객체입니다. `writeValueAsString(객체)`는 JSON 문자열을 만듭니다.
  - 스프링부트 4는 잭슨 3을 씁니다. 패키지가 `tools.jackson.databind.ObjectMapper`입니다(잭슨 2는 `com.fasterxml.jackson...`).
  - 애너테이션(`@JsonIgnore` 등)은 여전히 `com.fasterxml.jackson.annotation` 패키지입니다.

```java
private final ObjectMapper objectMapper;   // 스프링부트가 빈으로 등록해 둔 것을 주입
...
response.getWriter().write(objectMapper.writeValueAsString(rsData));
```

- `RsData`의 `statusCode`는 `@JsonIgnore`라서 JSON에 나오지 않습니다. HTTP 상태코드로만 씁니다.

## 126강: `Ut.json.toString` — 어디서든 한 줄로
```java
public static class json {
    public static String toString(Object object) {
        return toString(object, null);
    }

    public static String toString(Object object, String defaultValue) {
        try {
            return objectMapper.writeValueAsString(object);
        } catch (Exception e) {
            return defaultValue;   // 실패해도 예외 대신 기본값
        }
    }
}
```
- 필터와 `SecurityConfig`에서 `ObjectMapper` 주입을 없애고 `Ut.json.toString(rsData)`로 바꿨습니다.
- `Ut.jwt`와 같은 모양의 유틸 묶음입니다.

## 127강: ObjectMapper를 직접 만들지 말고 스프링부트 것을 쓰자
126강에서는 `Ut.json` 안에서 `new ObjectMapper()`를 했습니다.

### 왜 하나로 통일하나
- 메모리를 아끼려는 게 **아닙니다**.
- `application.yaml`의 잭슨 설정(날짜 형식, null 처리 등)과 스프링부트가 등록한 모듈은 **스프링부트가 만든 ObjectMapper에만** 적용됩니다.
- `new`로 만든 것은 설정이 빠진 별개의 변환기라서, 컨트롤러 응답과 필터 응답의 JSON 모양이 달라질 수 있습니다.

### 나쁜 구조 → 좋은 구조
| | 코드 | 의존 방향 |
|---|---|---|
| 127 (1차) | `Ut`가 `AppConfig.getObjectMapper()` 호출 | `standard` → `global` ❌ |
| **127-2 (최종)** | `AppConfig`가 `@PostConstruct`에서 `Ut.json.objectMapper = objectMapper` | `global` → `standard` ✅ |

```java
// AppConfig (스프링 쪽)
@Autowired
public void setObjectMapper(ObjectMapper objectMapper) {
    AppConfig.objectMapper = objectMapper;
}

@PostConstruct
public void postConstruct() {
    Ut.json.objectMapper = objectMapper;   // 스프링이 Ut에게 넣어준다
}
```

```java
// Ut (스프링을 모름)
public static ObjectMapper objectMapper;
```

### standard 패키지는 스프링을 몰라야 한다
- `standard.util.Ut`는 어느 프로젝트에도 들고 갈 수 있는 **순수 유틸**이어야 합니다.
- `Ut`가 `AppConfig`(우리 프로젝트의 스프링 설정)를 알면, `Ut`만 떼어 쓸 수 없습니다. **재활용성이 떨어집니다**.
- 그래서 의존 방향을 뒤집어, 스프링 쪽이 유틸에게 **값을 넣어 주는** 방식으로 바꿨습니다.

### @PostConstruct
- 빈이 만들어지고 **의존성 주입이 끝난 직후** 한 번 실행되는 메서드입니다.
- 주입받은 값을 이용한 초기화 작업을 여기서 합니다.

## 테스트
- 기본 변환과 `statusCode` 제외는 **통합 테스트**가 확인합니다. 필터의 401-2 응답을 검사하는 `ApiV1MemberControllerTest` t37이 `resultCode`, `msg`, `statusCode` 없음을 봅니다.
- `UtTest`에는 API로는 재현할 수 없는 경우만 남겼습니다([10. 테스트 전략](10-testing.md#테스트-전략-통합-우선-중복-제거)).

| `UtTest` | 확인하는 것 |
|---|---|
| t3 | 큰따옴표가 이스케이프되어 올바른 JSON (지금 API 메시지에는 따옴표가 없음) |
| t4 | 변환 실패 시 `defaultValue` |
| t5 | `Ut.json.objectMapper`가 스프링부트의 ObjectMapper 빈과 **같은 객체** (127강) |

## 이어서 볼 것
- [02. SecurityConfig](02-security-config.md) — 401/403 응답
- [04. 필터](04-filter.md) — 필터 예외 응답
