package com.vietcar.rental.service;

import com.vietcar.rental.dto.InsuranceRequest;
import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.Car;
import com.vietcar.rental.entity.Insurance;
import com.vietcar.rental.repository.AuditLogRepository;
import com.vietcar.rental.repository.CarRepository;
import com.vietcar.rental.repository.InsuranceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class InsuranceService {

    private final InsuranceRepository insuranceRepository;
    private final CarRepository carRepository;
    private final AuditLogRepository auditLogRepository;

    public Page<Insurance> searchInsurances(Insurance.Status status, String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("endDate").ascending());
        return insuranceRepository.searchInsurances(status, keyword, pageable);
    }

    public InsuranceRequest getFormById(Long id) {
        Insurance ins = insuranceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hợp đồng bảo hiểm."));
        InsuranceRequest dto = new InsuranceRequest();
        dto.setId(ins.getId());
        dto.setCarId(ins.getCar().getId());
        dto.setProvider(ins.getProvider());
        dto.setPolicyNumber(ins.getPolicyNumber());
        dto.setCoverageType(ins.getCoverageType());
        dto.setStartDate(ins.getStartDate());
        dto.setEndDate(ins.getEndDate());
        dto.setPremiumAmount(ins.getPremiumAmount());
        dto.setStatus(ins.getStatus());
        return dto;
    }

    @Transactional
    public void saveInsurance(InsuranceRequest req, String performedBy) {
        if (!req.getEndDate().isAfter(req.getStartDate())) {
            throw new IllegalArgumentException("Ngày hết hạn bảo hiểm phải sau ngày bắt đầu hiệu lực.");
        }

        String policyNum = req.getPolicyNumber().trim().toUpperCase();
        boolean isNew = (req.getId() == null);

        if (isNew && insuranceRepository.existsByPolicyNumber(policyNum)) {
            throw new IllegalArgumentException("Số hợp đồng bảo hiểm " + policyNum + " đã tồn tại.");
        }
        if (!isNew && insuranceRepository.existsByPolicyNumberAndIdNot(policyNum, req.getId())) {
            throw new IllegalArgumentException("Số hợp đồng bảo hiểm " + policyNum + " đã thuộc về bản ghi khác.");
        }

        Car car = carRepository.findById(req.getCarId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy xe được chọn."));

        Insurance insurance = isNew ? new Insurance() : insuranceRepository.findById(req.getId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy hợp đồng bảo hiểm."));

        String oldStatus = isNew ? null : insurance.getStatus().name();

        insurance.setCar(car);
        insurance.setProvider(req.getProvider().trim());
        insurance.setPolicyNumber(policyNum);
        insurance.setCoverageType(req.getCoverageType());
        insurance.setStartDate(req.getStartDate());
        insurance.setEndDate(req.getEndDate());
        insurance.setPremiumAmount(req.getPremiumAmount());

        // Tự động cập nhật EXPIRED nếu ngày hết hạn đã qua
        if (req.getEndDate().isBefore(LocalDate.now())) {
            insurance.setStatus(Insurance.Status.EXPIRED);
        } else {
            insurance.setStatus(req.getStatus());
        }

        Insurance saved = insuranceRepository.save(insurance);

        auditLogRepository.save(AuditLog.builder()
                .entityName("Insurance")
                .entityId(saved.getId())
                .action(isNew ? "CREATE" : "UPDATE")
                .oldValue(oldStatus)
                .newValue("policy=" + policyNum + ", car=" + car.getLicensePlate() + ", status=" + saved.getStatus())
                .performedBy(performedBy)
                .build());
    }
}