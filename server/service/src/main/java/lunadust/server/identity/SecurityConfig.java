package lunadust.server.identity;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import lunadust.server.web.Problems;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

/** ADR-11: every request is authenticated by default; JWT access tokens are validated by the resource server. */
@Configuration
public class SecurityConfig {

    @Bean
    @ConditionalOnWebApplication  // absent for one-shot CLI commands (AdminGrant)
    SecurityFilterChain api(HttpSecurity http) throws Exception {
        return http
                .csrf(c -> c.disable())  // stateless bearer-token API, no cookies
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/auth/register", "/auth/login", "/auth/refresh", "/actuator/health/**",
                                "/actuator/health", "/actuator/prometheus", "/error").permitAll()
                        // Wallet link page and its calls: authorized by the single-use challenge, not a token (#139).
                        .requestMatchers("/wallet/link.html", "/wallet/challenges/*", "/wallet/link").permitAll()
                        .requestMatchers("/wallet/market.html", "/wallet/market.js").permitAll()
                        .requestMatchers("/custody/v1/items.html", "/custody/v1/items.js", "/custody/v1/custody-core.mjs").permitAll()
                        // Integrations (P13 #423): anonymous reads, and writes authorized by an X-Integration-Key in the controller.
                        .requestMatchers("/integrations/v1/public/**", "/integrations/v1/orders", "/integrations/v1/orders/*/cancel").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(rolesConverter()))
                        .authenticationEntryPoint((req, res, e) ->
                                Problems.write(res, HttpStatus.UNAUTHORIZED, "unauthenticated", "A valid access token is required."))
                        .accessDeniedHandler((req, res, e) ->
                                Problems.write(res, HttpStatus.FORBIDDEN, "forbidden", "This action is not allowed for this account.")))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) ->
                                Problems.write(res, HttpStatus.UNAUTHORIZED, "unauthenticated", "A valid access token is required."))
                        .accessDeniedHandler((req, res, ex) ->
                                Problems.write(res, HttpStatus.FORBIDDEN, "forbidden", "This action is not allowed for this account.")))
                .build();
    }

    @Bean
    SecretKey jwtKey(@Value("${luna.identity.jwt-secret}") String secret) {
        byte[] bytes = secret.isBlank() ? new byte[0] : Base64.getDecoder().decode(secret);
        if (bytes.length < 32) {
            throw new IllegalStateException("LUNA_JWT_SECRET must be set to a base64 value of at least 32 bytes.");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtKey, @Value("${luna.identity.jwt-key-id}") String keyId) {
        // The key ID lets a later key rotation accept old and new tokens side by side (ADR-11).
        OctetSequenceKey jwk = new OctetSequenceKey.Builder(jwtKey).keyID(keyId).algorithm(JWSAlgorithm.HS256).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtKey, @Value("${luna.identity.issuer}") String issuer) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(new JwtTimestampValidator(), new JwtIssuerValidator(issuer)));
        return decoder;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
    }

    private static JwtAuthenticationConverter rolesConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}
