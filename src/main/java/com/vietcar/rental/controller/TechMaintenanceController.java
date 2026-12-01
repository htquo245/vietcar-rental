package com.vietcar.rental.controller;

import com.vietcar.rental.dto.MaintenanceRequest;
import com.vietcar.rental.entity.MaintenanceLog;
import com.vietcar.rental.repository.CarRepository;
import com.vietcar.rental.security.CustomUserDetails;
import com.vietcar.rental.service.AlertService;
import com.vietcar.rental.service.MaintenanceService;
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

import java.time.LocalDate;

@Controller
@RequestMapping("/tech/maintenance")
@PreAuthorize("hasAnyRole('TECHNICIAN', 'ADMIN')")
@RequiredArgsConstructor
public class TechMaintenanceController {

    private final MaintenanceService maintenanceService;
    private final CarRepository carRepository;
    private final AlertService alertService;

    @GetMapping
    public String listMaintenance(@RequestParam(required = false) MaintenanceLog.Status status,
                                  @RequestParam(required = false) String keyword,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "10") int size,
                                  Model model) {
        Page<MaintenanceLog> logPage = maintenanceService.searchLogs(status, keyword, page, size);
        model.addAttribute("logPage", logPage);
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("maintenanceAlerts", alertService.getMaintenanceAlerts());
        return "tech/maintenance";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        MaintenanceRequest req = new MaintenanceRequest();
        req.setServiceDate(LocalDate.now());
        model.addAttribute("maintenanceRequest", req);
        model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
        model.addAttribute("pageTitle", "Tạo phiếu bảo trì / sửa chữa xe");
        return "tech/maintenance-form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("maintenanceRequest", maintenanceService.getFormById(id));
        model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
        model.addAttribute("pageTitle", "Cập nhật phiếu bảo trì");
        return "tech/maintenance-form";
    }

    @PostMapping("/save")
    public String saveMaintenance(@Valid @ModelAttribute("maintenanceRequest") MaintenanceRequest req,
                                  BindingResult bindingResult,
                                  @AuthenticationPrincipal CustomUserDetails currentUser,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
            model.addAttribute("pageTitle", req.getId() == null ? "Tạo phiếu bảo trì / sửa chữa xe" : "Cập nhật phiếu bảo trì");
            return "tech/maintenance-form";
        }

        try {
            maintenanceService.saveMaintenance(req, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Lưu nhật ký bảo trì xe thành công!");
            return "redirect:/tech/maintenance";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
            model.addAttribute("pageTitle", req.getId() == null ? "Tạo phiếu bảo trì / sửa chữa xe" : "Cập nhật phiếu bảo trì");
            return "tech/maintenance-form";
        }
    }
}