package com.example.customermanagement.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.servlet.ServletException;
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
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfException;

@Configuration
public class SecurityConfig {

    /** CSRFエラー以外の403（#12 の権限不足など）は、Spring Security の既定の処理に任せる */
    private final AccessDeniedHandler defaultAccessDeniedHandler = new AccessDeniedHandlerImpl();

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
                // 403にするときの処理。CSRFの検証で弾いたときにも、この処理が使われる
                .accessDeniedHandler(this::handleAccessDenied)
            )
            // 未ログインで弾いたリクエストをセッションに保存しない（ログイン後に元のページへ戻す仕組みは使わない）。
            // 有効のままだと、未ログインのリクエストのたびにセッションが作られる
            .requestCache(cache -> cache.disable());

        return http.build();
    }

    /**
     * CSRFトークンがない・一致しないときは、403に {"code":"CSRF_INVALID"} を付けて返す。
     * フロントはこのコードを見て、権限不足の403と区別し、ログイン画面へ戻す。
     */
    private void handleAccessDenied(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception) throws IOException, ServletException {
        if (exception instanceof CsrfException) {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"code\":\"CSRF_INVALID\"}");
            return;
        }
        defaultAccessDeniedHandler.handle(request, response, exception);
    }
}
