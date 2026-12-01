package com.vietcar.rental.controller;

import com.vietcar.rental.dto.CarRequest;
import com.vietcar.rental.entity.Car;
import com.vietcar.rental.service.CarService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/manage/cars")
@PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
@RequiredArgsConstructor
public class CarManageController {

    private final CarService carService;

    @GetMapping
    public String manageCars(@RequestParam(required = false) String keyword,
                             @RequestParam(required = false) String brand,
                             @RequestParam(required = false) Integer seats,
                             @RequestParam(required = false) Car.Transmission transmission,
                             @RequestParam(required = false) Car.FuelType fuelType,
                             @RequestParam(required = false) Car.Status status,
                             @RequestParam(required = false) BigDecimal minPrice,
                             @RequestParam(required = false) BigDecimal maxPrice,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "10") int size,
                             @RequestParam(defaultValue = "id") String sortField,
                             @RequestParam(defaultValue = "desc") String sortDir,
                             Model model) {

        Page<Car> carPage = carService.searchCars(keyword, brand, seats, transmission,
                fuelType, status, minPrice, maxPrice, page, size, sortField, sortDir);

        model.addAttribute("carPage", carPage);
        model.addAttribute("brands", carService.getAllBrands());
        model.addAttribute("keyword", keyword);
        model.addAttribute("brand", brand);
        model.addAttribute("seats", seats);
        model.addAttribute("transmission", transmission);
        model.addAttribute("fuelType", fuelType);
        model.addAttribute("status", status);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("sortField", sortField);
        model.addAttribute("sortDir", sortDir);

        return "manage/cars";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("carRequest", new CarRequest());
        model.addAttribute("pageTitle", "Thêm xe mới");
        return "manage/car-form";
    }

    @GetMapping("/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        model.addAttribute("carRequest", carService.getCarFormById(id));
        model.addAttribute("pageTitle", "Cập nhật thông tin xe");
        return "manage/car-form";
    }

    @PostMapping("/save")
    public String saveCar(@Valid @ModelAttribute("carRequest") CarRequest carRequest,
                          BindingResult bindingResult,
                          @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                          Authentication authentication,
                          Model model,
                          RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", carRequest.getId() == null ? "Thêm xe mới" : "Cập nhật thông tin xe");
            return "manage/car-form";
        }

        try {
            carService.saveCar(carRequest, imageFile, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage",
                    carRequest.getId() == null ? "Thêm xe mới thành công!" : "Cập nhật thông tin xe thành công!");
            return "redirect:/manage/cars";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("pageTitle", carRequest.getId() == null ? "Thêm xe mới" : "Cập nhật thông tin xe");
            return "manage/car-form";
        }
    }

    @PostMapping("/delete/{id}")
    public String deleteCar(@PathVariable Long id,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        try {
            carService.softDeleteCar(id, authentication.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Đã xóa xe khỏi danh sách hoạt động.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/manage/cars";
    }
}