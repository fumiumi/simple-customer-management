package com.example.customermanagement.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.Optional;

import jakarta.servlet.RequestDispatcher;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.AuditLogRepository;
import com.example.customermanagement.repository.CustomerStatusNameRepository;
import com.example.customermanagement.repository.LoginUserRepository;
import com.example.customermanagement.repository.ProcessedCustomerRepository;
import com.example.customermanagement.service.AuditLogService;
import com.example.customermanagement.service.CustomerStatusNameService;
import com.example.customermanagement.service.LoginUserDetailsService;
import com.example.customermanagement.service.LoginUserService;

/**
 * SecurityFilterChain の設定（認証の要否・未ログイン時の応答・CSRF・ログイン）のテスト。
 * Web層だけを起動し、DBを使うクラスはモックに差し替える。
 * コントローラーを追加して依存クラスが増えたら、ここに @MockBean を追加する。
 * ログインは本物の LoginUserDetailsService と BCrypt で照合し、リポジトリだけをモックにする。
 */
@WebMvcTest
@Import({SecurityConfig.class, LoginUserDetailsService.class})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private ProcessedCustomerRepository customerRepository;
    @MockBean
    private CustomerStatusNameRepository statusNameRepository;
    @MockBean
    private AuditLogRepository auditLogRepository;
    @MockBean
    private LoginUserRepository loginUserRepository;
    @MockBean
    private AuditLogService auditLogService;
    @MockBean
    private CustomerStatusNameService customerStatusNameService;
    @MockBean
    private LoginUserService loginUserService;

    private static final String LOGIN_URL = "/api/login";
    private static final String LOGOUT_URL = "/api/logout";
    private static final String PASSWORD = "correct-password";

    /** DBに admin（ADMIN）がいる状態を作る。パスワードはBCryptでハッシュ化して保存されている */
    private void givenAdminExists() {
        LoginUser admin = new LoginUser(
                "admin", "管理者", passwordEncoder.encode(PASSWORD), "admin@example.com", "ADMIN");
        given(loginUserRepository.findById("admin")).willReturn(Optional.of(admin));
    }

    /** admin でログインし、ログイン後のセッションを返す */
    private MockHttpSession loginAsAdmin() throws Exception {
        givenAdminExists();
        MvcResult login = mockMvc.perform(formLogin(LOGIN_URL).userParameter("id").user("admin").password(PASSWORD))
                .andExpect(status().isNoContent())
                .andReturn();
        return (MockHttpSession) login.getRequest().getSession(false);
    }

    @Nested
    @DisplayName("ログイン")
    class Login {

        @Test
        @DisplayName("正しいIDとパスワードなら204で、ログイン状態になる")
        void loginSucceeds() throws Exception {
            givenAdminExists();

            mockMvc.perform(formLogin(LOGIN_URL).userParameter("id").user("admin").password(PASSWORD))
                    .andExpect(status().isNoContent())
                    .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"));
        }

        @Test
        @DisplayName("パスワードが誤っていれば401で、ログイン状態にならない")
        void wrongPasswordReturns401() throws Exception {
            givenAdminExists();

            mockMvc.perform(formLogin(LOGIN_URL).userParameter("id").user("admin").password("wrong-password"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(unauthenticated());
        }

        @Test
        @DisplayName("存在しないIDなら401（パスワード誤りと同じ応答）")
        void unknownIdReturns401() throws Exception {
            mockMvc.perform(formLogin(LOGIN_URL).userParameter("id").user("nobody").password(PASSWORD))
                    .andExpect(status().isUnauthorized())
                    .andExpect(unauthenticated());
        }

        @Test
        @DisplayName("CSRFトークンなしのログインは403（CSRF_INVALID）")
        void loginWithoutTokenReturns403() throws Exception {
            givenAdminExists();

            mockMvc.perform(post(LOGIN_URL).param("id", "admin").param("password", PASSWORD))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"))
                    .andExpect(unauthenticated());
        }

        @Test
        @DisplayName("ログイン前からあったセッションは、成功時にIDが変わる（セッション固定攻撃の対策）")
        void loginChangesSessionId() throws Exception {
            givenAdminExists();
            MockHttpSession session = new MockHttpSession();
            String idBeforeLogin = session.getId();

            MvcResult result = mockMvc.perform(post(LOGIN_URL)
                            .session(session)
                            .param("id", "admin")
                            .param("password", PASSWORD)
                            .with(csrf().asHeader()))
                    .andExpect(status().isNoContent())
                    .andReturn();

            assertThat(result.getRequest().getSession(false).getId()).isNotEqualTo(idBeforeLogin);
        }

        @Test
        @DisplayName("ログイン後のセッションに、平文のパスワードもハッシュ値も保存されていない")
        void sessionDoesNotContainPassword() throws Exception {
            MockHttpSession session = loginAsAdmin();

            SecurityContext context = (SecurityContext) session.getAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
            UserDetails principal = (UserDetails) context.getAuthentication().getPrincipal();
            assertThat(principal.getUsername()).isEqualTo("admin");
            // 平文のパスワード（ログイン時に送られたもの）
            assertThat(context.getAuthentication().getCredentials()).isNull();
            // DBから読んだハッシュ値
            assertThat(principal.getPassword()).isNull();
            // 以前の実装のように、LoginUser（ハッシュ値を含む）をセッションに入れていない
            for (String name : Collections.list(session.getAttributeNames())) {
                assertThat(session.getAttribute(name)).isNotInstanceOf(LoginUser.class);
            }
        }

        @Test
        @DisplayName("ログイン後は、同じセッションで顧客APIのGETが200")
        void protectedApiReturns200AfterLogin() throws Exception {
            MockHttpSession session = loginAsAdmin();

            mockMvc.perform(get("/api/customers").session(session))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("ログアウト")
    class Logout {

        @Test
        @DisplayName("ログイン中に有効なトークン付きでPOSTすると204で、セッションが破棄される")
        void logoutSucceeds() throws Exception {
            MockHttpSession session = loginAsAdmin();

            mockMvc.perform(post(LOGOUT_URL).session(session).with(csrf().asHeader()))
                    .andExpect(status().isNoContent())
                    .andExpect(unauthenticated());

            assertThat(session.isInvalid()).isTrue();
        }

        @Test
        @DisplayName("ログアウト後は、同じセッションで顧客APIのGETが401")
        void protectedApiReturns401AfterLogout() throws Exception {
            MockHttpSession session = loginAsAdmin();
            mockMvc.perform(post(LOGOUT_URL).session(session).with(csrf().asHeader()))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/customers").session(session))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("トークンなしのログアウトは403（CSRF_INVALID）で、ログインしたまま")
        void logoutWithoutTokenReturns403() throws Exception {
            MockHttpSession session = loginAsAdmin();

            mockMvc.perform(post(LOGOUT_URL).session(session))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));

            mockMvc.perform(get("/api/customers").session(session))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("未ログインでも、有効なトークン付きなら204（結果はどちらもログアウト済み）")
        void anonymousLogoutReturns204() throws Exception {
            mockMvc.perform(post(LOGOUT_URL).with(csrf().asHeader()))
                    .andExpect(status().isNoContent());
        }

        @Test
        @DisplayName("GETではログアウトしない（ログアウトはPOSTだけ）")
        void getDoesNotLogout() throws Exception {
            MockHttpSession session = loginAsAdmin();

            mockMvc.perform(get(LOGOUT_URL).session(session));

            assertThat(session.isInvalid()).isFalse();
            mockMvc.perform(get("/api/customers").session(session))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("未ログイン")
    class Anonymous {

        @Test
        @DisplayName("ログイン必須のAPIをGETすると401。Basic認証の案内は返さない")
        void protectedApiReturns401() throws Exception {
            mockMvc.perform(get("/api/customers"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(header().doesNotExist("WWW-Authenticate"));
        }

        @Test
        @DisplayName("ログイン必須のAPIで401を返すとき、セッションを作らない")
        void protectedApiDoesNotCreateSession() throws Exception {
            MvcResult result = mockMvc.perform(get("/api/customers"))
                    .andExpect(status().isUnauthorized())
                    .andReturn();

            assertThat(result.getRequest().getSession(false)).isNull();
        }

        @Test
        @DisplayName("GET /api/csrf は200で、トークンとヘッダー名を返す")
        void csrfEndpointIsPermitted() throws Exception {
            mockMvc.perform(get("/api/csrf"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").isNotEmpty())
                    .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"));
        }

        @Test
        @DisplayName("GET / は200")
        void rootGetIsPermitted() throws Exception {
            mockMvc.perform(get("/"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("/ で許可するのはGETだけ。有効なトークン付きのPOSTは401")
        void rootPostIsNotPermitted() throws Exception {
            mockMvc.perform(post("/").with(csrf().asHeader()))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("/error は許可され、401に化けずに元のステータスを返す")
        void errorPathIsPermitted() throws Exception {
            mockMvc.perform(get("/error")
                            .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 404))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("トークンなしのPOSTは、認証の確認より先にCSRFで弾かれて403（CSRF_INVALID）")
        void postWithoutTokenReturns403() throws Exception {
            mockMvc.perform(post("/api/customers"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        }

        @Test
        @DisplayName("有効なトークン付きのPOSTは、CSRFを通過して401")
        void postWithValidTokenReturns401() throws Exception {
            mockMvc.perform(post("/api/customers").with(csrf().asHeader()))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("ログイン済み")
    @WithMockUser
    class Authenticated {

        @Test
        @DisplayName("ログイン必須のAPIをGETすると200")
        void protectedApiReturns200() throws Exception {
            mockMvc.perform(get("/api/customers"))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("トークンなしの更新系リクエストは403（CSRF_INVALID）")
        void deleteWithoutTokenReturns403() throws Exception {
            mockMvc.perform(delete("/api/customers/1"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        }

        @Test
        @DisplayName("不正なトークンの更新系リクエストは403（CSRF_INVALID）")
        void deleteWithInvalidTokenReturns403() throws Exception {
            mockMvc.perform(delete("/api/customers/1").with(csrf().asHeader().useInvalidToken()))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        }

        @Test
        @DisplayName("有効なトークン付きの更新系リクエストは成功する")
        void deleteWithValidTokenSucceeds() throws Exception {
            given(customerRepository.existsById(1L)).willReturn(true);

            mockMvc.perform(delete("/api/customers/1").with(csrf().asHeader()))
                    .andExpect(status().isNoContent());
        }
    }
}
