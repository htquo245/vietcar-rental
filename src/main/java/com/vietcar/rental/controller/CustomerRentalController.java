package com.vietcar.rental.controller;

import com.vietcar.rental.dto.BookingRequest;
import com.vietcar.rental.entity.Car;
import com.vietcar.rental.entity.Rental;
import com.vietcar.rental.security.CustomUserDetails;
import com.vietcar.rental.service.CarService;
import com.vietcar.rental.service.RentalService;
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
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerRentalController {

    private final RentalService rentalService;
    private final CarService carService;

    @GetMapping("/rentals/book/{carId}")
    public String showBookingForm(@PathVariable Long carId, Model model) {
        Car car = carService.getActiveCarById(carId);
        if (!model.containsAttribute("bookingRequest")) {
            BookingRequest req = new BookingRequest();
            req.setCarId(carId);
            model.addAttribute("bookingRequest", req);
        }
        model.addAttribute("car", car);
        return "rentals/book";
    }

    @PostMapping("/rentals/book")
    public String submitBooking(@Valid @ModelAttribute("bookingRequest") BookingRequest request,
                                BindingResult bindingResult,
                                @AuthenticationPrincipal CustomUserDetails currentUser,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        Car car = carService.getActiveCarById(request.getCarId());

        if (bindingResult.hasErrors()) {
            model.addAttribute("car", car);
            return "rentals/book";
        }

        try {
            Rental created = rentalService.createBooking(request, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Đặt xe thành công! Mã đơn của bạn là " + created.getRentalCode() + ". Vui lòng chờ nhân viên duyệt.");
            return "redirect:/my-rentals/" + created.getId();
        } catch (IllegalArgumentException ex) {
            model.addAttribute("car", car);
            model.addAttribute("errorMessage", ex.getMessage());
            return "rentals/book";
        }
    }

    @GetMapping("/my-rentals")
    public String myRentals(@AuthenticationPrincipal CustomUserDetails currentUser,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "8") int size,
                            Model model) {
        Page<Rental> rentalPage = rentalService.getCustomerRentals(currentUser.getId(), page, size);
        model.addAttribute("rentalPage", rentalPage);
        return "rentals/my-rentals";
    }

    @GetMapping("/my-rentals/{id}")
    public String myRentalDetail(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails currentUser,
                                 Model model) {
        Rental rental = rentalService.getRentalDetailForCustomer(id, currentUser.getId());
        model.addAttribute("rental", rental);
        model.addAttribute("payments", rentalService.getRentalPayments(id));
        model.addAttribute("inspections", rentalService.getRentalInspections(id));
        return "rentals/detail";
    }

    @PostMapping("/my-rentals/{id}/cancel")
    public String cancelRental(@PathVariable Long id,
                               @AuthenticationPrincipal CustomUserDetails currentUser,
                               RedirectAttributes redirectAttributes) {
        try {
            rentalService.cancelRentalByCustomer(id, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn thuê xe thành công.");
        } catch (IllegalArgumentException | SecurityException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/my-rentals/" + id;
    }
}