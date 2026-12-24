package com.caceres.embutidos.config;

import com.caceres.embutidos.entity.Role;
import com.caceres.embutidos.entity.User;
import com.caceres.embutidos.repository.RoleRepository;
import com.caceres.embutidos.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Map;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final ConfigurableEnvironment environment;

    public AdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            ConfigurableEnvironment environment
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, Object> variables = environment.getSystemEnvironment();
        String email = (String) variables.get("ADMIN_EMAIL");
        String password = (String) variables.get("ADMIN_PASSWORD");
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            return;
        }

        email = email.trim().toLowerCase(Locale.ROOT);
        String currentPassword = (String) variables.get("ADMIN_CURRENT_PASSWORD");
        if (StringUtils.hasText(currentPassword)) {
            userRepository.findForUpdateByEmailIgnoreCase(email)
                    .ifPresent(user -> rotatePassword(user, currentPassword, password));
            return;
        }

        String name = (String) variables.get("ADMIN_NAME");
        if (StringUtils.hasText(name) && userRepository.findByEmailIgnoreCase(email).isEmpty()) {
            createAdmin(name.trim(), email, password);
        }
    }

    private void createAdmin(String name, String email, String password) {
        Role adminRole = roleRepository.findByName(Role.ADMIN)
                .orElseThrow(() -> new IllegalStateException("ADMIN role is not configured"));

        User admin = new User();
        admin.setName(name);
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(adminRole);
        admin.setActive(true);
        userRepository.save(admin);
    }

    private void rotatePassword(User user, String currentPassword, String password) {
        if (!Role.ADMIN.equals(user.getRole().getName())) {
            return;
        }

        String hash = user.getPassword();
        if (passwordEncoder.matches(currentPassword, hash) && !passwordEncoder.matches(password, hash)) {
            user.setPassword(passwordEncoder.encode(password));
            userRepository.save(user);
        }
    }
}
