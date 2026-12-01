package com.vietcar.rental.service;

import com.vietcar.rental.entity.*;
import com.vietcar.rental.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StaffRentalService {

    private final RentalRepository rentalRepository;
    private final CarRepository carRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;
    private final AuditLogRepository auditLogRepository;

    public Page<Rental> searchRentals(Rental.Status status, String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return rentalRepository.searchRentals(status, keyword, pageable);
    }

    public Rental getRentalById(Long id) {
        return rentalRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn thuê xe với ID: " + id));
    }

    @Transactional
    public void approveRental(Long rentalId, Long staffId) {
        Rental rental = getRentalById(rentalId);

        if (rental.getStatus() != Rental.Status.PENDING) {
            throw new IllegalArgumentException("Chỉ có thể duyệt đơn đang ở trạng thái Chờ duyệt (PENDING).");
        }

        Car car = rental.getCar();
        if (car.getStatus() == Car.Status.MAINTENANCE) {
            throw new IllegalArgumentException("Xe đang bảo trì kỹ thuật, không thể duyệt đơn.");
        }

        // Chống duyệt trùng 2 đơn cùng khung giờ cho 1 xe
        long conflicts = rentalRepository.countConflictingApprovedRentals(
                car.getId(), rental.getId(), rental.getPickupDatetime(), rental.getReturnDatetime());
        if (conflicts > 0) {
            throw new IllegalArgumentException("Xe đã được duyệt cho một đơn khác trùng khung giờ này.");
        }

        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin nhân viên."));

        rental.setStatus(Rental.Status.APPROVED);
        rental.setStaff(staff);
        rentalRepository.save(rental);

        if (car.getStatus() == Car.Status.AVAILABLE) {
            car.setStatus(Car.Status.RESERVED);
            carRepository.save(car);
        }

        // Xác nhận thanh toán tiền cọc 30%
        List<Payment> payments = paymentRepository.findByRentalIdOrderByCreatedAtAsc(rentalId);
        for (Payment p : payments) {
            if (p.getPaymentType() == Payment.PaymentType.DEPOSIT && p.getStatus() == Payment.Status.PENDING) {
                p.setStatus(Payment.Status.PAID);
                p.setPaidAt(LocalDateTime.now());
                paymentRepository.save(p);
            }
        }

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(rental.getId())
                .action("APPROVE_RENTAL")
                .oldValue("PENDING")
                .newValue("APPROVED (staff=" + staff.getUsername() + ")")
                .performedBy(staff.getUsername())
                .build());
    }

    @Transactional
    public void rejectRental(Long rentalId, Long staffId, String reason) {
        Rental rental = getRentalById(rentalId);

        if (rental.getStatus() != Rental.Status.PENDING) {
            throw new IllegalArgumentException("Chỉ có thể từ chối đơn đang ở trạng thái Chờ duyệt (PENDING).");
        }

        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin nhân viên."));

        rental.setStatus(Rental.Status.REJECTED);
        rental.setStaff(staff);
        if (reason != null && !reason.isBlank()) {
            String existingNote = rental.getNotes() != null ? rental.getNotes() + " | " : "";
            rental.setNotes(existingNote + "Lý do từ chối: " + reason.trim());
        }
        rentalRepository.save(rental);

        // Hoàn/hủy phiếu đặt cọc đang chờ
        List<Payment> payments = paymentRepository.findByRentalIdOrderByCreatedAtAsc(rentalId);
        for (Payment p : payments) {
            if (p.getStatus() == Payment.Status.PENDING) {
                p.setStatus(Payment.Status.REFUNDED);
                paymentRepository.save(p);
            }
        }

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(rental.getId())
                .action("REJECT_RENTAL")
                .oldValue("PENDING")
                .newValue("REJECTED (reason=" + reason + ")")
                .performedBy(staff.getUsername())
                .build());
    }
}