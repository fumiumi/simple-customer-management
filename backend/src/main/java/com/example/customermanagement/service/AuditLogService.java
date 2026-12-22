package com.example.customermanagement.service;

import com.example.customermanagement.model.AuditLog;
import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.repository.AuditLogRepository;
import com.example.customermanagement.repository.LoginUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final LoginUserRepository loginUserRepository;

    /**
     * 操作の監査ログを保存する。操作者は、Spring Security のログイン情報から取得する。
     * ログインしていない場合は記録しない（顧客APIはログイン必須なので、通常は起きない）。
     */
    public void save(String operation, String target, String detail) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return;
        }

        // authentication.getName() は、LoginUserDetailsService で username に入れたログインID
        String loginId = authentication.getName();
        // セッションには名前を保存していないため、DBから取得する。ユーザーが削除済みなら名前は空にする
        String userName = loginUserRepository.findById(loginId)
                .map(LoginUser::getName)
                .orElse(null);

        AuditLog log = new AuditLog();
        log.setLoginId(loginId);
        log.setUserName(userName);
        log.setOperation(operation);
        log.setTarget(target);
        log.setDetail(detail);

        auditLogRepository.save(log);
    }
}
