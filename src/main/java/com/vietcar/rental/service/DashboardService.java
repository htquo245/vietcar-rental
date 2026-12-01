package com.vietcar.rental.service;

import com.vietcar.rental.entity.Car;
import com.vietcar.rental.entity.Rental;
import com.vietcar.rental.repository.CarRepository;
import com.vietcar.rental.repository.RentalRepository;
import com.vietcar.rental.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final RentalRepository rentalRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;

    public Map<String, Object> getDashboardMetrics() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // 1. Thống kê tổng quan (KPI Cards)
        BigDecimal totalRevenue = rentalRepository.calculateTotalCompletedRevenue();
        long totalCars = carRepository.countByIsActiveTrueAndDeletedAtIsNull();
        long availableCars = carRepository.countByStatusAndIsActiveTrueAndDeletedAtIsNull(Car.Status.AVAILABLE);
        long reservedCars = carRepository.countByStatusAndIsActiveTrueAndDeletedAtIsNull(Car.Status.RESERVED);
        long rentedCars = carRepository.countByStatusAndIsActiveTrueAndDeletedAtIsNull(Car.Status.RENTED);
        long maintenanceCars = carRepository.countByStatusAndIsActiveTrueAndDeletedAtIsNull(Car.Status.MAINTENANCE);
        long activeUsers = userRepository.countByIsActiveTrueAndDeletedAtIsNull();

        stats.put("totalRevenue", totalRevenue != null ? totalRevenue : BigDecimal.ZERO);
        stats.put("totalCars", totalCars);
        stats.put("availableCars", availableCars);
        stats.put("reservedCars", reservedCars);
        stats.put("rentedCars", rentedCars);
        stats.put("maintenanceCars", maintenanceCars);
        stats.put("activeUsers", activeUsers);

        // 2. Thống kê số lượng đơn thuê theo trạng thái
        stats.put("pendingRentals", rentalRepository.countByStatus(Rental.Status.PENDING));
        stats.put("approvedRentals", rentalRepository.countByStatus(Rental.Status.APPROVED));
        stats.put("inProgressRentals", rentalRepository.countByStatus(Rental.Status.IN_PROGRESS));
        stats.put("completedRentals", rentalRepository.countByStatus(Rental.Status.COMPLETED));
        stats.put("cancelledRentals", rentalRepository.countByStatus(Rental.Status.CANCELLED));

        // 3. Dữ liệu biểu đồ doanh thu theo tháng
        List<Object[]> monthlyRows = rentalRepository.findMonthlyCompletedRevenue();
        List<String> monthLabels = new ArrayList<>();
        List<BigDecimal> monthRevenues = new ArrayList<>();

        for (Object[] row : monthlyRows) {
            monthLabels.add(String.valueOf(row[0]));
            monthRevenues.add(row[1] != null ? new BigDecimal(row[1].toString()) : BigDecimal.ZERO);
        }

        stats.put("monthLabels", monthLabels);
        stats.put("monthRevenues", monthRevenues);

        return stats;
    }
}