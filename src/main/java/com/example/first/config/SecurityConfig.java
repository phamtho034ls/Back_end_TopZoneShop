package com.example.first.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(a -> a
						.requestMatchers(HttpMethod.GET, "/api/v1/categories/**", "/api/v1/products/**",
								"/api/v1/orders/**", "/actuator/health")
						.permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/orders", "/api/v1/auth/login").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll() // api-docs is disabled outside dev
						.anyRequest().denyAll())
				.build();
	}
}
