package com.vietcar.rental;

import com.vietcar.rental.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private final SecurityConfig securityConfig = new SecurityConfig();
    private final PasswordEncoder passwordEncoder = securityConfig.passwordEncoder();

    @Test
    @DisplayName("BCrypt mã hóa mật khẩu khác plaintext và xác thực đúng")
    void passwordEncoder_ShouldHashAndMatchPassword() {
        String rawPassword = "password";
        String encoded = passwordEncoder.encode(rawPassword);

        assertNotNull(encoded);
        assertNotEquals(rawPassword, encoded);
        assertTrue(passwordEncoder.matches(rawPassword, encoded));
        assertFalse(passwordEncoder.matches("wrong_password", encoded));
    }

    @Test
    @DisplayName("Cùng một mật khẩu nhưng mỗi lần hash tạo ra salt khác nhau")
    void passwordEncoder_ShouldGenerateDifferentHashesForSameInput() {
        String rawPassword = "password";
        String hash1 = passwordEncoder.encode(rawPassword);
        String hash2 = passwordEncoder.encode(rawPassword);

        assertNotEquals(hash1, hash2);
        assertTrue(passwordEncoder.matches(rawPassword, hash1));
        assertTrue(passwordEncoder.matches(rawPassword, hash2));
    }
}
