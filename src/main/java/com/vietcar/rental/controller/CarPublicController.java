package com.vietcar.rental.controller;

import com.vietcar.rental.entity.Car;
import com.vietcar.rental.service.CarService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Controller
@RequestMapping("/cars")
@RequiredArgsConstructor
public class CarPublicController {

    private final CarService carService;

    @GetMapping
    public String listCars(@RequestParam(required = false) String keyword,
                           @RequestParam(required = false) String brand,
                           @RequestParam(required = false) Integer seats,
                           @RequestParam(required = false) Car.Transmission transmission,
                           @RequestParam(required = false) Car.FuelType fuelType,
                           @RequestParam(required = false) Car.Status status,
                           @RequestParam(required = false) BigDecimal minPrice,
                           @RequestParam(required = false) BigDecimal maxPrice,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "6") int size,
                           @RequestParam(defaultValue = "createdAt") String sortField,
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

        return "cars/list";
    }

    @GetMapping("/{id}")
    public String carDetail(@PathVariable Long id, Model model) {
        model.addAttribute("car", carService.getActiveCarById(id));
        return "cars/detail";
    }
}