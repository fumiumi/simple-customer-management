package com.example.customermanagement.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.customermanagement.repository.LoginUserRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class CurrentUserController {

    private final LoginUserRepository loginUserRepository;

    /**
     * ログイン中のユーザーの id・名前・ロールを返す。
     * セッションにはIDとロールしか保存していないため、名前はDBから取得する（名前の変更もすぐ反映される）。
     * 未ログインのときは、ここに来る前に Spring Security が401を返す。
     */
    @GetMapping
    public ResponseEntity<CurrentUserResponse> getCurrentUser(Authentication authentication) {
        return loginUserRepository.findById(authentication.getName())
                .map(user -> new CurrentUserResponse(user.getId(), user.getName(), user.getRole()))
                .map(ResponseEntity::ok)
                // ログイン後にユーザーが削除された場合は、ログインしていない扱いにする
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    /**
     * /api/me の応答。パスワードやメールアドレスを返さないよう、必要な項目だけを持つ。
     */
    public record CurrentUserResponse(String id, String name, String role) {
    }
}
