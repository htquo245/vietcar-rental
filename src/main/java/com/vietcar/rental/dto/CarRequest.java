package com.vietcar.rental.dto;

import com.vietcar.rental.entity.Car;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class CarRequest {

    private Long id;

    @NotBlank(message = "Biển số xe không được để trống")
    @Pattern(regexp = "^[0-9]{2}[A-Z]-[0-9]{3}\\.[0-9]{2}$",
             message = "Biển số phải đúng định dạng VN (VD: 51H-123.45)")
    private String licensePlate;

    @NotBlank(message = "Hãng xe không được để trống")
    @Size(max = 50, message = "Hãng xe tối đa 50 ký tự")
    private String brand;

    @NotBlank(message = "Dòng xe (Model) không được để trống")
    @Size(max = 50, message = "Dòng xe tối đa 50 ký tự")
    private String model;

    @NotNull(message = "Năm sản xuất không được để trống")
    @Min(value = 2010, message = "Năm sản xuất từ 2010 trở lên")
    @Max(value = 2027, message = "Năm sản xuất không hợp lệ")
    private Integer manufactureYear;

    @NotBlank(message = "Màu sắc không được để trống")
    @Size(max = 30, message = "Màu sắc tối đa 30 ký tự")
    private String color;

    @NotNull(message = "Số chỗ ngồi không được để trống")
    @Min(value = 2, message = "Tối thiểu 2 chỗ")
    @Max(value = 16, message = "Tối đa 16 chỗ")
    private Integer seats;

    @NotNull(message = "Vui lòng chọn loại hộp số")
    private Car.Transmission transmission;

    @NotNull(message = "Vui lòng chọn loại nhiên liệu")
    private Car.FuelType fuelType;

    @NotNull(message = "Giá thuê/ngày không được để trống")
    @DecimalMin(value = "100000", message = "Giá thuê tối thiểu 100.000 VNĐ/ngày")
    private BigDecimal dailyRate;

    @NotNull(message = "Vui lòng chọn trạng thái xe")
    private Car.Status status = Car.Status.AVAILABLE;

    @Size(max = 255, message = "Tiện ích tối đa 255 ký tự")
    private String features;

    private String existingImageUrl;
}