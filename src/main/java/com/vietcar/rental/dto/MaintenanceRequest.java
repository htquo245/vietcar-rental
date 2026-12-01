package com.vietcar.rental.dto;

import com.vietcar.rental.entity.MaintenanceLog;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter
public class MaintenanceRequest {

    private Long id;

    @NotNull(message = "Vui lòng chọn xe cần bảo trì")
    private Long carId;

    @NotNull(message = "Vui lòng chọn loại hình bảo trì")
    private MaintenanceLog.MaintenanceType maintenanceType;

    @NotBlank(message = "Vui lòng nhập nội dung bảo trì / sửa chữa")
    @Size(max = 1000, message = "Nội dung mô tả tối đa 1000 ký tự")
    private String description;

    @NotNull(message = "Chi phí bảo trì không được để trống")
    @DecimalMin(value = "0", message = "Chi phí bảo trì không được âm")
    private BigDecimal cost = BigDecimal.ZERO;

    @NotNull(message = "Vui lòng chọn ngày thực hiện")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate serviceDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate nextServiceDate;

    @NotNull(message = "Vui lòng chọn trạng thái")
    private MaintenanceLog.Status status = MaintenanceLog.Status.IN_PROGRESS;
}