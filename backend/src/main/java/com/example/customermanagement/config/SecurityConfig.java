package com.example.customermanagement.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfException;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/csrf", "/api/login", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/").permitAll()
                .requestMatchers("/api/audit-logs/**", "/api/statuses/**", "/api/users/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginProcessingUrl("/api/login")
                .usernameParameter("id")
                .successHandler((request, response, authentication) ->
                    response.setStatus(HttpStatus.NO_CONTENT.value())
                )
                .failureHandler((request, response, exception) ->
                    response.setStatus(HttpStatus.UNAUTHORIZED.value())
                )
            )
            .logout(logout -> logout
                .logoutUrl("/api/logout")
                .logoutSuccessHandler((request, response, authentication) ->
                    response.setStatus(HttpStatus.NO_CONTENT.value())
                )
            )
            .exceptionHandling(exception -> exception
                // 未ログインでログイン必須のパスにアクセスしたら、401だけを返す
                .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                // 403にするときの処理。CSRFの検証で弾いたときと、権限が足りないときの両方で使われる
                .accessDeniedHandler(this::handleAccessDenied)
            )
            // 未ログインで弾いたリクエストをセッションに保存しない（ログイン後に元のページへ戻す仕組みは使わない）。
            // 有効のままだと、未ログインのリクエストのたびにセッションが作られる
            .requestCache(cache -> cache.disable());

        return http.build();
    }

    /**
     * 403の本文に、原因を表すコードを付けて返す。フロントはこのコードで原因を見分ける。
     * - CSRFトークンがない・一致しない：{"code":"CSRF_INVALID"}
     * - ログイン済みだが権限が足りない：{"code":"FORBIDDEN"}
     */
    private void handleAccessDenied(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception) throws IOException {
        // CSRFの検証で弾いたときの例外は、AccessDeniedException の子クラスの CsrfException になる
        String code = exception instanceof CsrfException ? "CSRF_INVALID" : "FORBIDDEN";

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"code\":\"" + code + "\"}");
    }
}
