package com.example.customermanagement;

import com.example.customermanagement.model.AuditLog;
import com.example.customermanagement.model.CustomerStatusName;
import com.example.customermanagement.model.LoginUser;
import com.example.customermanagement.model.ProcessedCustomer;
import com.example.customermanagement.repository.AuditLogRepository;
import com.example.customermanagement.repository.CustomerStatusNameRepository;
import com.example.customermanagement.repository.LoginUserRepository;
import com.example.customermanagement.repository.ProcessedCustomerRepository;
import com.example.customermanagement.service.LoginUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    private final CustomerStatusNameRepository statusNameRepository;
    private final ProcessedCustomerRepository customerRepository;
    private final AuditLogRepository auditLogRepository;
    private final JdbcTemplate jdbcTemplate;
    private final LoginUserRepository loginUserRepository;
    private final LoginUserService loginUserService;
    private final String initialAdminPassword;
    private final String initialUserPassword;

    public DataInitializer(
            CustomerStatusNameRepository statusNameRepository,
            ProcessedCustomerRepository customerRepository,
            AuditLogRepository auditLogRepository,
            JdbcTemplate jdbcTemplate,
            LoginUserRepository loginUserRepository,
            LoginUserService loginUserService,
            @Value("${app.initial-user.admin-password}") String initialAdminPassword,
            @Value("${app.initial-user.user-password}") String initialUserPassword) {
        this.statusNameRepository = statusNameRepository;
        this.customerRepository = customerRepository;
        this.auditLogRepository = auditLogRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.loginUserRepository = loginUserRepository;
        this.loginUserService = loginUserService;
        this.initialAdminPassword = initialAdminPassword;
        this.initialUserPassword = initialUserPassword;
    }

    @Override
    public void run(String... args) {
        dropStaleCustomerIdColumn();
        initializeStatusNames();
        initializeCustomers();
        initializeAuditLogs();
        initializeLoginUser("admin", "初期管理者", "admin@example.com", "ADMIN",
                initialAdminPassword, "INITIAL_ADMIN_PASSWORD");
        initializeLoginUser("user", "初期ユーザー", "user@example.com", "USER",
                initialUserPassword, "INITIAL_USER_PASSWORD");
    }

    private void dropStaleCustomerIdColumn() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM information_schema.columns WHERE table_name = 'processed_customers' AND column_name = 'customer_id'",
                Integer.class);
        if (count != null && count > 0) {
            jdbcTemplate.execute("ALTER TABLE processed_customers DROP COLUMN customer_id");
        }
    }

    private void initializeStatusNames() {
        if (statusNameRepository.count() == 0) {
            List<CustomerStatusName> defaultStatuses = List.of(
                    new CustomerStatusName("ST01", "新規"),
                    new CustomerStatusName("ST02", "アクティブ"),
                    new CustomerStatusName("ST03", "非アクティブ"),
                    new CustomerStatusName("ST04", "退会"));
            statusNameRepository.saveAll(defaultStatuses);
        }
    }

    private void initializeCustomers() {
        if (customerRepository.count() > 0) {
            return;
        }
        List<ProcessedCustomer> samples = List.of(
                customer("山田 太郎", "taro.yamada@example.com", "090-1234-5678", "ST02", "アクティブ"),
                customer("佐藤 美咲", "misaki.sato@example.com", "080-2345-6789", "ST01", "新規"),
                customer("鈴木 一郎", "ichiro.suzuki@example.com", "070-3456-7890", "ST02", "アクティブ"),
                customer("高橋 絢子", "ayako.takahashi@example.com", "090-4567-8901", "ST03", "非アクティブ"),
                customer("田中 健太", "kenta.tanaka@example.com", "080-5678-9012", "ST04", "退会"),
                customer("伊藤 由美", "yumi.ito@example.com", "070-6789-0123", "ST02", "アクティブ"),
                customer("渡辺 浩二", "koji.watanabe@example.com", "090-7890-1234", "ST01", "新規"),
                customer("山本 さくら", "sakura.yamamoto@example.com", "080-8901-2345", "ST02", "アクティブ"),
                customer("中村 大輔", "daisuke.nakamura@example.com", "070-9012-3456", "ST03", "非アクティブ"),
                customer("小林 花子", "hanako.kobayashi@example.com", "090-0123-4567", "ST02", "アクティブ"),
                customer("加藤 誠", "makoto.kato@example.com", "080-1234-5670", "ST04", "退会"),
                customer("吉田 恵", "megumi.yoshida@example.com", "070-2345-6781", "ST01", "新規"),
                customer("山口 拓也", "takuya.yamaguchi@example.com", "090-3456-7892", "ST02", "アクティブ"),
                customer("松本 千春", "chiharu.matsumoto@example.com", "080-4567-8903", "ST03", "非アクティブ"),
                customer("井上 雄太", "yuta.inoue@example.com", "070-5678-9014", "ST02", "アクティブ"));
        customerRepository.saveAll(samples);
    }

    /**
     * MISSION 1における監査ログUIの確認用シードデータ。
     * TODO: 本番相当環境では投入されないように実行環境を分離する。
     */
    private void initializeAuditLogs() {
        if (auditLogRepository.count() > 0) {
            return;
        }

        List<AuditLog> samples = new ArrayList<>();

        String[] operations = {
                "顧客登録",
                "顧客更新",
                "顧客削除"
        };

        LocalDateTime now = LocalDateTime.now();

        for (int i = 0; i < 10; i++) {
            AuditLog log = new AuditLog();

            log.setLoginId("seed-audit-user");
            log.setUserName("テストユーザー");
            log.setOperation(operations[i % operations.length]);
            log.setTarget("processed_customers");
            log.setDetail("customerId=" + (i + 1));
            log.setCreatedAt(now.minusMinutes(i * 5L));

            samples.add(log);
        }

        auditLogRepository.saveAll(samples);
    }

    /**
     * 開発・動作確認用の初期ユーザーを作成する。同じIDのユーザーが既に存在する場合は何もしない。
     */
    private void initializeLoginUser(
            String id, String name, String email, String role,
            String password, String passwordEnvName) {
        if (loginUserRepository.existsById(id)) {
            return;
        }
        if (password.isBlank()) {
            log.warn("環境変数 {} が未設定のため、初期ユーザー「{}」を作成しませんでした", passwordEnvName, id);
            return;
        }
        // パスワードのハッシュ化は LoginUserService.create で行われる
        loginUserService.create(new LoginUser(id, name, password, email, role));
        log.info("初期ユーザー「{}」を作成しました", id);
    }

    private static ProcessedCustomer customer(
            String name, String email, String phone,
            String statusCode, String statusName) {
        ProcessedCustomer c = new ProcessedCustomer();
        c.setName(name);
        c.setEmail(email);
        c.setPhone(phone);
        c.setStatusCode(statusCode);
        c.setStatusName(statusName);
        return c;
    }
}