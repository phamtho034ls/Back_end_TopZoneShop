package com.example.first.config;

import com.example.first.entity.AppUser;
import com.example.first.entity.Role;
import com.example.first.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first ADMIN from app.admin.* when that email has no account yet. */
@Component
public class AdminBootstrap implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

  private final AppProperties props;
  private final AppUserRepository users;
  private final PasswordEncoder passwordEncoder;

  public AdminBootstrap(AppProperties props, AppUserRepository users, PasswordEncoder passwordEncoder) {
    this.props = props;
    this.users = users;
    this.passwordEncoder = passwordEncoder;
  }

  @Override
  public void run(ApplicationArguments args) {
    String email = props.admin() == null ? null : props.admin().email();
    if (email == null || email.isBlank()) return;
    String password = props.admin().password();
    if (password == null || password.length() < 10) {
      throw new IllegalStateException("ADMIN_PASSWORD must be at least 10 characters");
    }
    if (users.findByEmail(email.strip()).isPresent()) return;
    AppUser admin = new AppUser();
    admin.setEmail(email.strip());
    admin.setFullName("Administrator");
    admin.setRole(Role.ADMIN);
    admin.setPasswordHash(passwordEncoder.encode(password));
    users.save(admin);
    log.info("Created bootstrap admin account");
  }
}
