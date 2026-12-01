package com.vietcar.rental.dto;

import com.vietcar.rental.entity.Inspection;
import com.vietcar.rental.entity.Payment;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter @Setter
public class InspectionRequest {

    @NotNull(message = "Thiếu mã đơn thuê xe")
    private Long rentalId;

    @NotNull(message = "Thiếu loại biên bản kiểm tra")
    private Inspection.InspectionType inspectionType;

    @NotNull(message = "Vui lòng nhập mức nhiên liệu / pin (%)")
    @Min(value = 0, message = "Mức nhiên liệu từ 0% đến 100%")
    @Max(value = 100, message = "Mức nhiên liệu từ 0% đến 100%")
    private Integer fuelLevelPercent = 100;

    @NotNull(message = "Vui lòng nhập số công-tơ-mét (Odometer)")
    @Min(value = 0, message = "Số km phải lớn hơn hoặc bằng 0")
    private Integer odometerKm;

    @NotBlank(message = "Vui lòng mô tả tình trạng ngoại thất")
    @Size(max = 255, message = "Mô tả ngoại thất tối đa 255 ký tự")
    private String exteriorStatus;

    @NotBlank(message = "Vui lòng mô tả tình trạng nội thất")
    @Size(max = 255, message = "Mô tả nội thất tối đa 255 ký tự")
    private String interiorStatus;

    @Size(max = 1000, message = "Ghi chú hư hỏng tối đa 1000 ký tự")
    private String damageNotes;

    @DecimalMin(value = "0", message = "Phí hư hỏng không được âm")
    private BigDecimal damageFee = BigDecimal.ZERO;

    private Payment.PaymentMethod settlementMethod = Payment.PaymentMethod.CASH;

    // Đánh dấu chuyển xe sang bảo trì nếu phát hiện hư hỏng nặng khi trả xe
    private boolean requireMaintenance = false;
}