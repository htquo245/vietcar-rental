package com.vietcar.rental.service;

import com.vietcar.rental.dto.CarRequest;
import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.Car;
import com.vietcar.rental.repository.AuditLogRepository;
import com.vietcar.rental.repository.CarRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CarService {

    private final CarRepository carRepository;
    private final AuditLogRepository auditLogRepository;
    private final FileStorageService fileStorageService;

    public Page<Car> searchCars(String keyword, String brand, Integer seats,
                                Car.Transmission transmission, Car.FuelType fuelType,
                                Car.Status status, BigDecimal minPrice, BigDecimal maxPrice,
                                int page, int size, String sortField, String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("asc")
                ? Sort.by(sortField).ascending()
                : Sort.by(sortField).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        return carRepository.searchCars(keyword, brand, seats, transmission,
                fuelType, status, minPrice, maxPrice, pageable);
    }

    public List<String> getAllBrands() {
        return carRepository.findAllDistinctBrands();
    }

    public Car getActiveCarById(Long id) {
        return carRepository.findById(id)
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()) && c.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy xe với ID: " + id));
    }

    public CarRequest getCarFormById(Long id) {
        Car car = getActiveCarById(id);
        CarRequest dto = new CarRequest();
        dto.setId(car.getId());
        dto.setLicensePlate(car.getLicensePlate());
        dto.setBrand(car.getBrand());
        dto.setModel(car.getModel());
        dto.setManufactureYear(car.getManufactureYear());
        dto.setColor(car.getColor());
        dto.setSeats(car.getSeats());
        dto.setTransmission(car.getTransmission());
        dto.setFuelType(car.getFuelType());
        dto.setDailyRate(car.getDailyRate());
        dto.setStatus(car.getStatus());
        dto.setFeatures(car.getFeatures());
        dto.setExistingImageUrl(car.getImageUrl());
        return dto;
    }

    @Transactional
    public void saveCar(CarRequest req, MultipartFile imageFile, String performedBy) {
        String plate = req.getLicensePlate().trim().toUpperCase();
        boolean isNew = (req.getId() == null);

        if (isNew && carRepository.existsByLicensePlate(plate)) {
            throw new IllegalArgumentException("Biển số xe " + plate + " đã tồn tại trên hệ thống.");
        }
        if (!isNew && carRepository.existsByLicensePlateAndIdNot(plate, req.getId())) {
            throw new IllegalArgumentException("Biển số xe " + plate + " đã thuộc về một xe khác.");
        }

        Car car = isNew ? new Car() : getActiveCarById(req.getId());
        String oldSummary = isNew ? null : car.getLicensePlate() + " | " + car.getStatus() + " | " + car.getDailyRate();

        car.setLicensePlate(plate);
        car.setBrand(req.getBrand().trim());
        car.setModel(req.getModel().trim());
        car.setManufactureYear(req.getManufactureYear());
        car.setColor(req.getColor().trim());
        car.setSeats(req.getSeats());
        car.setTransmission(req.getTransmission());
        car.setFuelType(req.getFuelType());
        car.setDailyRate(req.getDailyRate());
        car.setStatus(req.getStatus());
        car.setFeatures(req.getFeatures() != null ? req.getFeatures().trim() : null);

        String uploadedUrl = fileStorageService.storeCarImage(imageFile);
        if (uploadedUrl != null) {
            car.setImageUrl(uploadedUrl);
        } else if (!isNew && req.getExistingImageUrl() != null) {
            car.setImageUrl(req.getExistingImageUrl());
        }

        Car saved = carRepository.save(car);

        auditLogRepository.save(AuditLog.builder()
                .entityName("Car")
                .entityId(saved.getId())
                .action(isNew ? "CREATE" : "UPDATE")
                .oldValue(oldSummary)
                .newValue(saved.getLicensePlate() + " | " + saved.getStatus() + " | " + saved.getDailyRate())
                .performedBy(performedBy)
                .build());
    }

    @Transactional
    public void softDeleteCar(Long id, String performedBy) {
        Car car = getActiveCarById(id);
        if (car.getStatus() == Car.Status.RENTED || car.getStatus() == Car.Status.RESERVED) {
            throw new IllegalArgumentException("Không thể xóa xe đang được thuê hoặc đã có khách đặt trước.");
        }

        car.setIsActive(false);
        car.setDeletedAt(LocalDateTime.now());
        carRepository.save(car);

        auditLogRepository.save(AuditLog.builder()
                .entityName("Car")
                .entityId(car.getId())
                .action("SOFT_DELETE")
                .oldValue("isActive=true, plate=" + car.getLicensePlate())
                .newValue("isActive=false")
                .performedBy(performedBy)
                .build());
    }
}