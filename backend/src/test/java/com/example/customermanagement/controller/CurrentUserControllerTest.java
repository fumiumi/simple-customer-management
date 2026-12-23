package com.example.customermanagement.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import com.example.customermanagement.config.SecurityConfig;
import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.LoginUserRepository;

/**
 * GET /api/me のテスト。CurrentUserController だけを起動し、リポジトリはモックにする。
 */
@WebMvcTest(CurrentUserController.class)
@Import(SecurityConfig.class)
class CurrentUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LoginUserRepository loginUserRepository;

    @Test
    @DisplayName("未ログインなら401")
    void anonymousReturns401() throws Exception {
        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    @DisplayName("ログイン中のユーザーの id・名前・ロールを返す。パスワードとメールアドレスは返さない")
    void returnsCurrentUser() throws Exception {
        given(loginUserRepository.findById("admin")).willReturn(Optional.of(
                new LoginUser("admin", "管理者", "$2a$10$hash", "admin@example.com", "ADMIN")));

        mockMvc.perform(get("/api/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("admin"))
                .andExpect(jsonPath("$.name").value("管理者"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    @WithMockUser(username = "deleted-user")
    @DisplayName("ログイン後にユーザーが削除されていたら401")
    void deletedUserReturns401() throws Exception {
        given(loginUserRepository.findById("deleted-user")).willReturn(Optional.empty());

        mockMvc.perform(get("/api/me"))
                .andExpect(status().isUnauthorized());
    }
}
