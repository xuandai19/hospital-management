package vn.hospital.gateway;

import static org.springframework.http.HttpMethod.GET;

import jakarta.servlet.DispatcherType;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * RBAC demo bằng JWT HS256. Vai trò: ADMIN, RECEPTIONIST, DOCTOR, PATIENT.
 * Quyền theo dữ liệu của PATIENT (chỉ hồ sơ của mình) được service kiểm tra thêm.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {
    private static final String ADMIN = "ADMIN";
    private static final String RECEPTIONIST = "RECEPTIONIST";
    private static final String DOCTOR = "DOCTOR";
    private static final String PATIENT = "PATIENT";

    @Bean
    JwtDecoder jwtDecoder(@Value("${hospital.security.jwt-secret}") String secret) {
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalStateException("JWT_SECRET phải dài tối thiểu 32 byte");
        }
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(key, "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer("hospital-demo"),
                new JwtClaimValidator<Object>("exp", exp -> exp != null)));
        return decoder;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        Converter<Jwt, Collection<GrantedAuthority>> roles = jwt -> {
            String role = jwt.getClaimAsString("role");
            return role == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + role));
        };
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);

        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        .requestMatchers(GET, "/api/doctors/**").hasAnyRole(ADMIN, RECEPTIONIST, DOCTOR, PATIENT)
                        .requestMatchers("/api/doctors/**").hasRole(ADMIN)
                        .requestMatchers(GET, "/api/patients").hasAnyRole(ADMIN, RECEPTIONIST, DOCTOR)
                        .requestMatchers(GET, "/api/patients/*").hasAnyRole(ADMIN, RECEPTIONIST, DOCTOR, PATIENT)
                        .requestMatchers("/api/patients/**").hasAnyRole(ADMIN, RECEPTIONIST)
                        .requestMatchers("/api/appointments/*/confirm").hasAnyRole(ADMIN, RECEPTIONIST)
                        .requestMatchers(GET, "/api/appointments/**").hasAnyRole(ADMIN, RECEPTIONIST, DOCTOR, PATIENT)
                        .requestMatchers("/api/appointments/**").hasAnyRole(ADMIN, RECEPTIONIST, PATIENT)
                        .requestMatchers(GET, "/api/examinations/**").hasAnyRole(ADMIN, DOCTOR, PATIENT)
                        .requestMatchers("/api/examinations/**").hasAnyRole(ADMIN, DOCTOR)
                        .requestMatchers("/api/billings/**").hasAnyRole(ADMIN, RECEPTIONIST, PATIENT)
                        .requestMatchers("/api/notifications/**").hasAnyRole(ADMIN, RECEPTIONIST)
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)))
                .addFilterAfter(new IdentityHeaderFilter(), AuthorizationFilter.class);
        return http.build();
    }
}
