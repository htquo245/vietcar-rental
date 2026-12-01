package com.vietcar.rental.service;

import com.vietcar.rental.entity.Insurance;
import com.vietcar.rental.entity.MaintenanceLog;
import com.vietcar.rental.repository.InsuranceRepository;
import com.vietcar.rental.repository.MaintenanceLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AlertService {

    private final InsuranceRepository insuranceRepository;
    private final MaintenanceLogRepository maintenanceLogRepository;

    /**
     * Lấy các hợp đồng bảo hiểm đã hết hạn hoặc sắp hết hạn trong 30 ngày tới.
     */
    public List<Insurance> getInsuranceAlerts() {
        return insuranceRepository.findExpiringOrExpiredInsurances(LocalDate.now().plusDays(30));
    }

    /**
     * Lấy các xe sắp đến hạn bảo dưỡng định kỳ trong 14 ngày tới.
     */
    public List<MaintenanceLog> getMaintenanceAlerts() {
        return maintenanceLogRepository.findUpcomingMaintenanceReminders(LocalDate.now().plusDays(14));
    }
}