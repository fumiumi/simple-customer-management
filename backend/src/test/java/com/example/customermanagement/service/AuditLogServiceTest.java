package com.example.customermanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import com.example.customermanagement.model.AuditLog;
import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.AuditLogRepository;
import com.example.customermanagement.repository.LoginUserRepository;

/**
 * AuditLogService の単体テスト。Springは起動せず、リポジトリはモックにする。
 * ログイン状態は、SecurityContextHolder に認証情報を直接入れて作る。
 */
@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private LoginUserRepository loginUserRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @AfterEach
    void clearSecurityContext() {
        // 他のテストにログイン状態を持ち越さない
        SecurityContextHolder.clearContext();
    }

    private void loginAs(String loginId) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                loginId, null, AuthorityUtils.createAuthorityList("ROLE_ADMIN")));
    }

    private AuditLog captureSavedLog() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("ログイン中なら、操作者のIDとDBの名前で記録する")
    void savesOperator() {
        loginAs("admin");
        given(loginUserRepository.findById("admin")).willReturn(Optional.of(
                new LoginUser("admin", "管理者", "$2a$10$hash", "admin@example.com", "ADMIN")));

        auditLogService.save("顧客削除", "processed_customers", "customerId=1");

        AuditLog log = captureSavedLog();
        assertThat(log.getLoginId()).isEqualTo("admin");
        assertThat(log.getUserName()).isEqualTo("管理者");
        assertThat(log.getOperation()).isEqualTo("顧客削除");
        assertThat(log.getTarget()).isEqualTo("processed_customers");
        assertThat(log.getDetail()).isEqualTo("customerId=1");
    }

    @Test
    @DisplayName("ログイン後にユーザーが削除されていても、IDは記録する（名前は空）")
    void savesIdWhenUserDeleted() {
        loginAs("deleted-user");
        given(loginUserRepository.findById("deleted-user")).willReturn(Optional.empty());

        auditLogService.save("顧客削除", "processed_customers", "customerId=1");

        AuditLog log = captureSavedLog();
        assertThat(log.getLoginId()).isEqualTo("deleted-user");
        assertThat(log.getUserName()).isNull();
    }

    @Test
    @DisplayName("ログイン情報がなければ記録しない")
    void skipsWithoutAuthentication() {
        auditLogService.save("顧客削除", "processed_customers", "customerId=1");

        verify(auditLogRepository, never()).save(any());
    }

    @Test
    @DisplayName("匿名ユーザー（未ログイン）なら記録しない")
    void skipsAnonymous() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS").get(0))));

        auditLogService.save("顧客削除", "processed_customers", "customerId=1");

        verify(auditLogRepository, never()).save(any());
    }
}
