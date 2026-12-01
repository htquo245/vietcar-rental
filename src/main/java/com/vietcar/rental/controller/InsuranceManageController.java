package com.vietcar.rental.controller;

import com.vietcar.rental.dto.InsuranceRequest;
import com.vietcar.rental.entity.Insurance;
import com.vietcar.rental.repository.CarRepository;
import com.vietcar.rental.service.AlertService;
import com.vietcar.rental.service.InsuranceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manage/insurances")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
@RequiredArgsConstructor
public class InsuranceManageController {

    private final InsuranceService insuranceService;
    private final CarRepository carRepository;
    private final AlertService alertService;
    @GetMapping
    public String listInsurances(@RequestParam(required = false) Insurance.Status status,
                                 @RequestParam(required = false) String keyword,
                                 @RequestParam(defaultValue = "0") int page,
                                 @RequestParam(defaultValue = "10") int size,
                                 Model model) {
        Page<Insurance> insurancePage = insuranceService.searchInsurances(status, keyword, page, size);
        model.addAttribute("insurancePage", insurancePage);
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("insuranceAlerts", alertService.getInsuranceAlerts());
        return "manage/insurances";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("insuranceRequest", new InsuranceRequest());
        model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
        model.addAttribute("pageTitle", "Thêm hợp đồng bảo hiểm mới");
        return "manage/insurance-form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("insuranceRequest", insuranceService.getFormById(id));
        model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
        model.addAttribute("pageTitle", "Cập nhật / Gia hạn bảo hiểm");
        return "manage/insurance-form";
    }

    @PostMapping("/save")
    public String saveInsurance(@Valid @ModelAttribute("insuranceRequest") InsuranceRequest req,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
            model.addAttribute("pageTitle", req.getId() == null ? "Thêm hợp đồng bảo hiểm mới" : "Cập nhật / Gia hạn bảo hiểm");
            return "manage/insurance-form";
        }

        try {
            insuranceService.saveInsurance(req, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Lưu thông tin bảo hiểm thành công!");
            return "redirect:/manage/insurances";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("cars", carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc());
            model.addAttribute("pageTitle", req.getId() == null ? "Thêm hợp đồng bảo hiểm mới" : "Cập nhật / Gia hạn bảo hiểm");
            return "manage/insurance-form";
        }
    }
}