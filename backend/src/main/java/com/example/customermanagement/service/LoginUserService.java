package com.example.customermanagement.service;

import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.LoginUserRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LoginUserService {

    private final LoginUserRepository loginUserRepository;
    private final PasswordEncoder passwordEncoder;

    public List<LoginUser> findAll() {
        return loginUserRepository.findAll();
    }

    public LoginUser create(LoginUser user) {
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "パスワードを入力してください");
        }

        if (user.getRole() == null || user.getRole().isBlank()) {
            user.setRole("USER");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        // NOTE: passwordはWRITE_ONLYなので、レスポンスのJSONにはハッシュ値は含まれない
        return loginUserRepository.save(user);
    }

    public LoginUser update(String id, LoginUser user) {
        LoginUser existing = loginUserRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("ユーザーが存在しません"));

        existing.setName(user.getName());
        existing.setEmail(user.getEmail());

        if (user.getRole() != null && !user.getRole().isBlank()) {
            existing.setRole(user.getRole());
        }

        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            existing.setPassword(passwordEncoder.encode(user.getPassword()));
        }

        return loginUserRepository.save(existing);
    }

    public void delete(String id) {
        loginUserRepository.deleteById(id);
    }
}