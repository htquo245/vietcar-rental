package com.vietcar.rental;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class RentalBusinessRuleTest {

    // Hàm mô phỏng quy tắc tính số ngày thuê (tối thiểu 1 ngày)
    private int calculateRentalDays(LocalDateTime pickup, LocalDateTime dropoff) {
        if (!dropoff.isAfter(pickup)) {
            throw new IllegalArgumentException("Thời gian trả xe phải sau thời gian nhận xe");
        }
        long hours = ChronoUnit.HOURS.between(pickup, dropoff);
        return (int) Math.max(1, Math.ceil(hours / 24.0));
    }

    // Hàm mô phỏng kiểm tra trùng lịch đặt xe
    private boolean isOverlapping(LocalDateTime existingStart, LocalDateTime existingEnd,
                                  LocalDateTime newStart, LocalDateTime newEnd) {
        return newStart.isBefore(existingEnd) && newEnd.isAfter(existingStart);
    }

    @Test
    @DisplayName("Tính đúng số ngày và tổng tiền thuê xe")
    void calculateTotalAmount_ShouldReturnCorrectAmount() {
        LocalDateTime pickup = LocalDateTime.of(2026, 12, 15, 8, 0);
        LocalDateTime dropoff = LocalDateTime.of(2026, 12, 18, 8, 0);
        BigDecimal dailyRate = new BigDecimal("700000.00");

        int totalDays = calculateRentalDays(pickup, dropoff);
        BigDecimal totalAmount = dailyRate.multiply(BigDecimal.valueOf(totalDays));

        assertEquals(3, totalDays);
        assertEquals(new BigDecimal("2100000.00"), totalAmount);
    }

    @Test
    @DisplayName("Báo lỗi khi thời gian trả xe trước hoặc bằng thời gian nhận xe")
    void calculateRentalDays_WhenReturnBeforePickup_ShouldThrowException() {
        LocalDateTime pickup = LocalDateTime.of(2026, 12, 15, 10, 0);
        LocalDateTime invalidDropoff = LocalDateTime.of(2026, 12, 15, 8, 0);

        assertThrows(IllegalArgumentException.class,
                () -> calculateRentalDays(pickup, invalidDropoff));
    }

    @Test
    @DisplayName("Phát hiện chính xác khi đơn mới trùng khung giờ với đơn đã đặt")
    void isOverlapping_ShouldDetectConflictingSchedule() {
        LocalDateTime bookedStart = LocalDateTime.of(2026, 12, 15, 8, 0);
        LocalDateTime bookedEnd = LocalDateTime.of(2026, 12, 18, 8, 0);

        // Trùng lịch (đặt từ 17/12 đến 19/12)
        assertTrue(isOverlapping(
                bookedStart, bookedEnd,
                LocalDateTime.of(2026, 12, 17, 8, 0),
                LocalDateTime.of(2026, 12, 19, 8, 0)
        ));

        // Không trùng lịch (đặt sau khi xe đã trả: từ 18/12 10:00 đến 20/12)
        assertFalse(isOverlapping(
                bookedStart, bookedEnd,
                LocalDateTime.of(2026, 12, 18, 10, 0),
                LocalDateTime.of(2026, 12, 20, 10, 0)
        ));
    }
}