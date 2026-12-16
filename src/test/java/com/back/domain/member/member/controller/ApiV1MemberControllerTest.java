package com.back.domain.member.member.controller;

import com.back.domain.member.member.entity.Member;
import com.back.domain.member.member.service.MemberService;
import com.back.standard.util.Ut;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ApiV1MemberControllerTest {
    @Autowired
    private MemberService memberService;
    @Autowired
    private MockMvc mvc;
    @Value("${custom.jwt.secretKey}")
    private String jwtSecretKey;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("회원가입")
    void t1() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        post("/api/v1/members")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "usernew",
                                            "password": "1234",
                                            "nickname": "무명"
                                        }
                                        """)
                )
                .andDo(print());

        Member member = memberService.findByUsername("usernew").get();

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("join"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resultCode").value("201-1"))
                .andExpect(jsonPath("$.msg").value("%s님 환영합니다. 회원가입이 완료되었습니다.".formatted(member.getName())))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.id").value(member.getId()))
                .andExpect(jsonPath("$.data.createDate").value(Matchers.startsWith(member.getCreateDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.data.modifyDate").value(Matchers.startsWith(member.getModifyDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.data.name").value(member.getName()));

        // 비밀번호는 평문이 아니라 BCrypt로 암호화되어 저장된다.
        assertThat(member.getPassword()).isNotEqualTo("1234");
        assertThat(member.getPassword()).startsWith("$2");
        assertThat(passwordEncoder.matches("1234", member.getPassword())).isTrue();
    }

    @Test
    @DisplayName("회원가입, with duplicated username")
    void t3() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        post("/api/v1/members")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "user1",
                                            "password": "1234",
                                            "nickname": "무명"
                                        }
                                        """)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("join"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.resultCode").value("409-1"))
                .andExpect(jsonPath("$.msg").value("이미 존재하는 아이디입니다."));
    }

    @Test
    @DisplayName("로그인")
    void t2() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        post("/api/v1/members/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "user1",
                                            "password": "1234"
                                        }
                                        """)
                )
                .andDo(print());

        Member member = memberService.findByUsername("user1").get();

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("login"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultCode").value("200-1"))
                .andExpect(jsonPath("$.msg").value("%s님 환영합니다.".formatted(member.getName())))
                .andExpect(jsonPath("$.data").exists())
                .andExpect(jsonPath("$.data.item").exists())
                .andExpect(jsonPath("$.data.item.id").value(member.getId()))
                .andExpect(jsonPath("$.data.item.createDate").value(Matchers.startsWith(member.getCreateDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.data.item.modifyDate").value(Matchers.startsWith(member.getModifyDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.data.item.name").value(member.getName()))
                .andExpect(jsonPath("$.data.apiKey").value(member.getApiKey()))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());

        // 로그인에 성공하면 apiKey 쿠키가 생성되어야 한다.
        resultActions
                .andExpect(cookie().exists("apiKey"))
                .andExpect(cookie().value("apiKey", member.getApiKey()))
                // path가 "/"여야 /api/v1/posts 같은 다른 경로 요청에도 쿠키가 전송된다.
                .andExpect(cookie().path("apiKey", "/"))
                // HttpOnly여야 자바스크립트(XSS)로 쿠키를 읽을 수 없다.
                .andExpect(cookie().httpOnly("apiKey", true))
                // 131강: Secure, SameSite=Strict, Domain, MaxAge=1년
                .andExpect(cookie().domain("apiKey", "localhost"))
                .andExpect(cookie().secure("apiKey", true))
                .andExpect(cookie().attribute("apiKey", "SameSite", "Strict"))
                .andExpect(cookie().maxAge("apiKey", 60 * 60 * 24 * 365));

        // accessToken 쿠키도 같은 조건으로 생성되고, 응답 바디의 accessToken과 같은 값이어야 한다.
        String accessToken = JsonPath.read(
                resultActions.andReturn().getResponse().getContentAsString(),
                "$.data.accessToken"
        );

        resultActions
                .andExpect(cookie().exists("accessToken"))
                .andExpect(cookie().value("accessToken", accessToken))
                .andExpect(cookie().path("accessToken", "/"))
                .andExpect(cookie().httpOnly("accessToken", true))
                .andExpect(cookie().domain("accessToken", "localhost"))
                .andExpect(cookie().secure("accessToken", true))
                .andExpect(cookie().attribute("accessToken", "SameSite", "Strict"))
                .andExpect(cookie().maxAge("accessToken", 60 * 60 * 24 * 365));

        // 발급된 accessToken에는 로그인한 회원의 정보가 들어있어야 한다.
        Map<String, Object> payload = Ut.jwt.payload(jwtSecretKey, accessToken);
        assertThat(payload).isNotNull();
        assertThat(payload).containsEntry("id", member.getId());
        assertThat(payload).containsEntry("username", member.getUsername());
        assertThat(payload).containsEntry("name", member.getName());
        // 비밀번호, apiKey 같은 민감정보는 토큰에 들어가면 안 된다. (JWT payload는 누구나 디코딩해서 볼 수 있다.)
        assertThat(payload).doesNotContainKeys("password", "apiKey");
        // 설정 파일의 만료기간(custom.jwt.accessToken.expirationSeconds = 20분)이 적용되어야 한다.
        long iat = ((Number) payload.get("iat")).longValue();
        long exp = ((Number) payload.get("exp")).longValue();
        assertThat(exp - iat).isEqualTo(60 * 20);
    }

    @Test
    @DisplayName("로그인, with not existing username")
    void t4() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        post("/api/v1/members/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "notExistingUser",
                                            "password": "1234"
                                        }
                                        """)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("login"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-1"))
                .andExpect(jsonPath("$.msg").value("존재하지 않는 아이디입니다."))
                .andExpect(cookie().doesNotExist("apiKey"))
                .andExpect(cookie().doesNotExist("accessToken"));
    }

    @Test
    @DisplayName("로그인, with wrong password")
    void t5() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        post("/api/v1/members/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                            "username": "user1",
                                            "password": "wrongPassword"
                                        }
                                        """)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("login"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-2"))
                .andExpect(jsonPath("$.msg").value("비밀번호가 일치하지 않습니다."))
                .andExpect(cookie().doesNotExist("apiKey"))
                .andExpect(cookie().doesNotExist("accessToken"));
    }

    @Test
    @DisplayName("내 정보")
    @WithUserDetails("user1")
    void t6() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.createDate").value(Matchers.startsWith(actor.getCreateDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.modifyDate").value(Matchers.startsWith(actor.getModifyDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.username").value(actor.getUsername()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, without Authorization header")
    void t7() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-1"))
                .andExpect(jsonPath("$.msg").value("로그인 후 이용해주세요."));
    }

    @Test
    @DisplayName("내 정보, with wrong apiKey")
    void t8() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer wrong-api-key")
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-3"))
                .andExpect(jsonPath("$.msg").value("API 키가 유효하지 않습니다."));
    }

    @Test
    @DisplayName("내 정보, with apiKey cookie")
    void t9() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(new Cookie("apiKey", actor.getApiKey()))
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with wrong apiKey cookie")
    void t10() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(new Cookie("apiKey", "wrong-api-key"))
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-3"))
                .andExpect(jsonPath("$.msg").value("API 키가 유효하지 않습니다."));
    }

    @Test
    @DisplayName("내 정보, with blank apiKey cookie")
    void t11() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(new Cookie("apiKey", ""))
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-1"))
                .andExpect(jsonPath("$.msg").value("로그인 후 이용해주세요."));
    }

    @Test
    @DisplayName("내 정보, Authorization 헤더와 apiKey 쿠키가 둘 다 있으면 헤더가 우선")
    void t12() throws Exception {
        Member headerActor = memberService.findByUsername("user1").get();
        Member cookieActor = memberService.findByUsername("user2").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + headerActor.getApiKey())
                                .cookie(new Cookie("apiKey", cookieActor.getApiKey()))
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(headerActor.getId()))
                .andExpect(jsonPath("$.name").value(headerActor.getName()));
    }

    @Test
    @DisplayName("내 정보, with apiKey cookie among other cookies")
    void t13() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(
                                        new Cookie("theme", "dark"),
                                        new Cookie("apiKey", actor.getApiKey()),
                                        new Cookie("lang", "ko")
                                )
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()));
    }

    @Test
    @DisplayName("내 정보, with only unrelated cookie")
    void t14() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(new Cookie("theme", "dark"))
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-1"))
                .andExpect(jsonPath("$.msg").value("로그인 후 이용해주세요."));
    }

    @Test
    @DisplayName("로그아웃")
    void t16() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        delete("/api/v1/members/logout")
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultCode").value("200-1"))
                .andExpect(jsonPath("$.msg").value("로그아웃 되었습니다."))
                // 브라우저가 기존 쿠키를 지우려면 같은 이름·같은 path로, maxAge=0인 쿠키를 받아야 한다.
                .andExpect(cookie().exists("apiKey"))
                .andExpect(cookie().value("apiKey", ""))
                .andExpect(cookie().maxAge("apiKey", 0))
                .andExpect(cookie().path("apiKey", "/"))
                .andExpect(cookie().httpOnly("apiKey", true))
                // accessToken 쿠키도 같은 방식으로 삭제되어야 한다.
                .andExpect(cookie().exists("accessToken"))
                .andExpect(cookie().value("accessToken", ""))
                .andExpect(cookie().maxAge("accessToken", 0))
                .andExpect(cookie().path("accessToken", "/"))
                .andExpect(cookie().httpOnly("accessToken", true))
                // 삭제용 쿠키도 domain 등 속성이 같아야 브라우저가 같은 쿠키로 보고 지운다.
                .andExpect(cookie().domain("apiKey", "localhost"))
                .andExpect(cookie().secure("apiKey", true))
                .andExpect(cookie().attribute("apiKey", "SameSite", "Strict"))
                .andExpect(cookie().domain("accessToken", "localhost"))
                .andExpect(cookie().secure("accessToken", true))
                .andExpect(cookie().attribute("accessToken", "SameSite", "Strict"));
    }

    @Test
    @DisplayName("로그아웃, with apiKey, accessToken cookie")
    void t17() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        delete("/api/v1/members/logout")
                                .cookie(
                                        new Cookie("apiKey", actor.getApiKey()),
                                        new Cookie("accessToken", actorAccessToken)
                                )
                )
                .andDo(print());

        // 로그인 상태(쿠키 보유)에서 로그아웃하면 쿠키를 비우고 만료시키는 응답을 받아야 한다.
        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultCode").value("200-1"))
                .andExpect(cookie().value("apiKey", ""))
                .andExpect(cookie().maxAge("apiKey", 0))
                .andExpect(cookie().path("apiKey", "/"))
                .andExpect(cookie().value("accessToken", ""))
                .andExpect(cookie().maxAge("accessToken", 0))
                .andExpect(cookie().path("accessToken", "/"));
    }

    @Test
    @DisplayName("내 정보, with Bearer but empty apiKey")
    void t15() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer ")
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-1"))
                .andExpect(jsonPath("$.msg").value("로그인 후 이용해주세요."));
    }

    @Test
    @DisplayName("내 정보, with apiKey, accessToken header")
    void t18() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey() + " " + actorAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with wrong apiKey, with valid accessToken header : accessToken이 유효하면 apiKey는 확인하지 않는다.")
    void t19() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer wrong-api-key " + actorAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with valid apiKey, with wrong accessToken header : accessToken이 유효하지 않으면 apiKey로 인증한다.")
    void t20() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey() + " wrong-access-token")
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with wrong apiKey, with wrong accessToken header")
    void t21() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer wrong-api-key wrong-access-token")
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-3"))
                .andExpect(jsonPath("$.msg").value("API 키가 유효하지 않습니다."));
    }

    @Test
    @DisplayName("내 정보, apiKey와 accessToken의 회원이 다르면 accessToken의 회원으로 인증한다.")
    void t22() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        Member otherMember = memberService.findByUsername("user2").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + otherMember.getApiKey() + " " + actorAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with wrong apiKey cookie, with valid accessToken cookie")
    void t23() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(
                                        new Cookie("apiKey", "wrong-api-key"),
                                        new Cookie("accessToken", actorAccessToken)
                                )
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with valid apiKey cookie, with wrong accessToken cookie")
    void t24() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(
                                        new Cookie("apiKey", actor.getApiKey()),
                                        new Cookie("accessToken", "wrong-access-token")
                                )
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with only accessToken cookie : 122강부터 필터가 인증하므로 apiKey 없이 유효한 accessToken만 있어도 인증된다.")
    void t25() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(new Cookie("accessToken", actorAccessToken))
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with only wrong accessToken cookie : apiKey도 없고 accessToken도 무효면 401-3")
    void t36() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(new Cookie("accessToken", "wrong-access-token"))
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-3"))
                .andExpect(jsonPath("$.msg").value("API 키가 유효하지 않습니다."))
                .andExpect(result -> assertThat(result.getHandler()).isNull());
    }

    @Test
    @DisplayName("내 정보, with accessToken signed by other secret : 위조된 accessToken은 무시하고 apiKey로 인증한다.")
    void t26() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        Member admin = memberService.findByUsername("admin").get();

        // 해커가 다른 키로 admin 행세를 하는 토큰을 만든 상황
        String forgedAccessToken = Ut.jwt.toString(
                "zyxwvutsrqponmlkjihgfedcba0987654321zyxwvutsrqponmlkjihgfedcba0987654321",
                60 * 20,
                Map.of("id", admin.getId(), "username", admin.getUsername(), "name", admin.getName())
        );

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey() + " " + forgedAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value(actor.getName()));
    }

    @Test
    @DisplayName("내 정보, with valid accessToken : 토큰에 없는 createDate, modifyDate도 DB에서 가져와 응답한다.")
    void t27() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer wrong-api-key " + actorAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.createDate").value(Matchers.startsWith(actor.getCreateDate().toString().substring(0, 20))))
                .andExpect(jsonPath("$.modifyDate").value(Matchers.startsWith(actor.getModifyDate().toString().substring(0, 20))));
    }

    @Test
    @DisplayName("내 정보, with valid accessToken : 토큰 발급 후 이름이 바뀌어도 최신 이름을 응답한다.")
    void t28() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        // 토큰에는 발급 당시 이름("유저1")이 들어간다.
        String actorAccessToken = memberService.genAccessToken(actor);

        // 토큰 발급 이후 이름이 바뀐 상황
        actor.setName("새이름");

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer wrong-api-key " + actorAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(jsonPath("$.name").value("새이름"));
    }

    @Test
    @DisplayName("내 정보, with valid apiKey, with wrong accessToken header : apiKey로 인증하고 accessToken을 재발급한다.")
    void t29() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey() + " wrong-access-token")
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(cookie().path("accessToken", "/"))
                .andExpect(cookie().httpOnly("accessToken", true))
                .andExpect(result -> assertReissuedAccessToken(result.getResponse(), actor));
    }

    @Test
    @DisplayName("내 정보, with valid apiKey cookie, with wrong accessToken cookie : apiKey로 인증하고 accessToken을 재발급한다.")
    void t30() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .cookie(
                                        new Cookie("apiKey", actor.getApiKey()),
                                        new Cookie("accessToken", "wrong-access-token")
                                )
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(cookie().path("accessToken", "/"))
                .andExpect(cookie().httpOnly("accessToken", true))
                .andExpect(result -> assertReissuedAccessToken(result.getResponse(), actor));
    }

    @Test
    @DisplayName("내 정보, with valid accessToken : accessToken이 유효하면 재발급하지 않는다.")
    void t31() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        String actorAccessToken = memberService.genAccessToken(actor);

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey() + " " + actorAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Authorization"))
                .andExpect(cookie().doesNotExist("accessToken"));
    }

    @Test
    @DisplayName("내 정보, with apiKey only : accessToken을 보내지 않았다면 재발급하지 않는다.")
    void t32() throws Exception {
        Member actor = memberService.findByUsername("user1").get();

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey())
                )
                .andDo(print());

        resultActions
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("Authorization"))
                .andExpect(cookie().doesNotExist("accessToken"));
    }

    @Test
    @DisplayName("내 정보, with wrong apiKey, with wrong accessToken : 둘 다 틀리면 재발급 없이 401-3")
    void t33() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer wrong-api-key wrong-access-token")
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-3"))
                .andExpect(header().doesNotExist("Authorization"))
                .andExpect(cookie().doesNotExist("accessToken"));
    }

    // 재발급된 accessToken: 응답 헤더와 쿠키에 같은 값이 실리고, 우리 키로 서명된 해당 회원의 토큰이어야 한다.
    private void assertReissuedAccessToken(MockHttpServletResponse response, Member actor) {
        String headerAuthorization = response.getHeader("Authorization");
        Cookie accessTokenCookie = response.getCookie("accessToken");

        assertThat(headerAuthorization).isNotBlank();
        assertThat(accessTokenCookie).isNotNull();
        assertThat(accessTokenCookie.getValue()).isEqualTo(headerAuthorization);

        Map<String, Object> payload = Ut.jwt.payload(jwtSecretKey, headerAuthorization);
        assertThat(payload).isNotNull();
        assertThat(payload).containsEntry("id", actor.getId());
        assertThat(payload).containsEntry("username", actor.getUsername());
        assertThat(payload).containsEntry("name", actor.getName());
    }

    @Test
    @DisplayName("내 정보, Authorization 헤더가 Bearer 형식이 아닐 때 : 필터에서 401-2, 응답 JSON은 잭슨이 만든다.")
    void t37() throws Exception {
        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "key")
                )
                .andDo(print());

        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType("application/json;charset=UTF-8"))
                .andExpect(jsonPath("$.resultCode").value("401-2"))
                .andExpect(jsonPath("$.msg").value("Authorization 헤더가 Bearer 형식이 아닙니다."))
                // RsData의 statusCode는 @JsonIgnore라서 응답 JSON에 나오면 안 된다.
                .andExpect(jsonPath("$.statusCode").doesNotExist())
                .andExpect(result -> assertThat(result.getHandler()).isNull());
    }

    @Test
    @DisplayName("내 정보, with valid apiKey, with expired accessToken header : 만료된 accessToken은 무시하고 apiKey로 인증한 뒤 재발급한다.")
    void t38() throws Exception {
        Member actor = memberService.findByUsername("user1").get();
        // 만료기간을 음수로 주면 발급 시점에 이미 만료된, 서명은 올바른 토큰이 만들어진다.
        String expiredAccessToken = Ut.jwt.toString(
                jwtSecretKey,
                -1,
                Map.of("id", actor.getId(), "username", actor.getUsername(), "name", actor.getName())
        );

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/members/me")
                                .header("Authorization", "Bearer " + actor.getApiKey() + " " + expiredAccessToken)
                )
                .andDo(print());

        resultActions
                .andExpect(handler().handlerType(ApiV1MemberController.class))
                .andExpect(handler().methodName("me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(actor.getId()))
                .andExpect(result -> assertReissuedAccessToken(result.getResponse(), actor));
    }

    @Test
    @DisplayName("관리자 API, with payload-tampered accessToken : 서명은 그대로 두고 payload만 admin으로 바꾼 토큰은 거부된다.")
    void t39() throws Exception {
        Member user1 = memberService.findByUsername("user1").get();
        Member admin = memberService.findByUsername("admin").get();
        String user1AccessToken = memberService.genAccessToken(user1);

        // 헤더.페이로드.서명 중 페이로드만 admin 정보로 바꿔치기 (서명은 user1 토큰의 것 그대로)
        String[] parts = user1AccessToken.split("\\.");
        String tamperedPayload = Base64.getUrlEncoder().withoutPadding().encodeToString(
                Ut.json.toString(Map.of("id", admin.getId(), "username", admin.getUsername(), "name", admin.getName()))
                        .getBytes(StandardCharsets.UTF_8)
        );
        String tamperedAccessToken = parts[0] + "." + tamperedPayload + "." + parts[2];

        ResultActions resultActions = mvc
                .perform(
                        get("/api/v1/adm/members")
                                .header("Authorization", "Bearer wrong-api-key " + tamperedAccessToken)
                )
                .andDo(print());

        // 서명 검증에 실패하므로 토큰을 믿지 않고 apiKey로 넘어가는데, apiKey도 틀려서 401-3
        resultActions
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.resultCode").value("401-3"))
                .andExpect(result -> assertThat(result.getHandler()).isNull());
    }
}
