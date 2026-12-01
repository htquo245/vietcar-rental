package com.vietcar.rental.controller;

import com.vietcar.rental.dto.InspectionRequest;
import com.vietcar.rental.entity.Inspection;
import com.vietcar.rental.entity.Rental;
import com.vietcar.rental.security.CustomUserDetails;
import com.vietcar.rental.service.InspectionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;

@Controller
@RequestMapping("/tech/inspections")
@PreAuthorize("hasAnyRole('TECHNICIAN', 'ADMIN')")
@RequiredArgsConstructor
public class TechInspectionController {

    private final InspectionService inspectionService;

    @GetMapping
    public String listPendingInspections(Model model) {
        model.addAttribute("rentals", inspectionService.getRentalsForTechnician());
        return "tech/inspections";
    }

    @GetMapping("/form/{rentalId}")
    public String showInspectionForm(@PathVariable Long rentalId, Model model) {
        Rental rental = inspectionService.getRentalForInspection(rentalId);

        if (rental.getStatus() != Rental.Status.APPROVED && rental.getStatus() != Rental.Status.IN_PROGRESS) {
            throw new IllegalArgumentException("Đơn thuê này không ở trạng thái cần giao hoặc nhận xe.");
        }

        Inspection.InspectionType type = (rental.getStatus() == Rental.Status.APPROVED)
                ? Inspection.InspectionType.HANDOVER
                : Inspection.InspectionType.RETURN;

        InspectionRequest req = new InspectionRequest();
        req.setRentalId(rental.getId());
        req.setInspectionType(type);

        model.addAttribute("inspectionRequest", req);
        model.addAttribute("rental", rental);
        model.addAttribute("previousInspections", inspectionService.getInspectionsByRental(rentalId));
        model.addAttribute("estimatedLateFee",
                type == Inspection.InspectionType.RETURN
                        ? inspectionService.calculateLateFee(rental, LocalDateTime.now())
                        : java.math.BigDecimal.ZERO);

        return "tech/inspection-form";
    }

    @PostMapping("/save")
    public String submitInspection(@Valid @ModelAttribute("inspectionRequest") InspectionRequest req,
                                   BindingResult bindingResult,
                                   @AuthenticationPrincipal CustomUserDetails currentUser,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        Rental rental = inspectionService.getRentalForInspection(req.getRentalId());

        if (bindingResult.hasErrors()) {
            model.addAttribute("rental", rental);
            model.addAttribute("previousInspections", inspectionService.getInspectionsByRental(rental.getId()));
            model.addAttribute("estimatedLateFee",
                    req.getInspectionType() == Inspection.InspectionType.RETURN
                            ? inspectionService.calculateLateFee(rental, LocalDateTime.now())
                            : java.math.BigDecimal.ZERO);
            return "tech/inspection-form";
        }

        try {
            inspectionService.processInspection(req, currentUser.getId());
            String msg = (req.getInspectionType() == Inspection.InspectionType.HANDOVER)
                    ? "Đã lập biên bản GIAO XE thành công! Đơn chuyển sang IN_PROGRESS."
                    : "Đã nghiệm thu NHẬN TRẢ XE và tất toán hợp đồng thành công!";
            redirectAttributes.addFlashAttribute("successMessage", msg);
            return "redirect:/tech/inspections";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("rental", rental);
            model.addAttribute("previousInspections", inspectionService.getInspectionsByRental(rental.getId()));
            model.addAttribute("estimatedLateFee",
                    req.getInspectionType() == Inspection.InspectionType.RETURN
                            ? inspectionService.calculateLateFee(rental, LocalDateTime.now())
                            : java.math.BigDecimal.ZERO);
            return "tech/inspection-form";
        }
    }
}