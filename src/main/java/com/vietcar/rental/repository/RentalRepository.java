package com.vietcar.rental.repository;

import com.vietcar.rental.entity.Rental;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RentalRepository extends JpaRepository<Rental, Long> {

    // Kiểm tra trùng khoảng thời gian đặt xe
    @Query("""
        SELECT COUNT(r) FROM Rental r
        WHERE r.car.id = :carId
          AND r.status IN ('PENDING', 'APPROVED', 'IN_PROGRESS')
          AND r.pickupDatetime < :returnDatetime
          AND r.returnDatetime > :pickupDatetime
    """)
    long countOverlappingRentals(@Param("carId") Long carId,
                                 @Param("pickupDatetime") LocalDateTime pickupDatetime,
                                 @Param("returnDatetime") LocalDateTime returnDatetime);

    @Query("""
        SELECT r FROM Rental r
        JOIN FETCH r.customer
        JOIN FETCH r.car
        LEFT JOIN FETCH r.staff
        WHERE r.id = :id
    """)
    Optional<Rental> findByIdWithDetails(@Param("id") Long id);

    @Query(value = """
        SELECT r FROM Rental r
        JOIN FETCH r.customer
        JOIN FETCH r.car
        LEFT JOIN FETCH r.staff
        WHERE (:status IS NULL OR r.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(r.rentalCode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(r.customer.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(r.car.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """,
        countQuery = """
        SELECT COUNT(r) FROM Rental r
        WHERE (:status IS NULL OR r.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(r.rentalCode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(r.customer.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(r.car.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<Rental> searchRentals(@Param("status") Rental.Status status,
                               @Param("keyword") String keyword,
                               Pageable pageable);

    @Query(value = """
        SELECT r FROM Rental r
        JOIN FETCH r.car
        WHERE r.customer.id = :customerId
        """,
        countQuery = "SELECT COUNT(r) FROM Rental r WHERE r.customer.id = :customerId")
    Page<Rental> findByCustomerId(@Param("customerId") Long customerId, Pageable pageable);

    @Query("SELECT r FROM Rental r JOIN FETCH r.customer JOIN FETCH r.car WHERE r.status IN :statuses ORDER BY r.pickupDatetime ASC")
    List<Rental> findByStatusInWithDetails(@Param("statuses") List<Rental.Status> statuses);

    long countByStatus(Rental.Status status);

    @Query("SELECT COALESCE(SUM(r.totalAmount + r.penaltyAmount), 0) FROM Rental r WHERE r.status = 'COMPLETED'")
    BigDecimal calculateTotalCompletedRevenue();
    // kiểm tra trùng lịch khi duyệt đơn
    @Query("""
        SELECT COUNT(r) FROM Rental r
        WHERE r.car.id = :carId
          AND r.id <> :excludeRentalId
          AND r.status IN ('APPROVED', 'IN_PROGRESS')
          AND r.pickupDatetime < :returnDatetime
          AND r.returnDatetime > :pickupDatetime
    """)
    long countConflictingApprovedRentals(@Param("carId") Long carId,
                                         @Param("excludeRentalId") Long excludeRentalId,
                                         @Param("pickupDatetime") LocalDateTime pickupDatetime,
                                         @Param("returnDatetime") LocalDateTime returnDatetime);
    // thống kê doanh thu theo tháng cho 6 tháng gần nhất                                    
    @Query(value = """
        SELECT DATE_FORMAT(actual_return_datetime, '%Y-%m') AS month_label,
               COALESCE(SUM(total_amount + penalty_amount), 0) AS revenue
        FROM rentals
        WHERE status = 'COMPLETED' AND actual_return_datetime IS NOT NULL
        GROUP BY DATE_FORMAT(actual_return_datetime, '%Y-%m')
        ORDER BY month_label ASC
        LIMIT 6
    """, nativeQuery = true)
    List<Object[]> findMonthlyCompletedRevenue();  
    // truy vấn đầy đủ thông tin khách hàng, xe, nhân viên cho việc xuất file excel
    @Query("""
        SELECT r FROM Rental r
        JOIN FETCH r.customer
        JOIN FETCH r.car
        LEFT JOIN FETCH r.staff
        ORDER BY r.createdAt DESC
    """)
    List<Rental> findAllWithDetailsForExport();                                  
}