package com.vietcar.rental.repository;

import com.vietcar.rental.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.roles WHERE (u.username = :login OR u.email = :login) AND u.deletedAt IS NULL")
    Optional<User> findByUsernameOrEmailWithRoles(@Param("login") String login);

    Optional<User> findByUsername(String username);

    @Query("""
                SELECT u FROM User u
                WHERE u.deletedAt IS NULL
                  AND (:keyword IS NULL OR :keyword = '' OR
                       LOWER(u.username) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                       LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                       LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                       u.phone LIKE CONCAT('%', :keyword, '%'))
                  AND (:isActive IS NULL OR u.isActive = :isActive)
            """)
    Page<User> searchUsers(@Param("keyword") String keyword,
            @Param("isActive") Boolean isActive,
            Pageable pageable);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByDriverLicense(String driverLicense);

    long countByIsActiveTrueAndDeletedAtIsNull();

    boolean existsByDriverLicenseAndIdNot(String driverLicense, Long id);
}