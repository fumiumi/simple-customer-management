package com.example.customermanagement.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.LoginUserRepository;

/**
 * LoginUserService の単体テスト。Springは起動せず、リポジトリとPasswordEncoderはモックにする。
 */
@ExtendWith(MockitoExtension.class)
class LoginUserServiceTest {

    @Mock
    private LoginUserRepository loginUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private LoginUserService loginUserService;

    private LoginUser newUser(String password) {
        return new LoginUser("taro", "太郎", password, "taro@example.com", "USER");
    }

    @ParameterizedTest(name = "パスワード [{0}]")
    @NullSource
    @ValueSource(strings = { "", " ", "　", "\t" })
    @DisplayName("登録時、パスワードが未入力・空白だけなら400で、保存しない")
    void createRejectsBlankPassword(String password) {
        assertThatThrownBy(() -> loginUserService.create(newUser(password)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));

        verify(passwordEncoder, never()).encode(any());
        verify(loginUserRepository, never()).save(any());
    }

    @Test
    @DisplayName("登録時、空白を含むパスワードは削らずにそのままハッシュ化して保存する")
    void createKeepsSpacesInPassword() {
        given(passwordEncoder.encode(" my  pass ")).willReturn("hashed");
        given(loginUserRepository.save(any(LoginUser.class))).willAnswer(invocation -> invocation.getArgument(0));

        LoginUser saved = loginUserService.create(newUser(" my  pass "));

        verify(passwordEncoder).encode(" my  pass ");
        assertThat(saved.getPassword()).isEqualTo("hashed");
    }
}
