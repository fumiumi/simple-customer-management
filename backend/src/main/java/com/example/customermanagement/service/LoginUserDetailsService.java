package com.example.customermanagement.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.LoginUserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class LoginUserDetailsService implements UserDetailsService {

    private final LoginUserRepository loginUserRepository;

    @Override
    public UserDetails loadUserByUsername(String username) {
        LoginUser loginUser = loginUserRepository.findById(username)
                .orElseThrow(() -> new UsernameNotFoundException("ユーザーが存在しません"));

        return User.builder()
                .username(loginUser.getId())
                .password(loginUser.getPassword())
                .roles(loginUser.getRole())
                .build();
    }
}
