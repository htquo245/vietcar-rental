package com.vietcar.rental.controller;

import com.vietcar.rental.entity.AuditLog;
import com.vietcar.rental.entity.Rental;
import com.vietcar.rental.repository.AuditLogRepository;
import com.vietcar.rental.repository.RentalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/export")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ExportController {

    private final RentalRepository rentalRepository;
    private final AuditLogRepository auditLogRepository;

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @GetMapping("/rentals")
    public ResponseEntity<byte[]> exportRentalsCsv(Authentication authentication) {
        List<Rental> rentals = rentalRepository.findAllWithDetailsForExport();

        StringBuilder sb = new StringBuilder();
        // Thêm UTF-8 BOM để Microsoft Excel hiển thị chuẩn tiếng Việt có dấu
        sb.append('\uFEFF');
        sb.append("Ma Don,Khach Hang,So Dien Thoai,Bien So Xe,Dong Xe,Nhan Xe Du Kien,Tra Xe Du Kien,Tra Xe Thuc Te,So Ngay,Tien Thue (VND),Phi Phat Sinh (VND),Tong Cong (VND),Trang Thai,Nhan Vien Duyet\n");

        for (Rental r : rentals) {
            BigDecimal baseAmount = r.getTotalAmount() != null ? r.getTotalAmount() : BigDecimal.ZERO;
            BigDecimal penalty = r.getPenaltyAmount() != null ? r.getPenaltyAmount() : BigDecimal.ZERO;
            BigDecimal grandTotal = baseAmount.add(penalty);

            sb.append(escapeCsv(r.getRentalCode())).append(',')
              .append(escapeCsv(r.getCustomer().getFullName())).append(',')
              .append(escapeCsv(r.getCustomer().getPhone())).append(',')
              .append(escapeCsv(r.getCar().getLicensePlate())).append(',')
              .append(escapeCsv(r.getCar().getBrand() + " " + r.getCar().getModel())).append(',')
              .append(escapeCsv(r.getPickupDatetime() != null ? r.getPickupDatetime().format(DT_FORMAT) : "")).append(',')
              .append(escapeCsv(r.getReturnDatetime() != null ? r.getReturnDatetime().format(DT_FORMAT) : "")).append(',')
              .append(escapeCsv(r.getActualReturnDatetime() != null ? r.getActualReturnDatetime().format(DT_FORMAT) : "Chua tra")).append(',')
              .append(r.getTotalDays()).append(',')
              .append(baseAmount.toPlainString()).append(',')
              .append(penalty.toPlainString()).append(',')
              .append(grandTotal.toPlainString()).append(',')
              .append(escapeCsv(r.getStatus().name())).append(',')
              .append(escapeCsv(r.getStaff() != null ? r.getStaff().getFullName() : "Chua phan cong"))
              .append('\n');
        }

        String adminUsername = authentication.getName();
        log.info("Admin [{}] exported {} rental records to CSV", adminUsername, rentals.size());

        auditLogRepository.save(AuditLog.builder()
                .entityName("Rental")
                .entityId(0L)
                .action("EXPORT_CSV")
                .newValue("Exported " + rentals.size() + " rental records")
                .performedBy(adminUsername)
                .build());

        String filename = "vietcar_rentals_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".csv";
        byte[] csvBytes = sb.toString().getBytes(StandardCharsets.UTF_8);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .contentLength(csvBytes.length)
                .body(csvBytes);
    }

    /**
     * Escapes dấu ngoặc kép và chống lỗi CSV Formula Injection (=, +, -, @) khi mở bằng Excel.
     */
    private String escapeCsv(String value) {
        if (value == null) {
            return "\"\"";
        }
        String sanitized = value.replace("\r", " ").replace("\n", " ").trim();
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                sanitized = "'" + sanitized;
            }
        }
        return "\"" + sanitized.replace("\"", "\"\"") + "\"";
    }
}