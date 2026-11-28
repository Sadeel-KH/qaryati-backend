/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.qaryati.security.application;

import com.qaryati.config.SecurityProperties;
import com.qaryati.security.domain.AppUser;
import com.qaryati.security.domain.Role;
import com.qaryati.security.infra.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties props;

    public AdminBootstrap(UserRepository users, PasswordEncoder passwordEncoder, SecurityProperties props) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.props = props;
    }

    @Override
    public void run(ApplicationArguments args) {
        String username = AppUser.normalizeUsername(props.bootstrapAdmin().username());
        String password = props.bootstrapAdmin().password();
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return; // nothing configured
        }
        if (users.existsByUsername(username)) {
            return;
        }
        users.save(new AppUser(username, passwordEncoder.encode(password), Role.ADMIN));
        log.info("Bootstrap admin account created");
    }
}
