package com.jobinsight.module.auth;

import com.jobinsight.module.auth.entity.UserEntity;
import com.jobinsight.module.auth.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次启动创建默认账号，避免把 BCrypt 哈希硬编码进 SQL 脚本。
 * 密码来自 ADMIN_INIT_PASSWORD / DEMO_INIT_PASSWORD，未配置时使用演示默认值。
 */
@Component
public class AccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AccountInitializer.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String demoPassword;

    public AccountInitializer(UserMapper userMapper,
                              PasswordEncoder passwordEncoder,
                              @Value("${jobinsight.init.admin-password:Abc12345}") String adminPassword,
                              @Value("${jobinsight.init.demo-password:Abc12345}") String demoPassword) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfAbsent("admin", adminPassword, "系统管理员", "ADMIN");
        createIfAbsent("demo", demoPassword, "演示用户", "USER");
    }

    private void createIfAbsent(String username, String rawPassword, String nickname, String role) {
        try {
            if (userMapper.findByUsername(username) != null) {
                return;
            }
            UserEntity user = new UserEntity();
            user.setUsername(username);
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setNickname(nickname);
            user.setRoleCode(role);
            userMapper.insert(user);
            log.info("初始化账号 {} 完成，请首次登录后修改密码", username);
        } catch (Exception ex) {
            log.warn("初始化账号 {} 失败: {}", username, ex.getMessage());
        }
    }
}
