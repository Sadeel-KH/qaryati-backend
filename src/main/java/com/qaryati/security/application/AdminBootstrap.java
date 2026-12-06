/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.qaryati.config.SecurityProperties;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.RoleRepository;
import com.qaryati.security.infra.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/** Creates the first ADMIN from environment variables, so no credentials live in the repository. */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties props;

    public AdminBootstrap(UserRepository users, RoleRepository roles,
                          PasswordEncoder passwordEncoder, SecurityProperties props) {
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = AppUser.normalizeEmail(props.bootstrapAdmin().email());
        String password = props.bootstrapAdmin().password();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (users.existsByEmail(email)) {
            return;
        }
        Role admin = roles.findByName(Role.ADMIN).orElse(null);
        if (admin == null) {
            log.warn("ADMIN role not found (is Flyway V22 applied?). Bootstrap admin was not created.");
            return;
        }
        users.save(new AppUser(email, passwordEncoder.encode(password), Set.of(admin)));
        log.info("Bootstrap admin account created");
    }
}