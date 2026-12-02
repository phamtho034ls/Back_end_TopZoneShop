package com.example.first.api;

import com.example.first.config.JwtConfig;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Mints tokens directly, bypassing /auth/login. */
final class Tokens {
  private Tokens() {}

  static String mint(JwtEncoder encoder, Instant expiresAt, String... roles) {
    JwtClaimsSet claims = JwtClaimsSet.builder().issuer("topzoneshop").subject("someone@test.local")
        .issuedAt(expiresAt.minusSeconds(3600)).expiresAt(expiresAt).claim("roles", List.of(roles)).build();
    return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
  }

  static String mint(JwtEncoder encoder, String... roles) {
    return mint(encoder, Instant.now().plusSeconds(600), roles);
  }

  static JwtEncoder foreignEncoder() {
    return new NimbusJwtEncoder(new ImmutableSecret<>(JwtConfig.key("another-secret-another-secret-another-secret")));
  }
}
