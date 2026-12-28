package com.example.customermanagement.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import jakarta.servlet.RequestDispatcher;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.example.customermanagement.model.CustomerStatusName;
import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.model.ProcessedCustomer;
import com.example.customermanagement.repository.AuditLogRepository;
import com.example.customermanagement.repository.CustomerStatusNameRepository;
import com.example.customermanagement.repository.LoginUserRepository;
import com.example.customermanagement.repository.ProcessedCustomerRepository;
import com.example.customermanagement.service.AuditLogService;
import com.example.customermanagement.service.CustomerStatusNameService;
import com.example.customermanagement.service.LoginUserDetailsService;
import com.example.customermanagement.service.LoginUserService;

/**
 * SecurityFilterChain の設定（認証の要否・未ログイン時の応答・CSRF・ログイン・ロールによる認可）のテスト。
 * Web層だけを起動し、DBを使うクラスはモックに差し替える。
 * コントローラーを追加して依存クラスが増えたら、ここに @MockBean を追加する。
 * ログインは本物の LoginUserDetailsService と BCrypt で照合し、リポジトリだけをモックにする。
 */
@WebMvcTest
@Import({ SecurityConfig.class, LoginUserDetailsService.class })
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

    /** DBに指定したID・ロールのユーザーがいる状態を作る。パスワードはBCryptでハッシュ化して保存されている */
    private void givenUserExists(String id, String role) {
        LoginUser loginUser = new LoginUser(
                id, "テストユーザー", passwordEncoder.encode(PASSWORD), id + "@example.com", role);
        given(loginUserRepository.findById(id)).willReturn(Optional.of(loginUser));
    }

    /** DBに admin（ADMIN）がいる状態を作る */
    private void givenAdminExists() {
        givenUserExists("admin", "ADMIN");
    }

    /** admin でログインし、ログイン後のセッションを返す */
    private MockHttpSession loginAsAdmin() throws Exception {
        return loginAs("admin", "ADMIN");
    }

    /** 指定したID・ロールのユーザーでログインし、ログイン後のセッションを返す */
    private MockHttpSession loginAs(String id, String role) throws Exception {
        givenUserExists(id, role);
        MvcResult login = mockMvc.perform(formLogin(LOGIN_URL).userParameter("id").user(id).password(PASSWORD))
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
        @DisplayName("ログイン後のセッションの中身は、すべてRedisに保存できる形（Serializable）になっている")
        void sessionAttributesAreSerializable() throws Exception {
            MockHttpSession session = loginAsAdmin();
            // 実際の画面と同じく、ログイン後にCSRFトークンを取得する（トークンもセッションに入る）
            mockMvc.perform(get("/api/csrf").session(session))
                    .andExpect(status().isOk());

            List<String> names = Collections.list(session.getAttributeNames());
            // セッションが空のまま成功しないよう、ログイン情報とCSRFトークンが入っていることを先に確かめる
            assertThat(names)
                    .contains(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY)
                    .anyMatch(name -> name.endsWith("CSRF_TOKEN"));

            // Spring Session がRedisに保存するときと同じ変換を行う。Serializable でない値があると例外になる
            RedisSerializer<Object> serializer = RedisSerializer.java();
            for (String name : names) {
                assertThatCode(() -> serializer.serialize(session.getAttribute(name)))
                        .as("セッションの属性 %s", name)
                        .doesNotThrowAnyException();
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

    @Nested
    @DisplayName("ロールによる認可")
    class Authorization {

        /**
         * ADMIN限定のAPI。パスの書き間違いやワイルドカードの漏れは、エラーにならず制限が効かないだけなので、
         * メソッドとパスの組み合わせをすべて並べて確かめる。管理系のAPIを追加したら、ここにも追加する。
         */
        static Stream<Arguments> adminApis() {
            return Stream.of(
                    arguments(HttpMethod.GET, "/api/audit-logs"),
                    arguments(HttpMethod.GET, "/api/statuses"),
                    arguments(HttpMethod.POST, "/api/statuses"),
                    arguments(HttpMethod.PUT, "/api/statuses/ST01"),
                    arguments(HttpMethod.DELETE, "/api/statuses/ST01"),
                    arguments(HttpMethod.GET, "/api/users"),
                    arguments(HttpMethod.POST, "/api/users"),
                    arguments(HttpMethod.PUT, "/api/users/admin"),
                    arguments(HttpMethod.DELETE, "/api/users/admin"));
        }

        /** 有効なCSRFトークンとJSONの本文を付けたリクエスト。CSRFの検証を通過させ、ロールの確認まで進める */
        private MockHttpServletRequestBuilder requestWithToken(HttpMethod method, String path) {
            return request(method, path)
                    .with(csrf().asHeader())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{}");
        }

        @ParameterizedTest(name = "{0} {1}")
        @MethodSource("adminApis")
        @WithMockUser(roles = "USER")
        @DisplayName("USERが管理系APIを呼ぶと403（FORBIDDEN）")
        void userIsForbidden(HttpMethod method, String path) throws Exception {
            mockMvc.perform(requestWithToken(method, path))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @ParameterizedTest(name = "{0} {1}")
        @MethodSource("adminApis")
        @WithMockUser(roles = "ADMIN")
        @DisplayName("ADMINが管理系APIを呼ぶと200")
        void adminIsAllowed(HttpMethod method, String path) throws Exception {
            mockMvc.perform(requestWithToken(method, path))
                    .andExpect(status().isOk());
        }

        @ParameterizedTest(name = "{0} {1}")
        @MethodSource("adminApis")
        @DisplayName("未ログインで管理系APIを呼ぶと、403ではなく401")
        void anonymousIsUnauthorized(HttpMethod method, String path) throws Exception {
            mockMvc.perform(requestWithToken(method, path))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("USERがトークンなしで管理系APIを呼ぶと、ロールの確認より先にCSRFで弾かれて403（CSRF_INVALID）")
        void csrfIsCheckedBeforeRole() throws Exception {
            mockMvc.perform(delete("/api/users/admin"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        }

        // @WithMockUser は LoginUserDetailsService を通らないので、DBのロールが権限に変わることは実際のログインで確かめる
        @Test
        @DisplayName("DBのロールがUSERのユーザーでログインすると、管理系APIは403（FORBIDDEN）")
        void loggedInUserIsForbidden() throws Exception {
            MockHttpSession session = loginAs("user", "USER");

            mockMvc.perform(get("/api/users").session(session))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }

        @Test
        @DisplayName("DBのロールがADMINのユーザーでログインすると、管理系APIは200")
        void loggedInAdminIsAllowed() throws Exception {
            MockHttpSession session = loginAsAdmin();

            mockMvc.perform(get("/api/users").session(session))
                    .andExpect(status().isOk());
        }

        @ParameterizedTest(name = "GET {0}")
        @ValueSource(strings = { "/api/customers", "/api/customers/page", "/api/customers/statuses", "/api/dashboard" })
        @WithMockUser(roles = "USER")
        @DisplayName("USERも、顧客・顧客用のステータス一覧・ダッシュボードは閲覧できる")
        void userCanRead(String path) throws Exception {
            mockMvc.perform(get(path))
                    .andExpect(status().isOk());
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("USERも、IDを指定して顧客を1件閲覧できる")
        void userCanReadCustomerById() throws Exception {
            ProcessedCustomer customer = new ProcessedCustomer();
            customer.setName("山田 太郎");
            given(customerRepository.findById(1L)).willReturn(Optional.of(customer));

            mockMvc.perform(get("/api/customers/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("山田 太郎"));
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("USERも、顧客を登録・更新・削除できる")
        void userCanModifyCustomers() throws Exception {
            given(statusNameRepository.findById("ST01"))
                    .willReturn(Optional.of(new CustomerStatusName("ST01", "新規")));
            given(customerRepository.save(any())).willAnswer(invocation -> invocation.getArgument(0));
            given(customerRepository.findById(1L)).willReturn(Optional.of(new ProcessedCustomer()));
            given(customerRepository.existsById(1L)).willReturn(true);
            String customer = "{\"name\":\"山田 太郎\",\"statusCode\":\"ST01\"}";

            mockMvc.perform(post("/api/customers").with(csrf().asHeader())
                    .contentType(MediaType.APPLICATION_JSON).content(customer))
                    .andExpect(status().isOk());
            mockMvc.perform(put("/api/customers/1").with(csrf().asHeader())
                    .contentType(MediaType.APPLICATION_JSON).content(customer))
                    .andExpect(status().isOk());
            mockMvc.perform(delete("/api/customers/1").with(csrf().asHeader()))
                    .andExpect(status().isNoContent());
        }
    }
}
