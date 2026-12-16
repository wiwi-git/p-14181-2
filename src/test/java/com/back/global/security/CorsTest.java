package com.back.global.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Transactional
public class CorsTest {
    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("preflight, 허용된 오리진 : 로그인이 필요한 API라도 preflight(OPTIONS)는 시큐리티가 CORS 단계에서 통과시킨다.")
    void t1() throws Exception {
        mvc
                .perform(
                        options("/api/v1/posts")
                                .header("Origin", "http://localhost:3000")
                                .header("Access-Control-Request-Method", "POST")
                                .header("Access-Control-Request-Headers", "Authorization, Content-Type")
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    @DisplayName("preflight, 허용되지 않은 오리진 : 403으로 거부되고 CORS 응답 헤더가 없다.")
    void t2() throws Exception {
        mvc
                .perform(
                        options("/api/v1/posts")
                                .header("Origin", "https://evil.example.com")
                                .header("Access-Control-Request-Method", "POST")
                )
                .andDo(print())
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    @DisplayName("실제 요청, 허용된 오리진 : 응답에 Access-Control-Allow-Origin이 붙는다.")
    void t3() throws Exception {
        mvc
                .perform(
                        get("/api/v1/posts")
                                .header("Origin", "https://cdpn.io")
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://cdpn.io"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }
}
