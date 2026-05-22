package com.helpdesk.config;

import com.helpdesk.domain.entity.AppUser;
import com.helpdesk.domain.repository.AppUserRepository;
import com.helpdesk.security.Role;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements ApplicationRunner {

    private static final String ADMIN_EMAIL = "admin@gmail.com";
    private static final String ADMIN_PASSWORD = "Password";

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AppUserRepository appUserRepository, PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppUser admin = appUserRepository.findByEmail(ADMIN_EMAIL).orElseGet(() -> new AppUser(ADMIN_EMAIL, Role.ADMIN));
        admin.setRole(Role.ADMIN);
        admin.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
        appUserRepository.save(admin);
    }
}
