package com.vietcar.rental.dto;

import com.vietcar.rental.entity.Payment;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Getter @Setter
public class BookingRequest {

    @NotNull(message = "Thiếu thông tin xe cần đặt")
    private Long carId;

    @NotNull(message = "Vui lòng chọn thời gian nhận xe")
    @Future(message = "Thời gian nhận xe phải ở tương lai")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime pickupDatetime;

    @NotNull(message = "Vui lòng chọn thời gian trả xe")
    @Future(message = "Thời gian trả xe phải ở tương lai")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime returnDatetime;

    @NotNull(message = "Vui lòng chọn phương thức thanh toán cọc")
    private Payment.PaymentMethod paymentMethod = Payment.PaymentMethod.VNPAY;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String notes;
}