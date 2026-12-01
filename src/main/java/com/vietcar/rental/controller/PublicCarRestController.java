package com.vietcar.rental.controller;

import com.vietcar.rental.dto.CarApiResponse;
import com.vietcar.rental.entity.Car;
import com.vietcar.rental.repository.CarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public/cars")
@RequiredArgsConstructor
public class PublicCarRestController {

    private final CarRepository carRepository;

    @GetMapping
    public ResponseEntity<Map<String, Object>> getPublicCars(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String brand,
            @RequestParam(required = false) Integer seats,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "false") boolean onlyAvailable,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);

        List<CarApiResponse> filtered = carRepository.findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc()
                .stream()
                .filter(c -> !onlyAvailable || c.getStatus() == Car.Status.AVAILABLE)
                .filter(c -> brand == null || brand.isBlank() || c.getBrand().equalsIgnoreCase(brand.trim()))
                .filter(c -> seats == null || seats.equals(c.getSeats()))
                .filter(c -> maxPrice == null || (c.getDailyRate() != null && c.getDailyRate().compareTo(maxPrice) <= 0))
                .filter(c -> {
                    if (keyword == null || keyword.isBlank()) return true;
                    String kw = keyword.trim().toLowerCase();
                    return c.getBrand().toLowerCase().contains(kw)
                            || c.getModel().toLowerCase().contains(kw)
                            || c.getLicensePlate().toLowerCase().contains(kw);
                })
                .map(CarApiResponse::fromEntity)
                .toList();

        int totalElements = filtered.size();
        int totalPages = (int) Math.ceil((double) totalElements / safeSize);
        int fromIndex = Math.min(safePage * safeSize, totalElements);
        int toIndex = Math.min(fromIndex + safeSize, totalElements);
        List<CarApiResponse> pageContent = filtered.subList(fromIndex, toIndex);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", 200);
        body.put("message", "Success");
        body.put("totalElements", totalElements);
        body.put("totalPages", totalPages);
        body.put("currentPage", safePage);
        body.put("pageSize", safeSize);
        body.put("data", pageContent);

        return ResponseEntity.ok(body);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getPublicCarById(@PathVariable Long id) {
        Car car = carRepository.findById(id)
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()) && c.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy xe với ID: " + id));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", 200);
        body.put("message", "Success");
        body.put("data", CarApiResponse.fromEntity(car));

        return ResponseEntity.ok(body);
    }
}