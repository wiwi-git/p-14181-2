package com.back.domain.member.member.service;

import com.back.domain.member.member.entity.Member;
import com.back.standard.util.Ut;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class AuthTokenServiceTest {
    @Autowired
    private MemberService memberService;
    @Autowired
    private AuthTokenService authTokenService;

    @Value("${custom.jwt.secretKey}")
    private String secret;
    @Value("${custom.jwt.accessToken.expirationSeconds}")
    private int expireSeconds;

    @Test
    @DisplayName("jjwt 최신 방식으로 JWT 생성, {name=\"Paul\", age=23}, 그리고 payload 추출")
    void t2() {
        // 토큰 만료기간: 1년
        long expireMillis = 1000L * expireSeconds;

        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        SecretKey secretKey = Keys.hmacShaKeyFor(keyBytes);

        // 발행 시간과 만료 시간 설정
        Date issuedAt = new Date();
        Date expiration = new Date(issuedAt.getTime() + expireMillis);

        Map<String, Object> payload = Map.of(
                "name", "Paul",
                "age", 23
        );

        String jwt = Jwts.builder()
                .claims(payload) // 내용
                .issuedAt(issuedAt) // 생성날짜
                .expiration(expiration) // 만료날짜
                .signWith(secretKey) // 키 서명
                .compact();

        assertThat(jwt).isNotBlank();

        // 유효성 체크 : 같은 시크릿 키로 서명을 다시 계산해서 비교한다. 위조/만료면 여기서 예외가 발생한다.
        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(jwt)
                .getPayload();

        // payload 추출 : Claims는 Map이므로 일반 Map으로 옮겨 담을 수 있다. (iat, exp도 함께 들어있다.)
        Map<String, Object> parsedPayload = new LinkedHashMap<>(claims);

        assertThat(parsedPayload)
                .containsAllEntriesOf(payload);
    }

    @Test
    @DisplayName("다른 시크릿 키로 서명된 JWT는 유효성 체크에서 실패한다.")
    void t5() {
        String otherSecret = "zyxwvutsrqponmlkjihgfedcba0987654321zyxwvutsrqponmlkjihgfedcba0987654321";

        // 해커가 자기 키로 만든 토큰이라고 가정
        String forgedJwt = Ut.jwt.toString(
                otherSecret,
                expireSeconds,
                Map.of("id", 1, "username", "admin")
        );

        SecretKey secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(forgedJwt)
        ).isInstanceOf(SignatureException.class);
    }

    @Test
    @DisplayName("Ut.jwt.toString 를 통해서 JWT 생성, {name=\"Paul\", age=23}, 그리고 jwt 유효성 체크, 그리고 payload 추출")
    void t3() {
        Map<String, Object> payload = Map.of("name", "Paul", "age", 23);

        String jwt = Ut.jwt.toString(
                secret,
                expireSeconds,
                payload
        );

        assertThat(jwt).isNotBlank();

        assertThat(Ut.jwt.isValid(secret, jwt)).isTrue();

        Map<String, Object> parsedPayload = Ut.jwt.payload(secret, jwt);

        // 넣은 내용이 그대로 들어있고, jjwt가 자동으로 넣은 발행/만료 시각도 함께 들어있다.
        assertThat(parsedPayload)
                .containsAllEntriesOf(payload)
                .containsKeys("iat", "exp");
    }

    @Test
    @DisplayName("Ut.jwt.payload : 유효하지 않은 JWT(다른 키, 만료, 잘못된 형식)는 null")
    void t10() {
        String otherSecret = "zyxwvutsrqponmlkjihgfedcba0987654321zyxwvutsrqponmlkjihgfedcba0987654321";

        String forgedJwt = Ut.jwt.toString(otherSecret, expireSeconds, Map.of("id", 1, "username", "admin"));
        String expiredJwt = Ut.jwt.toString(secret, -1, Map.of("name", "Paul"));

        // 위조된 토큰의 내용을 믿고 꺼내 쓰면 안 되므로, payload는 아예 null을 돌려줘야 한다.
        assertThat(Ut.jwt.payload(secret, forgedJwt)).isNull();
        assertThat(Ut.jwt.payload(secret, expiredJwt)).isNull();
        assertThat(Ut.jwt.payload(secret, "user1")).isNull();
        assertThat(Ut.jwt.payload(secret, null)).isNull();
    }

    @Test
    @DisplayName("Ut.jwt.isValid : 다른 시크릿 키로 서명된 JWT는 false")
    void t6() {
        String otherSecret = "zyxwvutsrqponmlkjihgfedcba0987654321zyxwvutsrqponmlkjihgfedcba0987654321";

        String forgedJwt = Ut.jwt.toString(
                otherSecret,
                expireSeconds,
                Map.of("id", 1, "username", "admin")
        );

        assertThat(Ut.jwt.isValid(secret, forgedJwt)).isFalse();
    }

    @Test
    @DisplayName("Ut.jwt.isValid : payload를 조작한 JWT는 false")
    void t7() {
        String jwt = Ut.jwt.toString(
                secret,
                expireSeconds,
                Map.of("id", 3, "username", "user1")
        );

        // 헤더.페이로드.서명 중 페이로드만 {"id":1,"username":"admin"}으로 바꿔치기 (서명은 그대로)
        String[] parts = jwt.split("\\.");
        String tamperedPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"id\":1,\"username\":\"admin\"}".getBytes(StandardCharsets.UTF_8));
        String tamperedJwt = parts[0] + "." + tamperedPayload + "." + parts[2];

        assertThat(Ut.jwt.isValid(secret, tamperedJwt)).isFalse();
    }

    @Test
    @DisplayName("Ut.jwt.isValid : 만료된 JWT는 false")
    void t8() {
        // 만료기간을 음수로 주면 발급 시점에 이미 만료된 토큰이 만들어진다.
        String expiredJwt = Ut.jwt.toString(
                secret,
                -1,
                Map.of("name", "Paul")
        );

        assertThat(Ut.jwt.isValid(secret, expiredJwt)).isFalse();
    }

    @Test
    @DisplayName("Ut.jwt.isValid : JWT 형식이 아닌 문자열, 빈 문자열, null은 false")
    void t9() {
        assertThat(Ut.jwt.isValid(secret, "user1")).isFalse();
        assertThat(Ut.jwt.isValid(secret, "")).isFalse();
        assertThat(Ut.jwt.isValid(secret, null)).isFalse();
    }

    @Test
    @DisplayName("authTokenService.genAccessToken(member); 토큰에 회원의 id, username, name이 들어있다.")
    void t4() {
        Member memberUser1 = memberService.findByUsername("user1").get();

        String accessToken = authTokenService.genAccessToken(memberUser1);

        assertThat(accessToken).isNotBlank();

        // genAccessToken이 쓰는 것과 같은 시크릿 키로 서명을 검증하고 페이로드를 꺼낸다.
        Map<String, Object> payload = Ut.jwt.payload(secret, accessToken);

        assertThat(payload).isNotNull();
        // JSON 숫자는 꺼낼 때 Integer로 돌아오므로 Number로 받아서 비교한다.
        assertThat(((Number) payload.get("id")).longValue()).isEqualTo(memberUser1.getId());
        assertThat(payload.get("username")).isEqualTo(memberUser1.getUsername());
        assertThat(payload.get("name")).isEqualTo(memberUser1.getName());
        // 비밀번호 같은 민감정보는 토큰에 들어가면 안 된다.
        assertThat(payload).doesNotContainKey("password");
    }

    @Test
    @DisplayName("authTokenService.payload(accessToken) : id, username, name만 꺼내준다.")
    void t11() {
        Member memberUser1 = memberService.findByUsername("user1").get();

        String accessToken = authTokenService.genAccessToken(memberUser1);

        Map<String, Object> parsedPayload = authTokenService.payload(accessToken);

        // id는 int로 돌려주므로 Member의 id와 그대로 비교할 수 있다.
        assertThat(parsedPayload)
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(
                                "id", memberUser1.getId(),
                                "username", memberUser1.getUsername(),
                                "name", memberUser1.getName()
                        )
                );
        // Ut.jwt.payload와 달리 iat, exp 같은 JWT 내부 정보는 감춘다.
        assertThat(parsedPayload).doesNotContainKeys("iat", "exp");
    }

    @Test
    @DisplayName("설정 파일 : custom.jwt.accessToken.expirationSeconds의 SpEL \"#{60*20}\"은 1200초(20분)로 계산되어 주입된다.")
    void t13() {
        assertThat(expireSeconds).isEqualTo(60 * 20);
        // HS512 서명 키는 최소 64바이트(512비트)여야 한다.
        assertThat(secret.getBytes(StandardCharsets.UTF_8).length).isGreaterThanOrEqualTo(64);
    }

    @Test
    @DisplayName("authTokenService.genAccessToken(member) : 설정 파일의 만료기간(20분)이 토큰에 적용된다.")
    void t14() {
        Member memberUser1 = memberService.findByUsername("user1").get();

        String accessToken = authTokenService.genAccessToken(memberUser1);

        Map<String, Object> payload = Ut.jwt.payload(secret, accessToken);

        assertThat(payload).isNotNull();
        // iat, exp는 초 단위 숫자(epoch seconds)로 들어있다.
        long iat = ((Number) payload.get("iat")).longValue();
        long exp = ((Number) payload.get("exp")).longValue();

        assertThat(exp - iat).isEqualTo(60 * 20);
    }

    @Test
    @DisplayName("authTokenService.payload(accessToken) : 유효하지 않은 토큰이면 null")
    void t12() {
        String otherSecret = "zyxwvutsrqponmlkjihgfedcba0987654321zyxwvutsrqponmlkjihgfedcba0987654321";
        String forgedAccessToken = Ut.jwt.toString(otherSecret, expireSeconds, Map.of("id", 1, "username", "admin"));

        assertThat(authTokenService.payload(forgedAccessToken)).isNull();
        // 75강 대비 : apiKey가 accessToken 자리에 들어와도 예외 없이 null
        assertThat(authTokenService.payload("user1")).isNull();
        assertThat(authTokenService.payload(null)).isNull();
    }
}
