package com.vietcar.rental.service;

import com.vietcar.rental.dto.ChangePasswordRequest;
import com.vietcar.rental.dto.ProfileUpdateRequest;
import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.User;
import com.vietcar.rental.repository.AuditLogRepository;
import com.vietcar.rental.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public User getCurrentUser(Long userId) {
        return userRepository.findById(userId)
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()) && u.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin tài khoản."));
    }

    public ProfileUpdateRequest buildProfileForm(User user) {
        ProfileUpdateRequest dto = new ProfileUpdateRequest();
        dto.setFullName(user.getFullName());
        dto.setPhone(user.getPhone());
        dto.setDriverLicense(user.getDriverLicense());
        return dto;
    }

    @Transactional
    public void updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = getCurrentUser(userId);

        String normalizedLicense = (req.getDriverLicense() != null && !req.getDriverLicense().isBlank())
                ? req.getDriverLicense().trim()
                : null;

        if (normalizedLicense != null && userRepository.existsByDriverLicenseAndIdNot(normalizedLicense, userId)) {
            throw new IllegalArgumentException("Số GPLX '" + normalizedLicense + "' đã được đăng ký cho tài khoản khác.");
        }

        String oldSummary = "fullName=" + user.getFullName() + ", phone=" + user.getPhone();

        user.setFullName(req.getFullName().trim());
        user.setPhone(req.getPhone().trim());
        user.setDriverLicense(normalizedLicense);
        userRepository.save(user);

        String newSummary = "fullName=" + user.getFullName() + ", phone=" + user.getPhone();
        log.info("User [{}] updated personal profile", user.getUsername());

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(user.getId())
                .action("UPDATE_PROFILE")
                .oldValue(oldSummary)
                .newValue(newSummary)
                .performedBy(user.getUsername())
                .build());
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = getCurrentUser(userId);

        if (!passwordEncoder.matches(req.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác.");
        }
        if (!req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("Xác nhận mật khẩu mới không trùng khớp.");
        }
        if (passwordEncoder.matches(req.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu mới không được trùng với mật khẩu hiện tại.");
        }

        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        log.info("User [{}] changed password successfully", user.getUsername());

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(user.getId())
                .action("CHANGE_PASSWORD")
                .newValue("Password updated via self-service profile")
                .performedBy(user.getUsername())
                .build());
    }
}