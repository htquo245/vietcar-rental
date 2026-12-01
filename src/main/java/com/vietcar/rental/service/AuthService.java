package com.vietcar.rental.service;

import com.vietcar.rental.dto.RegisterRequest;
import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.Role;
import com.vietcar.rental.entity.User;
import com.vietcar.rental.repository.AuditLogRepository;
import com.vietcar.rental.repository.RoleRepository;
import com.vietcar.rental.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void registerCustomer(RegisterRequest req) {
        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }
        if (userRepository.existsByUsername(req.getUsername().trim())) {
            throw new IllegalArgumentException("Tên đăng nhập đã tồn tại.");
        }
        if (userRepository.existsByEmail(req.getEmail().trim())) {
            throw new IllegalArgumentException("Email đã được sử dụng.");
        }
        if (userRepository.existsByDriverLicense(req.getDriverLicense().trim())) {
            throw new IllegalArgumentException("Số GPLX này đã đăng ký trên hệ thống.");
        }

        Role customerRole = roleRepository.findByName("ROLE_CUSTOMER")
                .orElseThrow(() -> new IllegalStateException("Chưa khởi tạo ROLE_CUSTOMER trong database."));

        User user = User.builder()
                .username(req.getUsername().trim())
                .fullName(req.getFullName().trim())
                .email(req.getEmail().trim())
                .phone(req.getPhone().trim())
                .driverLicense(req.getDriverLicense().trim())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .isActive(true)
                .roles(Set.of(customerRole))
                .build();

        User saved = userRepository.save(user);

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(saved.getId())
                .action("REGISTER")
                .newValue("username=" + saved.getUsername() + ", role=ROLE_CUSTOMER")
                .performedBy(saved.getUsername())
                .build());
    }
}