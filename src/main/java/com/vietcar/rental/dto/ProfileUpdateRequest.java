package com.vietcar.rental.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class ProfileUpdateRequest {

    @NotBlank(message = "Họ và tên không được để trống")
    @Size(max = 100, message = "Họ và tên tối đa 100 ký tự")
    private String fullName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9}$", message = "Số điện thoại Việt Nam không hợp lệ (gồm 10 chữ số)")
    private String phone;

    @Pattern(regexp = "^$|^[0-9]{12}$", message = "Số GPLX phải để trống hoặc gồm đúng 12 chữ số")
    private String driverLicense;
}