package com.cartati.acquereur.security;

import com.cartati.acquereur.exception.Errors;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    JwtDecoder decoder(@Value("${JWT_PUBLIC_KEY}") String key) throws Exception {
        var spec = new X509EncodedKeySpec(Base64.getDecoder().decode(key));
        var rsa = (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(spec);
        var decoder = NimbusJwtDecoder.withPublicKey(rsa).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer("cartati-user-service"), SecurityConfig::validate));
        return decoder;
    }

    static OAuth2TokenValidatorResult validate(Jwt token) {
        if (token.getSubject() != null && token.getSubject().matches("(?i)[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}")
                && token.getExpiresAt() != null && token.getExpiresAt().isAfter(Instant.now())
                && token.getAudience() != null && token.getAudience().contains("cartati")
                && Boolean.FALSE.equals(token.getClaim("passwordChangeRequired"))
                && List.of("CLIENT", "AGENT", "ADMIN").contains(String.valueOf((Object) token.getClaim("role")))) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, ObjectMapper mapper) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers("/actuator/health", "/actuator/info",
                        "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/acquereur/v1/**").authenticated().anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> {}).authenticationEntryPoint((request, response, exception) -> {
                    response.setStatus(401);
                    response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                    mapper.writeValue(response.getOutputStream(), Errors.problem(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED"));
                })).build();
    }
}
