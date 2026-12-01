package com.vietcar.rental.repository;

import com.vietcar.rental.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByRentalIdOrderByCreatedAtAsc(Long rentalId);
}