package DiplomIot.config;

import DiplomIot.security.JWTService;
import DiplomIot.security.JwtAuthFilter;
import DiplomIot.security.RateLimitFilter;
import DiplomIot.security.RateLimitService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter(JWTService jwtService, UserDetailsService userDetailsService) {
        JwtAuthFilter filter = new JwtAuthFilter(jwtService);
        filter.setUserDetailsService(userDetailsService);
        return filter;
    }


    // Создаем RateLimitFilter как бин
    @Bean
    public RateLimitFilter rateLimitFilter(RateLimitService rateLimitService) {
        return new RateLimitFilter(rateLimitService);
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtAuthFilter jwtAuthFilter,
            RateLimitFilter rateLimitFilter
    ) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/admin-panel.html", "/templates/**").permitAll()

                        // Публичные эндпоинты
                        .requestMatchers("/auth/**", "/test/**").permitAll()

                        .requestMatchers("/admin-panel.html", "/login.html").permitAll()
                        .requestMatchers("/admin-panel.html", "/*.html", "/public/**").permitAll()

                        // Device endpoints - проверяем в контроллерах через @PreAuthorize
                        .requestMatchers("/devices/**").authenticated()

                        // Security & Audit - только ADMIN
                        .requestMatchers("/security/**", "/audit/**").hasRole("ADMIN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}