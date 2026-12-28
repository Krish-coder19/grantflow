/*
 * ======================================================================
 * FILE: SecurityConfig.java
 * Spring Security setup (NFR-004 authentication, NFR-005 authorisation).
 * - Stateless: no HTTP session; every request must carry "Authorization: Bearer <JWT>".
 * - Public endpoints: /api/auth/login, /api/auth/register and Swagger. Everything else
 *   needs a valid token. Fine-grained role checks are @PreAuthorize on service methods
 *   (enabled by @EnableMethodSecurity).
 * - JwtAuthFilter runs before Spring's login filter and sets the logged-in user.
 * - CSRF is disabled because we use tokens in headers, not cookies.
 * - CORS allows the React dev server (http://localhost:5173) to call the API.
 * To make another endpoint public, add it to the permitAll() list in filterChain().
 * ======================================================================
 */
package in.lnmiit.grantflow.config;

import in.lnmiit.grantflow.auth.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/** NFR-004/005: every endpoint except login/register needs a valid token; role checks use @PreAuthorize. */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Value("${grantflow.cors.allowed-origins}")
    private List<String> allowedOrigins;

    /**
     * Defines which URLs are public, makes the API stateless, registers JwtAuthFilter and
     * returns JSON for 401 (not logged in) and 403 (wrong role).
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(c -> c.configurationSource(corsConfigurationSource()))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/api/auth/login", "/api/auth/register", "/api/auth/reset-password").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> writeError(res, 401, "Please log in to continue."))
                        .accessDeniedHandler((req, res, ex) -> writeError(res, 403, "You do not have permission to perform this action.")))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Writes a small JSON error body for 401/403 raised by the security filter itself. */
    private static void writeError(jakarta.servlet.http.HttpServletResponse res, int status, String message) throws java.io.IOException {
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.getWriter().write("{\"status\":" + status + ",\"message\":\"" + message + "\",\"details\":[]}");
    }

    /** BCrypt password hashing: used at registration/user creation (encode) and login (matches). */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Allows the frontend origins from grantflow.cors.allowed-origins to call the API.
     * Content-Disposition is exposed so the browser can read downloaded file names.
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("Content-Disposition"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
