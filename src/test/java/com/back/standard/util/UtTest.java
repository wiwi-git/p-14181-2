package com.back.standard.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ut.json의 기본 변환과 RsData.statusCode 제외는 필터·시큐리티의 401/403 응답을 검증하는
 * 통합 테스트(ApiV1MemberControllerTest t37 등)에서 확인한다.
 * 여기에는 API로는 재현할 수 없는 경우만 남긴다.
 */
@SpringBootTest
@ActiveProfiles("test")
public class UtTest {
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Ut.json.toString : 큰따옴표가 들어 있어도 이스케이프되어 올바른 JSON이 된다.")
    void t3() {
        String json = Ut.json.toString(Map.of("msg", "\"따옴표\""));

        assertThat(json).isEqualTo("{\"msg\":\"\\\"따옴표\\\"\"}");
    }

    static class Broken {
        public String getValue() {
            throw new IllegalStateException("직렬화 실패");
        }
    }

    @Test
    @DisplayName("Ut.json.toString : 변환에 실패하면 defaultValue를 돌려준다.")
    void t4() {
        assertThat(Ut.json.toString(new Broken(), "{}")).isEqualTo("{}");
        assertThat(Ut.json.toString(new Broken())).isNull();
    }

    @Test
    @DisplayName("Ut.json은 따로 만든 ObjectMapper가 아니라 스프링부트가 만든 ObjectMapper 빈을 쓴다. (127강)")
    void t5() {
        assertThat(Ut.json.objectMapper).isSameAs(objectMapper);
    }
}
