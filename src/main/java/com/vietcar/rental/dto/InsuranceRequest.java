package com.vietcar.rental.dto;

import com.vietcar.rental.entity.Insurance;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter @Setter
public class InsuranceRequest {

    private Long id;

    @NotNull(message = "Vui lòng chọn xe được bảo hiểm")
    private Long carId;

    @NotBlank(message = "Đơn vị bảo hiểm không được để trống")
    @Size(max = 100, message = "Tên đơn vị bảo hiểm tối đa 100 ký tự")
    private String provider;

    @NotBlank(message = "Số hợp đồng bảo hiểm không được để trống")
    @Size(max = 50, message = "Số hợp đồng tối đa 50 ký tự")
    private String policyNumber;

    @NotNull(message = "Vui lòng chọn loại hình bảo hiểm")
    private Insurance.CoverageType coverageType;

    @NotNull(message = "Vui lòng chọn ngày hiệu lực")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @NotNull(message = "Vui lòng chọn ngày hết hạn")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    @NotNull(message = "Phí bảo hiểm không được để trống")
    @DecimalMin(value = "100000", message = "Phí bảo hiểm tối thiểu 100.000 VNĐ")
    private BigDecimal premiumAmount;

    @NotNull(message = "Vui lòng chọn trạng thái")
    private Insurance.Status status = Insurance.Status.ACTIVE;
}