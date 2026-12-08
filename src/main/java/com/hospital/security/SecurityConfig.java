package com.hospital.security;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final JwtAuthenticationEntryPoint authenticationEntryPoint;

    @Value("${app.cors.allowed-origins:http://localhost:5173,https://hospital-managment-system-frontend-phi.vercel.app}")
    private String allowedOrigins;

    public SecurityConfig(
            JwtFilter jwtFilter,
            JwtAuthenticationEntryPoint authenticationEntryPoint) {
        this.jwtFilter = jwtFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .exceptionHandling(ex ->
                ex.authenticationEntryPoint(authenticationEntryPoint)
            )
            .authorizeHttpRequests(auth -> auth
                // PUBLIC AUTH & SWAGGER
                .requestMatchers(
                    "/auth/login",
                    "/auth/register",
                    "/auth/forgot-password",
                    "/auth/verify-otp",
                    "/auth/reset-password",
                    "/patient/register"
                ).permitAll()
                .requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**",
                    "/error"
                ).permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                // PROFILE UPDATES (authenticated)
                .requestMatchers("/auth/patient/profile").hasRole("PATIENT")
                .requestMatchers("/auth/profile", "/auth/staff/profile").authenticated()

                // DEPARTMENTS (public/authenticated read, admin write)
                .requestMatchers(HttpMethod.GET, "/departments/**").authenticated()
                .requestMatchers("/admin/**").hasRole("ADMIN")

                // SHARED DOCTOR LOOKUPS (booking / walk-in / admin)
                .requestMatchers(
                    HttpMethod.GET,
                    "/doctor/specializations",
                    "/doctor/specialization/**",
                    "/doctor/*/availability",
                    "/doctor/*/available-slots"
                ).hasAnyRole("PATIENT", "DOCTOR", "ADMIN", "RECEPTIONIST")

                // DOCTOR
                .requestMatchers("/doctor/**").hasRole("DOCTOR")

                // NURSE
                .requestMatchers("/nurse/**").hasRole("NURSE")

                // PATIENT
                .requestMatchers("/patient/**").hasRole("PATIENT")

                // RECEPTIONIST
                .requestMatchers("/receptionist/**").hasRole("RECEPTIONIST")

                // PHARMACIST (unchanged)
                .requestMatchers("/pharmacist/**").hasRole("PHARMACIST")

                // LAB IN-CHARGE + shared read endpoints for reports/tests
                .requestMatchers(HttpMethod.GET, "/lab/test/*/report")
                    .hasAnyRole("LAB_INCHARGE", "DOCTOR", "PATIENT")
                .requestMatchers(HttpMethod.GET, "/lab/patient/*/tests")
                    .hasAnyRole("LAB_INCHARGE", "DOCTOR", "RECEPTIONIST")
                .requestMatchers("/lab/**").hasRole("LAB_INCHARGE")

                // BED IN-CHARGE + shared read summaries for Admin
                .requestMatchers(
                    HttpMethod.GET,
                    "/bed/beds/summary",
                    "/bed/beds/ward-summary",
                    "/bed/wards"
                ).hasAnyRole("BED_INCHARGE", "ADMIN")
                .requestMatchers("/bed/**").hasRole("BED_INCHARGE")

                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        configuration.setAllowedOrigins(origins);
        configuration.setAllowedMethods(
            List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS")
        );
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
