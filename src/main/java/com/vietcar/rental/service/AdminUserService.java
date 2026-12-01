package com.vietcar.rental.service;

import com.vietcar.rental.dto.AdminUserCreateRequest;
import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.Role;
import com.vietcar.rental.entity.User;
import com.vietcar.rental.repository.AuditLogRepository;
import com.vietcar.rental.repository.RoleRepository;
import com.vietcar.rental.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public Page<User> searchUsers(String keyword, Boolean isActive, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return userRepository.searchUsers(keyword, isActive, pageable);
    }

    public List<Role> getAllRoles() {
        return roleRepository.findAll();
    }

    public Page<AuditLog> getAuditLogs(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional
    public void createUserByAdmin(AdminUserCreateRequest req, String adminUsername) {
        String username = req.getUsername().trim();
        String email = req.getEmail().trim();
        String license = (req.getDriverLicense() != null && !req.getDriverLicense().isBlank())
                ? req.getDriverLicense().trim() : null;

        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("Tên đăng nhập '" + username + "' đã tồn tại.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email '" + email + "' đã được sử dụng.");
        }
        if (license != null && userRepository.existsByDriverLicense(license)) {
            throw new IllegalArgumentException("Số GPLX '" + license + "' đã tồn tại trên hệ thống.");
        }

        Role role = roleRepository.findByName(req.getRoleName())
                .orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ: " + req.getRoleName()));

        User user = User.builder()
                .username(username)
                .fullName(req.getFullName().trim())
                .email(email)
                .phone(req.getPhone().trim())
                .driverLicense(license)
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .isActive(true)
                .roles(new HashSet<>(Set.of(role)))
                .build();

        User saved = userRepository.save(user);

        log.info("Admin [{}] created new user [{}] with role [{}]", adminUsername, saved.getUsername(), role.getName());

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(saved.getId())
                .action("ADMIN_CREATE_USER")
                .newValue("username=" + saved.getUsername() + ", role=" + role.getName())
                .performedBy(adminUsername)
                .build());
    }

    @Transactional
    public void toggleUserActiveStatus(Long targetUserId, Long currentAdminId, String adminUsername) {
        if (targetUserId.equals(currentAdminId)) {
            throw new IllegalArgumentException("Bạn không thể tự khóa tài khoản của chính mình.");
        }

        User target = userRepository.findById(targetUserId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản người dùng."));

        boolean oldState = Boolean.TRUE.equals(target.getIsActive());
        boolean newState = !oldState;
        target.setIsActive(newState);
        userRepository.save(target);

        log.info("Admin [{}] changed active status of user [{}] from [{}] to [{}]",
                adminUsername, target.getUsername(), oldState, newState);

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(target.getId())
                .action("TOGGLE_ACTIVE")
                .oldValue("isActive=" + oldState)
                .newValue("isActive=" + newState)
                .performedBy(adminUsername)
                .build());
    }

    @Transactional
    public void changeUserRole(Long targetUserId, String newRoleName, Long currentAdminId, String adminUsername) {
        if (targetUserId.equals(currentAdminId)) {
            throw new IllegalArgumentException("Bạn không thể tự thay đổi vai trò của chính mình.");
        }

        User target = userRepository.findById(targetUserId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản người dùng."));

        Role newRole = roleRepository.findByName(newRoleName)
                .orElseThrow(() -> new IllegalArgumentException("Vai trò không hợp lệ: " + newRoleName));

        String oldRoles = target.getRoles().stream()
                .map(role -> role == null ? "" : role.getName())
                .toList()
                .toString();
        target.setRoles(new HashSet<>(Set.of(newRole)));
        userRepository.save(target);

        log.info("Admin [{}] updated role of user [{}] from {} to [{}]",
                adminUsername, target.getUsername(), oldRoles, newRole.getName());

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(target.getId())
                .action("CHANGE_ROLE")
                .oldValue(oldRoles)
                .newValue("[" + newRole.getName() + "]")
                .performedBy(adminUsername)
                .build());
    }

    @Transactional
    public void softDeleteUser(Long targetUserId, Long currentAdminId, String adminUsername) {
        if (targetUserId.equals(currentAdminId)) {
            throw new IllegalArgumentException("Bạn không thể tự xóa tài khoản của chính mình.");
        }

        User target = userRepository.findById(targetUserId)
                .filter(u -> u.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản người dùng."));

        target.setIsActive(false);
        target.setDeletedAt(LocalDateTime.now());
        userRepository.save(target);

        log.info("Admin [{}] soft-deleted user [{}]", adminUsername, target.getUsername());

        auditLogRepository.save(AuditLog.builder()
                .entityName("User")
                .entityId(target.getId())
                .action("SOFT_DELETE_USER")
                .oldValue("username=" + target.getUsername() + ", active=true")
                .newValue("deletedAt=" + target.getDeletedAt())
                .performedBy(adminUsername)
                .build());
    }
}