package com.team.pokemontcg.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Spring Security Configuration class.
 * Configures authentication filters, CSRF protection, CORS policies, and HTTP authorization rules.
 * Fully developed and documented in English as per rules.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * Constructs a new SecurityConfig with the required JwtAuthenticationFilter.
     *
     * @param jwtAuthenticationFilter the custom JWT authentication filter
     */
    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    /**
     * Bean providing the BCrypt password encoder for securing user passwords.
     *
     * @return the PasswordEncoder instance
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Bean defining the CORS policy source configuration.
     * Restricts cross-origin requests to local Angular client and server development ports.
     *
     * @return the CorsConfigurationSource instance
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(
            "http://localhost:4200", "http://localhost:8080", "http://localhost:8081",
            "http://127.0.0.1:4200", "http://127.0.0.1:8080", "http://127.0.0.1:8081"
        ));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    /**
     * Defines the Security Filter Chain bean to evaluate incoming HTTP requests.
     * Hardens security by enforcing an authenticated-by-default fallback rule.
     *
     * @param http the HttpSecurity configuration object
     * @return the built SecurityFilterChain
     * @throws Exception if HTTP configuration fails
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/users/login")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/users/register")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/users/ranking")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/cards")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/cards/**")).permitAll() // Explicitly permit public card template searches
                .requestMatchers(AntPathRequestMatcher.antMatcher("/h2-console/**")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/ws/**")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/error")).permitAll()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/users/*/history")).authenticated()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/games/**")).authenticated()
                .requestMatchers(AntPathRequestMatcher.antMatcher("/api/decks/**")).authenticated()
                .anyRequest().authenticated() // Secure-by-default fallback policy
            )
            .addFilterBefore(jwtAuthenticationFilter, org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)
            .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable)); // Enable H2 console frame loading
            
        return http.build();
    }
}
