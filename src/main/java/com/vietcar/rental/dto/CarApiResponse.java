package com.vietcar.rental.dto;

import com.vietcar.rental.entity.Car;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class CarApiResponse {

    private Long id;
    private String licensePlate;
    private String brand;
    private String model;
    private Integer seats;
    private String transmission;
    private String fuelType;
    private BigDecimal dailyRate;
    private String status;
    private String imageUrl;

    public static CarApiResponse fromEntity(Car car) {
        return CarApiResponse.builder()
                .id(car.getId())
                .licensePlate(car.getLicensePlate())
                .brand(car.getBrand())
                .model(car.getModel())
                .seats(car.getSeats())
                .transmission(car.getTransmission() != null ? car.getTransmission().name() : null)
                .fuelType(car.getFuelType() != null ? car.getFuelType().name() : null)
                .dailyRate(car.getDailyRate())
                .status(car.getStatus() != null ? car.getStatus().name() : null)
                .imageUrl(car.getImageUrl())
                .build();
    }
}