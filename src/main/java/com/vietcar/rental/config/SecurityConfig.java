package com.vietcar.rental.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Kích hoạt @PreAuthorize trên Controller/Service
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                // Tài nguyên tĩnh & trang công khai
                .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**","/error").permitAll()
                .requestMatchers("/", "/cars", "/cars/{id}", "/login", "/register", "/api/public/**").permitAll()

                // Phân quyền theo 4 roles
                .requestMatchers("/my-rentals/**", "/rentals/book/**").hasRole("CUSTOMER")
                .requestMatchers("/manage/**").hasAnyRole("STAFF", "ADMIN")
                .requestMatchers("/tech/**").hasAnyRole("TECHNICIAN", "ADMIN")
                .requestMatchers("/admin/**","/api/admin/**").hasRole("ADMIN")

                // Các trang còn lại yêu cầu đăng nhập
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/cars", true)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );

        return http.build();
    }
}