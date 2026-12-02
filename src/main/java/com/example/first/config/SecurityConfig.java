package com.example.first.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
		// 401/403 raised in the filter chain go through ApiExceptionHandler, so they are ProblemDetail too.
		AuthenticationEntryPoint unauthorized = (req, res, ex) -> resolver.resolveException(req, res, null, ex);
		AccessDeniedHandler forbidden = (req, res, ex) -> resolver.resolveException(req, res, null, ex);
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(c -> {})
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(a -> a
						.requestMatchers(HttpMethod.GET, "/api/v1/categories/**", "/api/v1/products/**",
								"/api/v1/orders/**", "/actuator/health")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/orders", "/api/v1/auth/login").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll() // api-docs is disabled outside dev
						.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
						.anyRequest().denyAll())
				.oauth2ResourceServer(o -> o
						.bearerTokenResolver(adminOnlyBearerTokenResolver())
						.jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter))
						.authenticationEntryPoint(unauthorized)
						.accessDeniedHandler(forbidden))
				.exceptionHandling(e -> e.authenticationEntryPoint(unauthorized).accessDeniedHandler(forbidden))
				.build();
	}

	// Public endpoints (incl. /auth/login) ignore the header, so a stale token left in the client never 401s them.
	private static BearerTokenResolver adminOnlyBearerTokenResolver() {
		RequestMatcher admin = PathPatternRequestMatcher.withDefaults().matcher("/api/v1/admin/**");
		DefaultBearerTokenResolver delegate = new DefaultBearerTokenResolver();
		return req -> admin.matches(req) ? delegate.resolve(req) : null;
	}

	@Bean
	CorsConfigurationSource corsConfigurationSource(AppProperties props) {
		CorsConfiguration cors = new CorsConfiguration();
		cors.setAllowedOrigins(props.cors().allowedOrigins());
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", cors);
		return source;
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}
}
