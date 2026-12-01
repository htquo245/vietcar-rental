package com.vietcar.rental.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "inspections")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Inspection {

    public enum InspectionType { HANDOVER, RETURN }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rental_id", nullable = false)
    private Rental rental;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "technician_id", nullable = false)
    private User technician;

    @Enumerated(EnumType.STRING)
    @Column(name = "inspection_type", nullable = false, columnDefinition = "ENUM('HANDOVER', 'RETURN')")
    private InspectionType inspectionType;

    @Column(name = "fuel_level_percent", nullable = false)
    private Integer fuelLevelPercent;

    @Column(name = "odometer_km", nullable = false)
    private Integer odometerKm;

    @Column(name = "exterior_status", nullable = false, length = 255)
    private String exteriorStatus;

    @Column(name = "interior_status", nullable = false, length = 255)
    private String interiorStatus;

    @Column(name = "damage_notes", columnDefinition = "TEXT")
    private String damageNotes;

    @Column(name = "extra_fee", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal extraFee = BigDecimal.ZERO;

    @CreationTimestamp
    @Column(name = "inspected_at", nullable = false, updatable = false)
    private LocalDateTime inspectedAt;
}