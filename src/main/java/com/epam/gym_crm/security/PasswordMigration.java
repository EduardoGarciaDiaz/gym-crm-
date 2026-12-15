package com.epam.gym_crm.security;

import com.epam.gym_crm.entities.User;
import com.epam.gym_crm.repositories.IUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.regex.Pattern;

/**
 * Al arrancar, aplica hash BCrypt a las contraseñas que todavía estén en texto plano
 * (usuarios creados antes de añadir Spring Security). Es idempotente: las que ya tienen hash no se tocan.
 */
@Component
public class PasswordMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PasswordMigration.class);
    private static final Pattern BCRYPT = Pattern.compile("^\\$2[aby]\\$\\d{2}\\$.{53}$");

    private final IUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public PasswordMigration(IUserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int migrated = 0;
        for (User user : userRepository.findAll()) {
            if (!BCRYPT.matcher(user.getPassword()).matches()) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
                migrated++;
            }
        }
        if (migrated > 0) {
            log.info("Hashed {} plaintext password(s) with BCrypt", migrated);
        }
    }
}
