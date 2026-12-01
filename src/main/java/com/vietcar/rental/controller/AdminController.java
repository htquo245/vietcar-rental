package com.vietcar.rental.controller;

import com.vietcar.rental.dto.AdminUserCreateRequest;
import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.User;
import com.vietcar.rental.security.CustomUserDetails;
import com.vietcar.rental.service.AdminUserService;
import com.vietcar.rental.service.AlertService;
import com.vietcar.rental.service.DashboardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final DashboardService dashboardService;
    private final AdminUserService adminUserService;
    private final AlertService alertService;

    @GetMapping("/dashboard")
    public String showDashboard(Model model) {
        model.addAllAttributes(dashboardService.getDashboardMetrics());
        model.addAttribute("insuranceAlerts", alertService.getInsuranceAlerts());
        model.addAttribute("maintenanceAlerts", alertService.getMaintenanceAlerts());
        return "admin/dashboard";
    }

    @GetMapping("/users")
    public String listUsers(@RequestParam(required = false) String keyword,
                            @RequestParam(required = false) Boolean isActive,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            Model model) {
        Page<User> userPage = adminUserService.searchUsers(keyword, isActive, page, size);
        model.addAttribute("userPage", userPage);
        model.addAttribute("roles", adminUserService.getAllRoles());
        model.addAttribute("keyword", keyword);
        model.addAttribute("isActive", isActive);
        return "admin/users";
    }

    @GetMapping("/users/new")
    public String showCreateUserForm(Model model) {
        model.addAttribute("userRequest", new AdminUserCreateRequest());
        model.addAttribute("roles", adminUserService.getAllRoles());
        return "admin/user-form";
    }

    @PostMapping("/users/create")
    public String createUser(@Valid @ModelAttribute("userRequest") AdminUserCreateRequest req,
                             BindingResult bindingResult,
                             @AuthenticationPrincipal CustomUserDetails currentAdmin,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", adminUserService.getAllRoles());
            return "admin/user-form";
        }

        try {
            adminUserService.createUserByAdmin(req, currentAdmin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Tạo tài khoản '" + req.getUsername() + "' thành công!");
            return "redirect:/admin/users";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("roles", adminUserService.getAllRoles());
            return "admin/user-form";
        }
    }

    @PostMapping("/users/{id}/toggle-status")
    public String toggleUserStatus(@PathVariable Long id,
                                   @AuthenticationPrincipal CustomUserDetails currentAdmin,
                                   RedirectAttributes redirectAttributes) {
        try {
            adminUserService.toggleUserActiveStatus(id, currentAdmin.getId(), currentAdmin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật trạng thái hoạt động của tài khoản.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/change-role")
    public String changeUserRole(@PathVariable Long id,
                                 @RequestParam String roleName,
                                 @AuthenticationPrincipal CustomUserDetails currentAdmin,
                                 RedirectAttributes redirectAttributes) {
        try {
            adminUserService.changeUserRole(id, roleName, currentAdmin.getId(), currentAdmin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Đã cập nhật vai trò người dùng thành công.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable Long id,
                             @AuthenticationPrincipal CustomUserDetails currentAdmin,
                             RedirectAttributes redirectAttributes) {
        try {
            adminUserService.softDeleteUser(id, currentAdmin.getId(), currentAdmin.getUsername());
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa mềm tài khoản khỏi hệ thống.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/audit-logs")
    public String viewAuditLogs(@RequestParam(defaultValue = "0") int page,
                                @RequestParam(defaultValue = "15") int size,
                                Model model) {
        Page<AuditLog> logPage = adminUserService.getAuditLogs(page, size);
        model.addAttribute("logPage", logPage);
        return "admin/audit-logs";
    }
}