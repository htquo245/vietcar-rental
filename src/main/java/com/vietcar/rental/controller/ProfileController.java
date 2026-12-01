package com.vietcar.rental.controller;

import com.vietcar.rental.dto.ChangePasswordRequest;
import com.vietcar.rental.dto.ProfileUpdateRequest;
import com.vietcar.rental.entity.User;
import com.vietcar.rental.security.CustomUserDetails;
import com.vietcar.rental.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    @GetMapping
    public String viewProfile(@AuthenticationPrincipal CustomUserDetails currentUser, Model model) {
        User user = profileService.getCurrentUser(currentUser.getId());
        model.addAttribute("user", user);
        model.addAttribute("profileRequest", profileService.buildProfileForm(user));
        model.addAttribute("passwordRequest", new ChangePasswordRequest());
        return "profile/index";
    }

    @PostMapping("/update")
    public String updateProfile(@Valid @ModelAttribute("profileRequest") ProfileUpdateRequest profileRequest,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails currentUser,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        User user = profileService.getCurrentUser(currentUser.getId());

        if (bindingResult.hasErrors()) {
            model.addAttribute("user", user);
            model.addAttribute("passwordRequest", new ChangePasswordRequest());
            return "profile/index";
        }

        try {
            profileService.updateProfile(currentUser.getId(), profileRequest);
            redirectAttributes.addFlashAttribute("profileSuccess", "Cập nhật thông tin cá nhân thành công!");
            return "redirect:/profile";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("user", user);
            model.addAttribute("passwordRequest", new ChangePasswordRequest());
            model.addAttribute("profileError", ex.getMessage());
            return "profile/index";
        }
    }

    @PostMapping("/change-password")
    public String changePassword(@Valid @ModelAttribute("passwordRequest") ChangePasswordRequest passwordRequest,
                                 BindingResult bindingResult,
                                 @AuthenticationPrincipal CustomUserDetails currentUser,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        User user = profileService.getCurrentUser(currentUser.getId());

        if (bindingResult.hasErrors()) {
            model.addAttribute("user", user);
            model.addAttribute("profileRequest", profileService.buildProfileForm(user));
            return "profile/index";
        }

        try {
            profileService.changePassword(currentUser.getId(), passwordRequest);
            redirectAttributes.addFlashAttribute("passwordSuccess", "Đổi mật khẩu thành công!");
            return "redirect:/profile";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("user", user);
            model.addAttribute("profileRequest", profileService.buildProfileForm(user));
            model.addAttribute("passwordError", ex.getMessage());
            return "profile/index";
        }
    }
}