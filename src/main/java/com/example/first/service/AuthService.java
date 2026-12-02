package com.example.first.service;

import com.example.first.config.AppProperties;
import com.example.first.config.JwtConfig;
import com.example.first.dto.LoginRequest;
import com.example.first.dto.TokenResponse;
import com.example.first.entity.AppUser;
import com.example.first.repository.AppUserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
  private final AppUserRepository users;
  private final PasswordEncoder passwordEncoder;
  private final JwtEncoder jwtEncoder;
  private final LoginAttemptService attempts;
  private final AppProperties props;
  // Compared against when the email is unknown, so both failure paths cost one BCrypt check.
  private final String dummyHash;

  public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
      LoginAttemptService attempts, AppProperties props) {
    this.users = users;
    this.passwordEncoder = passwordEncoder;
    this.jwtEncoder = jwtEncoder;
    this.attempts = attempts;
    this.props = props;
    this.dummyHash = passwordEncoder.encode("not-a-real-password");
  }

  public TokenResponse login(LoginRequest req) {
    Optional<AppUser> found = users.findByEmail(req.email().strip());
    // The DB matches emails case- and accent-insensitively, so every variant that resolves to an
    // account must share that account's counter; unknown emails fall back to the input.
    String lockKey = found.map(AppUser::getEmail).orElse(req.email());
    attempts.check(lockKey);
    Optional<AppUser> user = found.filter(AppUser::isEnabled);
    // BCrypt only reads 72 bytes; longer input is never a valid password here.
    boolean fits = req.password().getBytes(StandardCharsets.UTF_8).length <= 72;
    boolean ok = passwordEncoder.matches(fits ? req.password() : "", user.map(AppUser::getPasswordHash).orElse(dummyHash));
    if (user.isEmpty() || !fits || !ok) {
      attempts.failed(lockKey);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email hoặc mật khẩu không đúng");
    }
    attempts.succeeded(lockKey);

    AppUser u = user.get();
    Instant now = Instant.now();
    Instant expiresAt = now.plus(props.jwt().ttl());
    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(JwtConfig.ISSUER)
        .subject(u.getEmail())
        .issuedAt(now)
        .expiresAt(expiresAt)
        .claim("roles", List.of(u.getRole().name()))
        .build();
    String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();
    return new TokenResponse(token, expiresAt);
  }
}
