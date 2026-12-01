package com.vietcar.rental.repository;

import com.vietcar.rental.entity.MaintenanceLog;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaintenanceLogRepository extends JpaRepository<MaintenanceLog, Long> {

    @Query(value = """
        SELECT m FROM MaintenanceLog m
        JOIN FETCH m.car c
        JOIN FETCH m.technician
        WHERE (:status IS NULL OR m.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(c.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(c.brand) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """,
        countQuery = """
        SELECT COUNT(m) FROM MaintenanceLog m
        WHERE (:status IS NULL OR m.status = :status)
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(m.car.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(m.car.brand) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<MaintenanceLog> searchLogs(@Param("status") MaintenanceLog.Status status,
                                    @Param("keyword") String keyword,
                                    Pageable pageable);
    @Query("""
        SELECT COUNT(m) FROM MaintenanceLog m
        WHERE m.car.id = :carId
          AND m.status IN ('SCHEDULED', 'IN_PROGRESS')
          AND (:excludeId IS NULL OR m.id <> :excludeId)
    """)
    long countActiveMaintenanceForCar(@Param("carId") Long carId,
                                    @Param("excludeId") Long excludeId);
    
  
    @Query("""
        SELECT m FROM MaintenanceLog m
        JOIN FETCH m.car
        WHERE m.status = 'COMPLETED'
          AND m.nextServiceDate IS NOT NULL
          AND m.nextServiceDate <= :thresholdDate
        ORDER BY m.nextServiceDate ASC
    """)
    List<MaintenanceLog> findUpcomingMaintenanceReminders(@Param("thresholdDate") LocalDate thresholdDate);
}