
package com.example.demo.config;

import java.util.Arrays;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.example.demo.security.JwtAuthenticationFilter;
import com.fasterxml.jackson.databind.ObjectMapper;

@Configuration
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    // CORS Configuration
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:4200",
                "https://crm.hexafin.com"
        ));

        configuration.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "PATCH",
                "DELETE", "OPTIONS"
        ));

        configuration.setAllowedHeaders(Arrays.asList("*"));

        configuration.setExposedHeaders(Arrays.asList(
                "Authorization", "Content-Disposition"
        ));

        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http.cors(cors -> cors.configurationSource(corsConfigurationSource()))

                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .formLogin(form -> form.disable())

                .httpBasic(basic -> basic.disable())

                .authorizeHttpRequests(auth -> auth

                        // CORS Preflight
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Login / Signup
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/auth/login",
                                "/api/auth/signup"
                        ).permitAll()

                        // Leads GET
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/leads",
                                "/api/leads/**"
                        ).permitAll()

                        // Lead Creation
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/leads"
                        ).permitAll()

                        // Bulk Lead Import
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/leads/import",
                                "/api/leads/import/**"
                        ).permitAll()

                        // Dashboard
                     // Dashboard APIs
                        .requestMatchers(
                            HttpMethod.GET,
                            "/api/dashboard/admin"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                            HttpMethod.GET,
                            "/api/dashboard/manager"
                        ).hasRole("MANAGER")

                        .requestMatchers(
                            HttpMethod.GET,
                            "/api/dashboard/team-lead"
                        ).hasRole("TEAM_LEAD")

                        .requestMatchers(
                            HttpMethod.GET,
                            "/api/dashboard/sales/**"
                        ).hasAnyRole("ADMIN", "MANAGER", "TEAM_LEAD", "SALES")

                        // Own Profile
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users/me"
                        ).authenticated()

                        // Manager Team
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users/team"
                        ).hasRole("MANAGER")

                        // Hierarchy Update
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/users/*/hierarchy"
                        ).hasRole("ADMIN")

                        // Users List
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users",
                                "/api/users/"
                        ).hasAnyRole("ADMIN", "MANAGER", "TEAM_LEAD")

                        // Users By ID
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users/*"
                        ).hasAnyRole("ADMIN", "MANAGER", "TEAM_LEAD")

                        // Sales User Leads
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/leads/sales-user/*"
                        ).hasAnyRole("ADMIN", "MANAGER", "TEAM_LEAD")

                        // Lead Assignment
                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/leads/*/assign/*"
                        ).hasAnyRole("ADMIN", "MANAGER", "TEAM_LEAD")

                        // Remaining APIs
                        .requestMatchers("/api/**").authenticated()

                        .requestMatchers("/api/locations/**").authenticated()

                        .requestMatchers("/api/notifications/**").authenticated()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/users/my-organization"
                        ).hasRole("TEAM_LEAD")
                        .anyRequest().permitAll()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
