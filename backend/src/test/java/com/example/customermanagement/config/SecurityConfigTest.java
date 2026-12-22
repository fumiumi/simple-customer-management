package com.example.customermanagement.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.RequestDispatcher;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.example.customermanagement.repository.AuditLogRepository;
import com.example.customermanagement.repository.CustomerStatusNameRepository;
import com.example.customermanagement.repository.LoginUserRepository;
import com.example.customermanagement.repository.ProcessedCustomerRepository;
import com.example.customermanagement.service.AuditLogService;
import com.example.customermanagement.service.CustomerStatusNameService;
import com.example.customermanagement.service.LoginUserService;

/**
 * SecurityFilterChain の設定（認証の要否・未ログイン時の応答・CSRF）のテスト。
 * Web層だけを起動し、DBを使うクラスはモックに差し替える。
 * コントローラーを追加して依存クラスが増えたら、ここに @MockBean を追加する。
 */
@WebMvcTest
@Import(SecurityConfig.class)
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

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
