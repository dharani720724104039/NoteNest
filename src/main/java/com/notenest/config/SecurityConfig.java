package com.notenest.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.notenest.exception.ApiError;
import com.notenest.security.CsrfCookieFilter;
import com.notenest.security.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.io.IOException;

/**
 * Central Spring Security configuration for NoteNest.
 *
 * - Uses BCrypt for password hashing.
 * - Uses secure server-side HTTP sessions (with HttpOnly + SameSite cookies).
 * - Enables CSRF protection using the XSRF-TOKEN cookie + X-XSRF-TOKEN header pattern.
 * - Protects /api/admin/** for ADMIN role only.
 * - Returns clean JSON errors (401/403) instead of HTML redirects for API calls.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    public SecurityConfig(CustomUserDetailsService userDetailsService, ObjectMapper objectMapper) {
        this.userDetailsService = userDetailsService;
        this.objectMapper = objectMapper;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   DaoAuthenticationProvider authenticationProvider,
                                                   SecurityContextRepository securityContextRepository) throws Exception {
        // Plain request attribute handler so JS can echo the XSRF-TOKEN cookie in X-XSRF-TOKEN header
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
                .authenticationProvider(authenticationProvider)
                .securityContext(ctx -> ctx.securityContextRepository(securityContextRepository))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler)
                )
                .addFilterAfter(new CsrfCookieFilter(), BasicAuthenticationFilter.class)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fixation -> fixation.changeSessionId())
                )
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin()) // Allows in-app PDF preview iframe
                        .contentTypeOptions(opt -> {})
                )
                .authorizeHttpRequests(auth -> auth
                        // Static frontend pages & assets
                        .requestMatchers(
                                "/", "/*.html", "/css/**", "/js/**", "/images/**", "/favicon.ico", "/error"
                        ).permitAll()

                        // Public authentication & subject browsing endpoints
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/subjects/**").permitAll()

                        // Admin-only APIs
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // Every other API endpoint (notes, files, requests, users, /api/auth/me) requires login
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable()) // Handled explicitly via POST /api/auth/logout with clean JSON
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) ->
                                writeJsonError(res, HttpStatus.UNAUTHORIZED, "Unauthorized",
                                        "Please sign in to access this resource.", req.getRequestURI()))
                        .accessDeniedHandler((req, res, deniedEx) ->
                                writeJsonError(res, HttpStatus.FORBIDDEN, "Forbidden",
                                        "Access denied. Check your permissions or CSRF token and try again.",
                                        req.getRequestURI()))
                );

        return http.build();
    }

    private void writeJsonError(HttpServletResponse response, HttpStatus status,
                                String error, String message, String path) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiError apiError = new ApiError(status.value(), error, message, path);
        objectMapper.writeValue(response.getOutputStream(), apiError);
    }
}
