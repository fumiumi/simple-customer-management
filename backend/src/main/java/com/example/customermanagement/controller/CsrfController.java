package com.example.customermanagement.controller;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/csrf")
public class CsrfController {

    /**
     * Get CSRF Token
     */
    @GetMapping
    public CsrfToken getCsrf(CsrfToken csrfToken) {
        // CsrfToken を引数に書くと、Spring Security が今のセッションのトークンを渡してくれる。
        // 戻り値はJSON（token・headerName・parameterName）に変換される。
        return csrfToken;
    }
}
