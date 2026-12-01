package com.vietcar.rental.service;

import com.vietcar.rental.dto.InspectionRequest;
import com.vietcar.rental.entity.*;
import com.vietcar.rental.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class InspectionService {

    private final InspectionRepository inspectionRepository;
    private final RentalRepository rentalRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final AuditLogRepository auditLogRepository;

    public List<Rental> getRentalsForTechnician() {
        return rentalRepository.findByStatusInWithDetails(
                List.of(Rental.Status.APPROVED, Rental.Status.IN_PROGRESS));
    }

    public Rental getRentalForInspection(Long rentalId) {
        return rentalRepository.findByIdWithDetails(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn thuê xe với ID: " + rentalId));
    }

    public List<Inspection> getInspectionsByRental(Long rentalId) {
        return inspectionRepository.findByRentalIdWithTechnician(rentalId);
    }

    /**
     * Tính phí trễ hạn dự kiến nếu trả xe sau thời hạn hợp đồng (ân hạn 30 phút).
     * Mỗi giờ trễ tính 15% đơn giá ngày, tối đa 100% đơn giá ngày cho mỗi 24h trễ.
     */
    public BigDecimal calculateLateFee(Rental rental, LocalDateTime returnTime) {
        if (!returnTime.isAfter(rental.getReturnDatetime().plusMinutes(30))) {
            return BigDecimal.ZERO;
        }
        long lateMinutes = Duration.between(rental.getReturnDatetime(), returnTime).toMinutes();
        long lateHours = (long) Math.ceil(lateMinutes / 60.0);
        BigDecimal hourlyPenalty = rental.getDailyRate()
                .multiply(new BigDecimal("0.15"))
                .setScale(0, RoundingMode.HALF_UP);
        return hourlyPenalty.multiply(BigDecimal.valueOf(lateHours));
    }

    @Transactional
    public void processInspection(InspectionRequest req, Long technicianId) {
        Rental rental = getRentalForInspection(req.getRentalId());
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin kỹ thuật viên."));

        if (req.getInspectionType() == Inspection.InspectionType.HANDOVER) {
            handleHandover(req, rental, technician);
        } else {
            handleReturn(req, rental, technician);
        }
    }

    private void handleHandover(InspectionRequest req, Rental rental, User technician) {
        if (rental.getStatus() != Rental.Status.APPROVED) {
            throw new IllegalArgumentException("Chỉ có thể lập biên bản giao xe cho đơn đã duyệt (APPROVED).");
        }
        if (inspectionRepository.existsByRentalIdAndInspectionType(rental.getId(), Inspection.InspectionType.HANDOVER)) {
            throw new IllegalArgumentException("Đơn thuê này đã có biên bản giao xe trước đó.");
        }

        Inspection inspection = Inspection.builder()
                .rental(rental)
                .technician(technician)
                .inspectionType(Inspection.InspectionType.HANDOVER)
                .fuelLevelPercent(req.getFuelLevelPercent())
                .odometerKm(req.getOdometerKm())
                .exteriorStatus(req.getExteriorStatus().trim())
                .interiorStatus(req.getInteriorStatus().trim())
                .damageNotes(req.getDamageNotes() != null && !req.getDamageNotes().isBlank()
                        ? req.getDamageNotes().trim() : null)
                .extraFee(BigDecimal.ZERO)
                .build();
        inspectionRepository.save(inspection);

        rental.setStatus(Rental.Status.IN_PROGRESS);
        rentalRepository.save(rental);

        Car car = rental.getCar();
        car.setStatus(Car.Status.RENTED);
        carRepository.save(car);

        log.info("Technician [{}] completed HANDOVER for rental [{}], car [{}]",
                technician.getUsername(), rental.getRentalCode(), car.getLicensePlate());

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(rental.getId())
                .action("HANDOVER_CAR")
                .oldValue("APPROVED")
                .newValue("IN_PROGRESS (odometer=" + req.getOdometerKm() + "km, fuel=" + req.getFuelLevelPercent() + "%)")
                .performedBy(technician.getUsername())
                .build());
    }

    private void handleReturn(InspectionRequest req, Rental rental, User technician) {
        if (rental.getStatus() != Rental.Status.IN_PROGRESS) {
            throw new IllegalArgumentException("Chỉ có thể lập biên bản nhận trả xe cho đơn đang thuê (IN_PROGRESS).");
        }
        if (inspectionRepository.existsByRentalIdAndInspectionType(rental.getId(), Inspection.InspectionType.RETURN)) {
            throw new IllegalArgumentException("Đơn thuê này đã được nghiệm thu trả xe trước đó.");
        }

        // Kiểm tra số km trả xe không được nhỏ hơn số km lúc giao xe
        List<Inspection> previous = inspectionRepository.findByRentalIdWithTechnician(rental.getId());
        for (Inspection ins : previous) {
            if (ins.getInspectionType() == Inspection.InspectionType.HANDOVER
                    && req.getOdometerKm() < ins.getOdometerKm()) {
                throw new IllegalArgumentException("Số km lúc nhận trả (" + req.getOdometerKm()
                        + " km) không được nhỏ hơn lúc giao xe (" + ins.getOdometerKm() + " km).");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        BigDecimal lateFee = calculateLateFee(rental, now);
        BigDecimal damageFee = req.getDamageFee() != null ? req.getDamageFee() : BigDecimal.ZERO;
        BigDecimal totalExtraFee = lateFee.add(damageFee);

        Inspection inspection = Inspection.builder()
                .rental(rental)
                .technician(technician)
                .inspectionType(Inspection.InspectionType.RETURN)
                .fuelLevelPercent(req.getFuelLevelPercent())
                .odometerKm(req.getOdometerKm())
                .exteriorStatus(req.getExteriorStatus().trim())
                .interiorStatus(req.getInteriorStatus().trim())
                .damageNotes(req.getDamageNotes() != null && !req.getDamageNotes().isBlank()
                        ? req.getDamageNotes().trim() : null)
                .extraFee(totalExtraFee)
                .build();
        inspectionRepository.save(inspection);

        rental.setActualReturnDatetime(now);
        rental.setPenaltyAmount(totalExtraFee);
        rental.setStatus(Rental.Status.COMPLETED);
        rentalRepository.save(rental);

        // Cập nhật trạng thái xe sau khi nhận lại
        Car car = rental.getCar();
        car.setStatus(req.isRequireMaintenance() ? Car.Status.MAINTENANCE : Car.Status.AVAILABLE);
        carRepository.save(car);

        // Tính phần tiền thuê gốc còn lại (sau khi trừ tiền cọc đã thanh toán)
        List<Payment> existingPayments = paymentRepository.findByRentalIdOrderByCreatedAtAsc(rental.getId());
        BigDecimal paidDeposit = existingPayments.stream()
                .filter(p -> p != null
                        && p.getPaymentType() == Payment.PaymentType.DEPOSIT
                        && p.getStatus() == Payment.Status.PAID)
                .map(p -> p.getAmount() != null ? p.getAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, (total, amount) ->
                    Objects.requireNonNull(total).add(Objects.requireNonNull(amount)));

        BigDecimal remainingBase = rental.getTotalAmount().subtract(paidDeposit).max(BigDecimal.ZERO);
        if (remainingBase.compareTo(BigDecimal.ZERO) > 0) {
            paymentRepository.save(Payment.builder()
                    .rental(rental)
                    .paymentCode(generatePaymentCode())
                    .amount(remainingBase)
                    .paymentMethod(req.getSettlementMethod())
                    .paymentType(Payment.PaymentType.FINAL_SETTLEMENT)
                    .status(Payment.Status.PAID)
                    .paidAt(now)
                    .build());
        }

        if (totalExtraFee.compareTo(BigDecimal.ZERO) > 0) {
            paymentRepository.save(Payment.builder()
                    .rental(rental)
                    .paymentCode(generatePaymentCode())
                    .amount(totalExtraFee)
                    .paymentMethod(req.getSettlementMethod())
                    .paymentType(Payment.PaymentType.PENALTY)
                    .status(Payment.Status.PAID)
                    .paidAt(now)
                    .build());
        }

        log.info("Technician [{}] completed RETURN for rental [{}], extraFee=[{}], carStatus=[{}]",
                technician.getUsername(), rental.getRentalCode(), totalExtraFee, car.getStatus());

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(rental.getId())
                .action("RETURN_CAR")
                .oldValue("IN_PROGRESS")
                .newValue("COMPLETED (penalty=" + totalExtraFee + ", carStatus=" + car.getStatus() + ")")
                .performedBy(technician.getUsername())
                .build());
    }

    private String generatePaymentCode() {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "PAY-" + datePart + "-" + rand;
    }
}