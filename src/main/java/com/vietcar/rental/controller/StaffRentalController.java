package com.vietcar.rental.controller;

import com.vietcar.rental.entity.Rental;
import com.vietcar.rental.security.CustomUserDetails;
import com.vietcar.rental.service.RentalService;
import com.vietcar.rental.service.StaffRentalService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/manage/rentals")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
@RequiredArgsConstructor
public class StaffRentalController {

    private final StaffRentalService staffRentalService;
    private final RentalService rentalService;

    @GetMapping
    public String listRentals(@RequestParam(required = false) Rental.Status status,
                              @RequestParam(required = false) String keyword,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "10") int size,
                              Model model) {
        Page<Rental> rentalPage = staffRentalService.searchRentals(status, keyword, page, size);
        model.addAttribute("rentalPage", rentalPage);
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("size", size);
        return "manage/rentals";
    }

    @GetMapping("/{id}")
    public String rentalDetail(@PathVariable Long id, Model model) {
        Rental rental = staffRentalService.getRentalById(id);
        model.addAttribute("rental", rental);
        model.addAttribute("payments", rentalService.getRentalPayments(id));
        model.addAttribute("inspections", rentalService.getRentalInspections(id));
        return "manage/rental-detail";
    }

    @PostMapping("/{id}/approve")
    public String approveRental(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails currentUser,
                                RedirectAttributes redirectAttributes) {
        try {
            staffRentalService.approveRental(id, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đã duyệt đơn thuê xe thành công! Xe đã chuyển sang trạng thái RESERVED.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/manage/rentals/" + id;
    }

    @PostMapping("/{id}/reject")
    public String rejectRental(@PathVariable Long id,
                               @RequestParam(required = false) String reason,
                               @AuthenticationPrincipal CustomUserDetails currentUser,
                               RedirectAttributes redirectAttributes) {
        try {
            staffRentalService.rejectRental(id, currentUser.getId(), reason);
            redirectAttributes.addFlashAttribute("successMessage", "Đã từ chối đơn thuê xe.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/manage/rentals/" + id;
    }
}
