package com.back.standard.util;

import com.back.global.rsData.RsData;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
public class UtTest {
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Ut.json.toString : 객체를 JSON 문자열로 바꾼다.")
    void t1() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", "홍길동");
        map.put("age", 20);

        assertThat(Ut.json.toString(map)).isEqualTo("{\"name\":\"홍길동\",\"age\":20}");
    }

    @Test
    @DisplayName("Ut.json.toString : RsData의 statusCode는 @JsonIgnore라서 빠진다.")
    void t2() {
        String json = Ut.json.toString(new RsData<Void>("401-1", "로그인 후 이용해주세요."));

        assertThat(json)
                .contains("\"resultCode\":\"401-1\"")
                .contains("\"msg\":\"로그인 후 이용해주세요.\"")
                .doesNotContain("statusCode");
    }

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
