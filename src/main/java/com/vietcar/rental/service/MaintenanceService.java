package com.vietcar.rental.service;

import com.vietcar.rental.dto.MaintenanceRequest;
import com.vietcar.rental.entity.*;
import com.vietcar.rental.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaintenanceService {

    private final MaintenanceLogRepository maintenanceLogRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public Page<MaintenanceLog> searchLogs(MaintenanceLog.Status status, String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("serviceDate").descending());
        return maintenanceLogRepository.searchLogs(status, keyword, pageable);
    }

    public MaintenanceRequest getFormById(Long id) {
        MaintenanceLog logItem = maintenanceLogRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu bảo trì với ID: " + id));
        MaintenanceRequest dto = new MaintenanceRequest();
        dto.setId(logItem.getId());
        dto.setCarId(logItem.getCar().getId());
        dto.setMaintenanceType(logItem.getMaintenanceType());
        dto.setDescription(logItem.getDescription());
        dto.setCost(logItem.getCost());
        dto.setServiceDate(logItem.getServiceDate());
        dto.setNextServiceDate(logItem.getNextServiceDate());
        dto.setStatus(logItem.getStatus());
        return dto;
    }

    @Transactional
    public void saveMaintenance(MaintenanceRequest req, Long technicianId) {
        if (req.getNextServiceDate() != null && !req.getNextServiceDate().isAfter(req.getServiceDate())) {
            throw new IllegalArgumentException("Ngày bảo dưỡng tiếp theo phải sau ngày thực hiện hiện tại.");
        }

        Car car = carRepository.findById(req.getCarId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy xe được chọn."));

        // Không cho phép đưa xe đang cho khách thuê vào bảo trì khi chưa nghiệm thu trả xe
        if (req.getStatus() != MaintenanceLog.Status.COMPLETED && car.getStatus() == Car.Status.RENTED) {
            throw new IllegalArgumentException("Xe " + car.getLicensePlate() + " đang được khách thuê (RENTED), vui lòng nhận trả xe trước.");
        }

        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin kỹ thuật viên."));

        boolean isNew = (req.getId() == null);
        MaintenanceLog item = isNew ? new MaintenanceLog() : maintenanceLogRepository.findById(req.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiếu bảo trì."));

        String oldStatus = isNew ? null : item.getStatus().name();

        item.setCar(car);
        item.setTechnician(technician);
        item.setMaintenanceType(req.getMaintenanceType());
        item.setDescription(req.getDescription().trim());
        item.setCost(req.getCost());
        item.setServiceDate(req.getServiceDate());
        item.setNextServiceDate(req.getNextServiceDate());
        item.setStatus(req.getStatus());

        MaintenanceLog saved = maintenanceLogRepository.save(item);

        // Đồng bộ trạng thái xe tự động
        if (req.getStatus() == MaintenanceLog.Status.IN_PROGRESS || req.getStatus() == MaintenanceLog.Status.SCHEDULED) {
            if (car.getStatus() == Car.Status.AVAILABLE) {
                car.setStatus(Car.Status.MAINTENANCE);
                carRepository.save(car);
            }
        } else if (req.getStatus() == MaintenanceLog.Status.COMPLETED) {
            long remainingMaintenance = maintenanceLogRepository.countActiveMaintenanceForCar(car.getId(), saved.getId());
            if (remainingMaintenance == 0 && car.getStatus() == Car.Status.MAINTENANCE) {
                car.setStatus(Car.Status.AVAILABLE);
                carRepository.save(car);
            }
        }

        log.info("Technician [{}] saved maintenance [{}] for car [{}], status=[{}]",
                technician.getUsername(), saved.getId(), car.getLicensePlate(), saved.getStatus());

        auditLogRepository.save(AuditLog.builder()
                .entityName("MaintenanceLog")
                .entityId(saved.getId())
                .action(isNew ? "CREATE_MAINTENANCE" : "UPDATE_MAINTENANCE")
                .oldValue(oldStatus)
                .newValue("car=" + car.getLicensePlate() + ", status=" + saved.getStatus() + ", cost=" + saved.getCost())
                .performedBy(technician.getUsername())
                .build());
    }
}