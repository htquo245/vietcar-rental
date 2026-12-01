package com.vietcar.rental.service;

import com.vietcar.rental.dto.BookingRequest;
import com.vietcar.rental.entity.*;
import com.vietcar.rental.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class RentalService {

    private final RentalRepository rentalRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final InsuranceRepository insuranceRepository;
    private final PaymentRepository paymentRepository;
    private final InspectionRepository inspectionRepository;
    private final AuditLogRepository auditLogRepository;

    @Transactional
    public Rental createBooking(BookingRequest req, Long customerId) {
        if (!req.getReturnDatetime().isAfter(req.getPickupDatetime())) {
            throw new IllegalArgumentException("Thời gian trả xe phải sau thời gian nhận xe.");
        }

        long minutes = Duration.between(req.getPickupDatetime(), req.getReturnDatetime()).toMinutes();
        if (minutes < 60) {
            throw new IllegalArgumentException("Thời gian thuê xe tối thiểu là 1 giờ.");
        }

        Car car = carRepository.findById(req.getCarId())
                .filter(c -> Boolean.TRUE.equals(c.getIsActive()) && c.getDeletedAt() == null)
                .orElseThrow(() -> new IllegalArgumentException("Xe không tồn tại hoặc đã ngừng hoạt động."));

        if (car.getStatus() == Car.Status.MAINTENANCE) {
            throw new IllegalArgumentException("Xe hiện đang bảo trì kỹ thuật, không thể đặt thuê.");
        }

        // Kiểm tra bảo hiểm xe còn hiệu lực đến ngày trả xe
        boolean hasValidInsurance = insuranceRepository.existsByCarIdAndStatusAndEndDateGreaterThanEqual(
                car.getId(), Insurance.Status.ACTIVE, req.getReturnDatetime().toLocalDate());
        if (!hasValidInsurance) {
            throw new IllegalArgumentException("Xe này hiện chưa gia hạn bảo hiểm cho khoảng thời gian bạn chọn.");
        }

        // Chống trùng lịch đặt xe (Double-Booking Prevention)
        long overlapping = rentalRepository.countOverlappingRentals(
                car.getId(), req.getPickupDatetime(), req.getReturnDatetime());
        if (overlapping > 0) {
            throw new IllegalArgumentException("Xe đã có lịch đặt trong khung giờ này. Vui lòng chọn khung giờ hoặc xe khác.");
        }

        User customer = userRepository.findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin khách hàng."));

        // Tính số ngày thuê (làm tròn lên theo mỗi block 24 giờ, tối thiểu 1 ngày)
        int totalDays = (int) Math.max(1, Math.ceil(minutes / (24.0 * 60.0)));
        BigDecimal totalAmount = car.getDailyRate().multiply(BigDecimal.valueOf(totalDays));
        String rentalCode = generateCode("RNT");

        Rental rental = Rental.builder()
                .rentalCode(rentalCode)
                .customer(customer)
                .car(car)
                .pickupDatetime(req.getPickupDatetime())
                .returnDatetime(req.getReturnDatetime())
                .totalDays(totalDays)
                .dailyRate(car.getDailyRate())
                .totalAmount(totalAmount)
                .penaltyAmount(BigDecimal.ZERO)
                .status(Rental.Status.PENDING)
                .notes(req.getNotes() != null ? req.getNotes().trim() : null)
                .build();

        Rental savedRental = rentalRepository.save(rental);

        // Tạo phiếu đặt cọc 30% tổng giá trị đơn thuê
        BigDecimal depositAmount = totalAmount.multiply(new BigDecimal("0.30"))
                .setScale(0, RoundingMode.HALF_UP);

        paymentRepository.save(Payment.builder()
                .rental(savedRental)
                .paymentCode(generateCode("PAY"))
                .amount(depositAmount)
                .paymentMethod(req.getPaymentMethod())
                .paymentType(Payment.PaymentType.DEPOSIT)
                .status(Payment.Status.PENDING)
                .build());

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(savedRental.getId())
                .action("CREATE_BOOKING")
                .newValue("code=" + rentalCode + ", car=" + car.getLicensePlate() + ", days=" + totalDays)
                .performedBy(customer.getUsername())
                .build());

        return savedRental;
    }

    public Page<Rental> getCustomerRentals(Long customerId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return rentalRepository.findByCustomerId(customerId, pageable);
    }

    public Rental getRentalDetailForCustomer(Long rentalId, Long customerId) {
        Rental rental = rentalRepository.findByIdWithDetails(rentalId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn thuê xe."));

        if (!rental.getCustomer().getId().equals(customerId)) {
            throw new SecurityException("Bạn không có quyền xem đơn thuê xe này.");
        }
        return rental;
    }

    public List<Payment> getRentalPayments(Long rentalId) {
        return paymentRepository.findByRentalIdOrderByCreatedAtAsc(rentalId);
    }

    public List<Inspection> getRentalInspections(Long rentalId) {
        return inspectionRepository.findByRentalIdWithTechnician(rentalId);
    }

    @Transactional
    public void cancelRentalByCustomer(Long rentalId, Long customerId) {
        Rental rental = getRentalDetailForCustomer(rentalId, customerId);

        if (rental.getStatus() != Rental.Status.PENDING && rental.getStatus() != Rental.Status.APPROVED) {
            throw new IllegalArgumentException("Chỉ có thể hủy đơn khi đang ở trạng thái Chờ duyệt (PENDING) hoặc Đã duyệt (APPROVED).");
        }

        String oldStatus = rental.getStatus().name();
        rental.setStatus(Rental.Status.CANCELLED);
        rentalRepository.save(rental);

        // Nếu đơn đã được duyệt giữ xe thì trả trạng thái xe về AVAILABLE
        Car car = rental.getCar();
        if (car.getStatus() == Car.Status.RESERVED) {
            car.setStatus(Car.Status.AVAILABLE);
            carRepository.save(car);
        }

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(rental.getId())
                .action("CUSTOMER_CANCEL")
                .oldValue(oldStatus)
                .newValue("CANCELLED")
                .performedBy(rental.getCustomer().getUsername())
                .build());
    }

    private String generateCode(String prefix) {
        String datePart = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int rand = ThreadLocalRandom.current().nextInt(1000, 9999);
        return prefix + "-" + datePart + "-" + rand;
    }
}