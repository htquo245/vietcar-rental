package com.vietcar.rental.repository;

import com.vietcar.rental.entity.Inspection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {

    @Query("SELECT i FROM Inspection i JOIN FETCH i.technician WHERE i.rental.id = :rentalId ORDER BY i.inspectedAt ASC")
    List<Inspection> findByRentalIdWithTechnician(@Param("rentalId") Long rentalId);

    boolean existsByRentalIdAndInspectionType(Long rentalId, Inspection.InspectionType type);
}