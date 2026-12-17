package com.timcritt.tfg.infrastructure.security;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                // Stateless bearer-token authentication; no authentication cookies.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/info", "/actuator/prometheus", "/error").permitAll()
                        .requestMatchers("/api/classrooms").authenticated()
                        .requestMatchers("/api/classrooms/*").authenticated()
                        .requestMatchers("/api/classrooms/*/members/teachers").authenticated()
                        .requestMatchers("/api/classrooms/*/members/students").authenticated()
                        .requestMatchers("/api/classrooms/*/members/*/role").authenticated()
                        .requestMatchers("/api/classrooms/*/members/*").authenticated()
                        .requestMatchers("/api/classrooms/*/materials").authenticated()
                        .requestMatchers("/api/classrooms/*/materials/role/*").authenticated()
                        .requestMatchers("/api/classrooms/*/assign-teacher").authenticated()
                        .requestMatchers("/api/classrooms/*/teachers").authenticated()
                        .requestMatchers("/api/classrooms/*/join-code").authenticated()
                        .requestMatchers("/api/classrooms/batch").authenticated()
                        .requestMatchers("/api/classrooms/member/*").authenticated()
                        .requestMatchers("/api/classrooms/summary/member/*").authenticated()
                        .requestMatchers("/api/classrooms/join").authenticated()
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/webjars/**"
                        ).permitAll()
                        .anyRequest().denyAll()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();
        authenticationConverter.setJwtGrantedAuthoritiesConverter(authoritiesConverter);
        return authenticationConverter;
    }


    @Bean
    JwtDecoder jwtDecoder(
            @Value("${security.jwt.hs256.secret:change-me-change-me-change-me-change-me}") String secret,
            @Value("${security.jwt.hs256.algorithm:HS256}") String algorithm
    ) {
        String jcaAlgorithm = switch (algorithm) {
            case "HS256" -> "HmacSHA256";
            case "HS384" -> "HmacSHA384";
            case "HS512" -> "HmacSHA512";
            default -> throw new IllegalArgumentException("Unsupported JWT algorithm: " + algorithm);
        };

        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), jcaAlgorithm);

        return NimbusJwtDecoder
                .withSecretKey(key)
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.from(algorithm))
                .build();
    }
}