package com.vietcar.rental.repository;

import com.vietcar.rental.entity.Insurance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {

    @Query(value = """
        SELECT i FROM Insurance i
        JOIN FETCH i.car c
        WHERE (:status IS NULL OR i.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(i.policyNumber) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(i.provider) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(c.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """,
        countQuery = """
        SELECT COUNT(i) FROM Insurance i
        WHERE (:status IS NULL OR i.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(i.policyNumber) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(i.provider) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(i.car.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<Insurance> searchInsurances(@Param("status") Insurance.Status status,
                                     @Param("keyword") String keyword,
                                     Pageable pageable);


    // tìm hợp đồng bảo hiểm sắp hết hạn hoặc đã hết hạn
    @Query("""
        SELECT i FROM Insurance i
        JOIN FETCH i.car
        WHERE i.endDate <= :thresholdDate
        ORDER BY i.endDate ASC
    """)
    List<Insurance> findExpiringOrExpiredInsurances(@Param("thresholdDate") LocalDate thresholdDate);                                 
    boolean existsByCarIdAndStatusAndEndDateGreaterThanEqual(Long carId, Insurance.Status status, LocalDate date);
    boolean existsByPolicyNumber(String policyNumber);
    boolean existsByPolicyNumberAndIdNot(String policyNumber, Long id);
}