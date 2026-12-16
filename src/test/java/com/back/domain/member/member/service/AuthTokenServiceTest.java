package com.back.domain.member.member.service;

import com.back.standard.util.Ut;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 토큰 발급·검증의 동작(회원 정보 포함, 20분 만료, 위조·조작·만료·잘못된 형식 거부, 재발급)은
 * ApiV1MemberControllerTest 통합 테스트에서 확인한다.
 * 여기에는 API로는 재현할 수 없는 경우만 남긴다.
 */
@SpringBootTest
@ActiveProfiles("test")
public class AuthTokenServiceTest {
    @Autowired
    private AuthTokenService authTokenService;

    @Value("${custom.jwt.secretKey}")
    private String secret;

    @Test
    @DisplayName("설정 파일 : HS512 서명 키는 최소 64바이트(512비트)여야 한다.")
    void t1() {
        assertThat(secret.getBytes(StandardCharsets.UTF_8).length).isGreaterThanOrEqualTo(64);
    }

    @Test
    @DisplayName("payload : null, 빈 문자열이면 예외 없이 null (필터는 빈 토큰이면 호출하지 않으므로 API로는 확인할 수 없다.)")
    void t2() {
        assertThat(authTokenService.payload(null)).isNull();
        assertThat(authTokenService.payload("")).isNull();
        assertThat(Ut.jwt.payload(secret, null)).isNull();
        assertThat(Ut.jwt.payload(secret, "")).isNull();
    }
}
