package com.vietcar.rental.repository;

import com.vietcar.rental.entity.Car;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface CarRepository extends JpaRepository<Car, Long> {

    @Query("""
        SELECT c FROM Car c
        WHERE c.isActive = true AND c.deletedAt IS NULL
          AND (:keyword IS NULL OR :keyword = '' OR
               LOWER(c.brand) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(c.model) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
               LOWER(c.licensePlate) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND (:brand IS NULL OR :brand = '' OR c.brand = :brand)
          AND (:seats IS NULL OR c.seats = :seats)
          AND (:transmission IS NULL OR c.transmission = :transmission)
          AND (:fuelType IS NULL OR c.fuelType = :fuelType)
          AND (:status IS NULL OR c.status = :status)
          AND (:minPrice IS NULL OR c.dailyRate >= :minPrice)
          AND (:maxPrice IS NULL OR c.dailyRate <= :maxPrice)
    """)
    Page<Car> searchCars(@Param("keyword") String keyword,
                         @Param("brand") String brand,
                         @Param("seats") Integer seats,
                         @Param("transmission") Car.Transmission transmission,
                         @Param("fuelType") Car.FuelType fuelType,
                         @Param("status") Car.Status status,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         Pageable pageable);

    @Query("SELECT DISTINCT c.brand FROM Car c WHERE c.isActive = true AND c.deletedAt IS NULL ORDER BY c.brand ASC")
    List<String> findAllDistinctBrands();

    boolean existsByLicensePlate(String licensePlate);
    boolean existsByLicensePlateAndIdNot(String licensePlate, Long id);
    long countByStatusAndIsActiveTrueAndDeletedAtIsNull(Car.Status status);
    List<Car> findByIsActiveTrueAndDeletedAtIsNullOrderByLicensePlateAsc();
    long countByIsActiveTrueAndDeletedAtIsNull();
}