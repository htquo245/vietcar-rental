DROP DATABASE IF EXISTS car_renting_db;
CREATE DATABASE car_renting_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE car_renting_db;

-- 1. Bảng Roles (4 vai trò: ROLE_ADMIN, ROLE_STAFF, ROLE_TECHNICIAN, ROLE_CUSTOMER)
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB;

-- 2. Bảng Users (Tài khoản người dùng)
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    driver_license VARCHAR(50) UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL,
    INDEX idx_users_email (email),
    INDEX idx_users_active (is_active)
) ENGINE=InnoDB;

-- Bảng trung gian Many-to-Many: User - Role
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 3. Bảng Cars (Danh sách xe cho thuê)
CREATE TABLE cars (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    license_plate VARCHAR(20) NOT NULL UNIQUE,
    brand VARCHAR(50) NOT NULL,
    model VARCHAR(50) NOT NULL,
    manufacture_year INT NOT NULL,
    color VARCHAR(30) NOT NULL,
    seats INT NOT NULL,
    transmission ENUM('AUTOMATIC', 'MANUAL') NOT NULL,
    fuel_type ENUM('GASOLINE', 'DIESEL', 'ELECTRIC', 'HYBRID') NOT NULL,
    daily_rate DECIMAL(12, 2) NOT NULL,
    status ENUM('AVAILABLE', 'RESERVED', 'RENTED', 'MAINTENANCE') NOT NULL DEFAULT 'AVAILABLE',
    features VARCHAR(255),
    image_url VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted_at TIMESTAMP NULL,
    INDEX idx_cars_search (status, brand, seats, transmission, daily_rate)
) ENGINE=InnoDB;

-- 4. Bảng Insurances (Bảo hiểm xe)
CREATE TABLE insurances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    car_id BIGINT NOT NULL,
    provider VARCHAR(100) NOT NULL,
    policy_number VARCHAR(50) NOT NULL UNIQUE,
    coverage_type ENUM('TNDS_BAT_BUOC', 'VAT_CHAT_TOAN_DIEN') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    premium_amount DECIMAL(12, 2) NOT NULL,
    status ENUM('ACTIVE', 'EXPIRED', 'PENDING_RENEWAL') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ins_car FOREIGN KEY (car_id) REFERENCES cars(id) ON DELETE CASCADE,
    INDEX idx_ins_car_end (car_id, end_date)
) ENGINE=InnoDB;

-- 5. Bảng Rentals (Đơn đặt thuê xe)
CREATE TABLE rentals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rental_code VARCHAR(30) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    car_id BIGINT NOT NULL,
    staff_id BIGINT NULL,
    pickup_datetime DATETIME NOT NULL,
    return_datetime DATETIME NOT NULL,
    actual_return_datetime DATETIME NULL,
    total_days INT NOT NULL,
    daily_rate DECIMAL(12, 2) NOT NULL,
    total_amount DECIMAL(12, 2) NOT NULL,
    penalty_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    status ENUM('PENDING', 'APPROVED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_rent_customer FOREIGN KEY (customer_id) REFERENCES users(id),
    CONSTRAINT fk_rent_car FOREIGN KEY (car_id) REFERENCES cars(id),
    CONSTRAINT fk_rent_staff FOREIGN KEY (staff_id) REFERENCES users(id),
    INDEX idx_rentals_car_dates (car_id, status, pickup_datetime, return_datetime),
    INDEX idx_rentals_customer (customer_id, status)
) ENGINE=InnoDB;

-- 6. Bảng Inspections (Biên bản Technician kiểm tra lúc giao & nhận xe)
CREATE TABLE inspections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rental_id BIGINT NOT NULL,
    technician_id BIGINT NOT NULL,
    inspection_type ENUM('HANDOVER', 'RETURN') NOT NULL,
    fuel_level_percent INT NOT NULL,
    odometer_km INT NOT NULL,
    exterior_status VARCHAR(255) NOT NULL,
    interior_status VARCHAR(255) NOT NULL,
    damage_notes TEXT,
    extra_fee DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    inspected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_insp_rental FOREIGN KEY (rental_id) REFERENCES rentals(id),
    CONSTRAINT fk_insp_tech FOREIGN KEY (technician_id) REFERENCES users(id),
    INDEX idx_insp_rental (rental_id)
) ENGINE=InnoDB;

-- 7. Bảng Maintenance Logs (Nhật ký bảo trì / sửa chữa xe)
CREATE TABLE maintenance_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    car_id BIGINT NOT NULL,
    technician_id BIGINT NOT NULL,
    maintenance_type ENUM('ROUTINE', 'REPAIR', 'TIRE_CHANGE', 'INSPECTION_CERT') NOT NULL,
    description TEXT NOT NULL,
    cost DECIMAL(12, 2) NOT NULL DEFAULT 0.00,
    service_date DATE NOT NULL,
    next_service_date DATE NULL,
    status ENUM('SCHEDULED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'SCHEDULED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_maint_car FOREIGN KEY (car_id) REFERENCES cars(id),
    CONSTRAINT fk_maint_tech FOREIGN KEY (technician_id) REFERENCES users(id),
    INDEX idx_maint_car (car_id, status)
) ENGINE=InnoDB;

-- 8. Bảng Payments (Thanh toán cọc, tất toán, tiền phạt)
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    rental_id BIGINT NOT NULL,
    payment_code VARCHAR(50) NOT NULL UNIQUE,
    amount DECIMAL(12, 2) NOT NULL,
    payment_method ENUM('CASH', 'BANK_TRANSFER', 'VNPAY') NOT NULL,
    payment_type ENUM('DEPOSIT', 'FINAL_SETTLEMENT', 'PENALTY') NOT NULL,
    status ENUM('PENDING', 'PAID', 'REFUNDED') NOT NULL DEFAULT 'PENDING',
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_pay_rental FOREIGN KEY (rental_id) REFERENCES rentals(id),
    INDEX idx_pay_rental (rental_id)
) ENGINE=InnoDB;

-- 9. Bảng Audit Logs (Lưu vết thay đổi dữ liệu)
CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    entity_name VARCHAR(50) NOT NULL,
    entity_id BIGINT NOT NULL,
    action VARCHAR(30) NOT NULL,
    old_value TEXT,
    new_value TEXT,
    performed_by VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_entity (entity_name, entity_id)
) ENGINE=InnoDB;
USE car_renting_db;

-- 1. Roles (4 dòng)
INSERT INTO roles (id, name, description) VALUES
(1, 'ROLE_ADMIN', 'Quản trị viên toàn hệ thống'),
(2, 'ROLE_STAFF', 'Nhân viên duyệt đơn thuê xe và quản lý hợp đồng'),
(3, 'ROLE_TECHNICIAN', 'Kỹ thuật viên kiểm tra giao/nhận xe và bảo trì'),
(4, 'ROLE_CUSTOMER', 'Khách hàng đặt thuê xe');

-- 2. Users (12 dòng - password tất cả là: password)
INSERT INTO users (id, username, email, password_hash, full_name, phone, driver_license, is_active) VALUES
(1, 'admin', 'admin@vietcar.vn', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Nguyễn Quản Trị', '0901000001', NULL, TRUE),
(2, 'staff_minh', 'minh.tran@vietcar.vn', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Trần Hoàng Minh', '0901000002', NULL, TRUE),
(3, 'staff_lan', 'lan.le@vietcar.vn', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Lê Thị Ngọc Lan', '0901000003', NULL, TRUE),
(4, 'tech_hung', 'hung.pham@vietcar.vn', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Phạm Văn Hùng', '0901000004', '790123456001', TRUE),
(5, 'tech_tuan', 'tuan.vo@vietcar.vn', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Võ Anh Tuấn', '0901000005', '790123456002', TRUE),
(6, 'khach_an', 'an.nguyen@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Nguyễn Thành An', '0912345601', '790198001122', TRUE),
(7, 'khach_binh', 'binh.do@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Đỗ Thanh Bình', '0912345602', '790198002233', TRUE),
(8, 'khach_chau', 'chau.bui@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Bùi Minh Châu', '0912345603', '010199003344', TRUE),
(9, 'khach_dung', 'dung.hoang@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Hoàng Tiến Dũng', '0912345604', '430197004455', TRUE),
(10, 'khach_em', 'em.huynh@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Huỳnh Mỹ Duyên', '0912345605', '790200005566', TRUE),
(11, 'khach_giang', 'giang.dang@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Đặng Trường Giang', '0912345606', '790195006677', TRUE),
(12, 'khach_ha', 'ha.ngo@gmail.com', '$2a$10$slYQmyNdGzTn7ZLBXBChFOC9f6kFjAqPhccnP6DxlWXx2lPk1C3G6', 'Ngô Thu Hà', '0912345607', '010196007788', TRUE);

-- User Roles (12 dòng)
INSERT INTO user_roles (user_id, role_id) VALUES
(1, 1), (2, 2), (3, 2), (4, 3), (5, 3),
(6, 4), (7, 4), (8, 4), (9, 4), (10, 4), (11, 4), (12, 4);

-- 3. Cars (25 dòng xe thị trường Việt Nam)
INSERT INTO `cars` VALUES (1,'51H-123.45','Toyota','Vios G',2023,'Trắng',5,'AUTOMATIC','GASOLINE',700000.00,'RESERVED','Camera lùi, Apple CarPlay, Cảm biến áp suất lốp','/images/cars/f0399033-e789-4b67-a0f2-a2e62f797ad1.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(2,'51K-234.56','Hyundai','Accent AT',2023,'Bạc',5,'AUTOMATIC','GASOLINE',680000.00,'AVAILABLE','Cửa sổ trời, Camera lùi, Cruise Control','/images/cars/cf1fcf82-d32d-4255-8c88-8699475d165a.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(3,'51H-345.67','Honda','City RS',2024,'Đỏ',5,'AUTOMATIC','GASOLINE',750000.00,'AVAILABLE','Honda Sensing, Camera lùi, Apple CarPlay','/images/cars/17f4f32c-3bf0-409f-9a5d-c9a6ec8b6fac.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(4,'51G-456.78','Kia','Morning MT',2022,'Xanh',4,'MANUAL','GASOLINE',450000.00,'AVAILABLE','Bluetooth, Camera lùi, Tiết kiệm nhiên liệu','/images/cars/1258d33b-3148-4271-b619-4b3ea24eeff1.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(5,'51K-567.89','VinFast','VF 5 Plus',2024,'Cam Trắng',5,'AUTOMATIC','ELECTRIC',650000.00,'AVAILABLE','Trợ lý ảo ViVi, Camera lùi, Sạc nhanh DC','/images/cars/fec0aea6-f927-46ef-abb1-35cf809a2bd7.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(6,'51K-678.90','VinFast','VF 8 Eco',2024,'Xanh Rêu',5,'AUTOMATIC','ELECTRIC',1200000.00,'AVAILABLE','Camera 360, ADAS, Cửa sổ trời toàn cảnh','/images/cars/7319a0b0-76fe-4204-b28e-3ed4b831d2ca.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(7,'51H-789.01','Mazda','CX-5 Premium',2023,'Đỏ Pha Lê',5,'AUTOMATIC','GASOLINE',1100000.00,'RESERVED','Camera 360, Loa Bose, Cốp điện, HUD','/images/cars/bfd52311-8ece-41f7-8d3c-1165cbecbbd0.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(8,'51K-890.12','Hyundai','Tucson Turbo',2023,'Đen',5,'AUTOMATIC','GASOLINE',1150000.00,'AVAILABLE','Camera 360, Cửa sổ trời Panorama, Sưởi ghế','/images/cars/773eb5e8-e1de-4890-85cd-5fdd712d68b3.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(9,'51H-901.23','Mitsubishi','Xpander Cross',2023,'Cam Đen',7,'AUTOMATIC','GASOLINE',850000.00,'RENTED','Camera 360, Gầm cao, Apple CarPlay','/images/cars/eb15512a-9b48-433a-8711-345af2c3c5dd.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(10,'51K-112.23','Toyota','Veloz Cross',2024,'Trắng Ngọc Trai',7,'AUTOMATIC','GASOLINE',880000.00,'AVAILABLE','Toyota Safety Sense, Camera 360, Sạc không dây','/images/cars/b436ec78-d5a0-4def-acce-7af5b265a887.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(11,'51G-223.34','Toyota','Innova E',2021,'Bạc',7,'MANUAL','GASOLINE',800000.00,'MAINTENANCE','Điều hòa 2 dàn lạnh, Cảm biến lùi','/images/cars/d9ae898f-4982-490f-b6d9-737038b20ff0.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(12,'51K-334.45','Kia','Carnival Signature',2024,'Trắng',7,'AUTOMATIC','DIESEL',1800000.00,'AVAILABLE','Ghế thương gia, Cửa lùa điện, Camera 360, Loa Bose','/images/cars/345e78ce-e1df-4be3-97c8-79f47caf1734.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(13,'51H-445.56','Ford','Everest Titanium',2023,'Đen',7,'AUTOMATIC','DIESEL',1500000.00,'AVAILABLE','Camera 360, Cửa sổ trời toàn cảnh, Hỗ trợ đỗ xe tự động','/images/cars/1f8c2ecf-9bd8-41a8-a7d3-451a7692eeb4.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(14,'51K-556.67','Toyota','Fortuner Legender',2023,'Trắng',7,'AUTOMATIC','DIESEL',1450000.00,'AVAILABLE','Camera 360, Cốp điện đá chân, Loa JBL','/images/cars/2b54246a-6cdd-4846-939c-c11133b1dc26.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(15,'51H-667.78','Mazda','Mazda 3 Luxury',2023,'Xám Xanh',5,'AUTOMATIC','GASOLINE',820000.00,'AVAILABLE','HUD kính lái, Cảm biến lùi, Cruise Control','/images/cars/488ed99c-9f95-4b0d-8d88-dc281ab042d8.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(16,'51K-778.89','Kia','K3 Premium',2023,'Trắng',5,'AUTOMATIC','GASOLINE',800000.00,'AVAILABLE','Cửa sổ trời, Sạc không dây, Làm mát ghế','/images/cars/fce85fd0-ae86-4b1f-8b61-783e3c95dcc9.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(17,'51H-889.90','Honda','CR-V L Sensing',2024,'Titan',7,'AUTOMATIC','HYBRID',1350000.00,'AVAILABLE','Honda Sensing, Camera 360, Cốp điện, Cửa sổ trời','/images/cars/80542a80-4516-400c-a627-c93984641382.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(18,'51K-990.01','Toyota','Camry 2.5Q',2023,'Đen',5,'AUTOMATIC','HYBRID',1600000.00,'AVAILABLE','Loa JBL, Rèm che nắng điện, Camera 360, HUD','/images/cars/73bfd42a-5594-4401-aa43-f6f072e3ea74.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(19,'51H-102.03','Mercedes-Benz','C300 AMG',2023,'Trắng',5,'AUTOMATIC','GASOLINE',2800000.00,'AVAILABLE','Đèn Digital Light, Loa Burmester, Camera 360','/images/cars/13e59d39-e4c7-4acf-b955-dd3b6b26b1f0.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(20,'51K-203.04','VinFast','VF 9 Plus',2024,'Đen',7,'AUTOMATIC','ELECTRIC',2200000.00,'AVAILABLE','Ghế cơ trưởng massage, Trần kính toàn cảnh, ADAS','/images/cars/33f299ef-5a0b-4793-b3b4-56ee945e7018.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(21,'51G-304.05','Hyundai','Grand i10 MT',2022,'Trắng',4,'MANUAL','GASOLINE',480000.00,'AVAILABLE','Màn hình giải trí 8 inch, Camera lùi','/images/cars/ab6742eb-118a-443d-acfe-31a6655129d1.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(22,'51H-405.06','Ford','Territory Titanium',2023,'Trắng',5,'AUTOMATIC','GASOLINE',1050000.00,'MAINTENANCE','Camera 360, Cửa sổ trời Panorama, Lọc không khí','/images/cars/ba30a75d-ca61-42b2-8da3-edda57b0fae6.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(23,'51K-506.07','Mitsubishi','Outlander CVT',2023,'Nâu',7,'AUTOMATIC','GASOLINE',1000000.00,'AVAILABLE','Cảnh báo điểm mù, Cốp điện, Cảm biến lùi','/images/cars/6e6e209a-e824-4a5e-80db-55463621f408.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(24,'51H-607.08','Kia','Seltos Premium',2023,'Cam',5,'AUTOMATIC','GASOLINE',850000.00,'AVAILABLE','Làm mát ghế, Cửa sổ trời, Camera lùi','/images/cars/14e3d1ed-b0e9-4459-8658-933658dacb37.jpg',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL),(25,'51K-708.09','Hyundai','SantaFe Cao Cấp',2024,'Xanh Nước Biển',7,'AUTOMATIC','DIESEL',1480000.00,'AVAILABLE','Camera 360, Loa Harman Kardon, Cửa sổ trời toàn cảnh','/images/cars/2a0c13d4-db9d-4318-8847-0f0b271a3640.png',1,'2026-11-29 01:56:15','2026-12-01 10:09:15',NULL);

-- 4. Insurances (25 dòng)
INSERT INTO insurances (car_id, provider, policy_number, coverage_type, start_date, end_date, premium_amount, status) VALUES
(1, 'Bảo Việt', 'BV-2026-001', 'VAT_CHAT_TOAN_DIEN', '2026-01-01', '2027-01-01', 9500000, 'ACTIVE'),
(2, 'PVI Insurance', 'PVI-2026-002', 'VAT_CHAT_TOAN_DIEN', '2026-01-15', '2027-01-15', 9200000, 'ACTIVE'),
(3, 'Bảo Việt', 'BV-2026-003', 'VAT_CHAT_TOAN_DIEN', '2026-02-01', '2027-02-01', 10500000, 'ACTIVE'),
(4, 'MIC Quân Đội', 'MIC-2026-004', 'TNDS_BAT_BUOC', '2026-01-10', '2027-01-10', 850000, 'ACTIVE'),
(5, 'PTI Bưu Điện', 'PTI-2026-005', 'VAT_CHAT_TOAN_DIEN', '2026-03-01', '2027-03-01', 8800000, 'ACTIVE'),
(6, 'Bảo Việt', 'BV-2026-006', 'VAT_CHAT_TOAN_DIEN', '2026-03-01', '2027-03-01', 16500000, 'ACTIVE'),
(7, 'Liberty Insurance', 'LIB-2026-007', 'VAT_CHAT_TOAN_DIEN', '2026-02-15', '2027-02-15', 14200000, 'ACTIVE'),
(8, 'PVI Insurance', 'PVI-2026-008', 'VAT_CHAT_TOAN_DIEN', '2026-04-01', '2027-04-01', 14800000, 'ACTIVE'),
(9, 'MIC Quân Đội', 'MIC-2026-009', 'VAT_CHAT_TOAN_DIEN', '2026-01-20', '2027-01-20', 11000000, 'ACTIVE'),
(10, 'Bảo Việt', 'BV-2026-010', 'VAT_CHAT_TOAN_DIEN', '2026-05-01', '2027-05-01', 11500000, 'ACTIVE'),
(11, 'PTI Bưu Điện', 'PTI-2025-011', 'TNDS_BAT_BUOC', '2025-11-01', '2026-11-01', 950000, 'EXPIRED'),
(12, 'Liberty Insurance', 'LIB-2026-012', 'VAT_CHAT_TOAN_DIEN', '2026-04-10', '2027-04-10', 22000000, 'ACTIVE'),
(13, 'Bảo Việt', 'BV-2026-013', 'VAT_CHAT_TOAN_DIEN', '2026-03-15', '2027-03-15', 19500000, 'ACTIVE'),
(14, 'PVI Insurance', 'PVI-2026-014', 'VAT_CHAT_TOAN_DIEN', '2026-02-20', '2027-02-20', 18800000, 'ACTIVE'),
(15, 'MIC Quân Đội', 'MIC-2026-015', 'VAT_CHAT_TOAN_DIEN', '2026-06-01', '2027-06-01', 10800000, 'ACTIVE'),
(16, 'PTI Bưu Điện', 'PTI-2026-016', 'VAT_CHAT_TOAN_DIEN', '2026-05-15', '2027-05-15', 10500000, 'ACTIVE'),
(17, 'Bảo Việt', 'BV-2026-017', 'VAT_CHAT_TOAN_DIEN', '2026-06-10', '2027-06-10', 17500000, 'ACTIVE'),
(18, 'Liberty Insurance', 'LIB-2026-018', 'VAT_CHAT_TOAN_DIEN', '2026-07-01', '2027-07-01', 21000000, 'ACTIVE'),
(19, 'Liberty Insurance', 'LIB-2026-019', 'VAT_CHAT_TOAN_DIEN', '2026-07-15', '2027-07-15', 35000000, 'ACTIVE'),
(20, 'Bảo Việt', 'BV-2026-020', 'VAT_CHAT_TOAN_DIEN', '2026-08-01', '2027-08-01', 26000000, 'ACTIVE'),
(21, 'MIC Quân Đội', 'MIC-2026-021', 'TNDS_BAT_BUOC', '2026-01-05', '2027-01-05', 850000, 'ACTIVE'),
(22, 'PVI Insurance', 'PVI-2026-022', 'VAT_CHAT_TOAN_DIEN', '2026-04-20', '2027-04-20', 13500000, 'ACTIVE'),
(23, 'PTI Bưu Điện', 'PTI-2026-023', 'VAT_CHAT_TOAN_DIEN', '2026-05-25', '2027-05-25', 12800000, 'ACTIVE'),
(24, 'Bảo Việt', 'BV-2026-024', 'VAT_CHAT_TOAN_DIEN', '2026-06-20', '2027-06-20', 11200000, 'ACTIVE'),
(25, 'PVI Insurance', 'PVI-2026-025', 'VAT_CHAT_TOAN_DIEN', '2026-08-15', '2027-08-15', 19000000, 'ACTIVE');

-- 5. Rentals (15 dòng đầy đủ các trạng thái)
INSERT INTO rentals (id, rental_code, customer_id, car_id, staff_id, pickup_datetime, return_datetime, actual_return_datetime, total_days, daily_rate, total_amount, penalty_amount, status, notes) VALUES
(1, 'RNT-2026-0001', 6, 1, 2, '2026-10-01 08:00:00', '2026-10-04 08:00:00', '2026-10-04 07:45:00', 3, 700000, 2100000, 0, 'COMPLETED', 'Khách đi công tác Bình Dương'),
(2, 'RNT-2026-0002', 7, 6, 2, '2026-10-05 09:00:00', '2026-10-08 09:00:00', '2026-10-08 13:00:00', 3, 1200000, 3600000, 400000, 'COMPLETED', 'Trả xe trễ 4 tiếng, tính phí phụ trội'),
(3, 'RNT-2026-0003', 8, 12, 3, '2026-10-10 07:00:00', '2026-10-13 19:00:00', '2026-10-13 18:30:00', 4, 1800000, 7200000, 0, 'COMPLETED', 'Gia đình đi du lịch Đà Lạt'),
(4, 'RNT-2026-0004', 9, 13, 2, '2026-10-15 08:00:00', '2026-10-17 08:00:00', '2026-10-17 07:50:00', 2, 1500000, 3000000, 0, 'COMPLETED', 'Đi khảo sát công trình'),
(5, 'RNT-2026-0005', 10, 19, 3, '2026-10-20 10:00:00', '2026-10-22 10:00:00', '2026-10-22 09:30:00', 2, 2800000, 5600000, 0, 'COMPLETED', 'Đón đối tác sân bay Tân Sơn Nhất'),
(6, 'RNT-2026-0006', 11, 2, 2, '2026-11-01 08:00:00', '2026-11-03 08:00:00', '2026-11-03 08:00:00', 2, 680000, 1360000, 0, 'COMPLETED', 'Thuê cuối tuần'),
(7, 'RNT-2026-0007', 12, 8, 3, '2026-11-05 09:00:00', '2026-11-08 09:00:00', '2026-11-08 08:40:00', 3, 1150000, 3450000, 0, 'COMPLETED', 'Đi Vũng Tàu'),
(8, 'RNT-2026-0008', 6, 17, 2, '2026-11-10 08:00:00', '2026-11-12 08:00:00', '2026-11-12 07:55:00', 2, 1350000, 2700000, 0, 'COMPLETED', 'Khách quen đặt lại'),
(9, 'RNT-2026-0009', 7, 10, 3, '2026-11-15 08:00:00', '2026-11-16 08:00:00', NULL, 1, 880000, 880000, 0, 'CANCELLED', 'Khách đổi lịch công tác hủy trước 24h'),
(10, 'RNT-2026-0010', 8, 3, 2, '2026-11-27 08:00:00', '2026-12-01 08:00:00', NULL, 4, 750000, 3000000, 0, 'IN_PROGRESS', 'Đang trong thời gian thuê'),
(11, 'RNT-2026-0011', 9, 9, 3, '2026-11-28 09:00:00', '2026-12-02 09:00:00', NULL, 4, 850000, 3400000, 0, 'IN_PROGRESS', 'Đang sử dụng xe đi miền Tây'),
(12, 'RNT-2026-0012', 10, 7, 2, '2026-12-02 08:00:00', '2026-12-05 08:00:00', NULL, 3, 1100000, 3300000, 0, 'APPROVED', 'Staff đã duyệt, chờ Technician kiểm tra giao xe'),
(13, 'RNT-2026-0013', 11, 18, NULL, '2026-12-04 08:00:00', '2026-12-06 08:00:00', NULL, 2, 1600000, 3200000, 0, 'PENDING', 'Đơn mới chờ Staff duyệt'),
(14, 'RNT-2026-0014', 12, 20, NULL, '2026-12-05 07:30:00', '2026-12-08 19:30:00', NULL, 4, 2200000, 8800000, 0, 'PENDING', 'Đơn mới chờ Staff duyệt'),
(15, 'RNT-2026-0015', 6, 25, NULL, '2026-12-10 08:00:00', '2026-12-12 08:00:00', NULL, 2, 1480000, 2960000, 0, 'PENDING', 'Đơn mới chờ Staff duyệt');

-- 6. Inspections (12 dòng)
INSERT INTO inspections (rental_id, technician_id, inspection_type, fuel_level_percent, odometer_km, exterior_status, interior_status, damage_notes, extra_fee) VALUES
(1, 4, 'HANDOVER', 100, 15200, 'Sơn nguyên vẹn, không trầy xước', 'Sạch sẽ, đủ phụ kiện', NULL, 0),
(1, 4, 'RETURN', 100, 15520, 'Nguyên vẹn như lúc giao', 'Sạch sẽ', NULL, 0),
(2, 5, 'HANDOVER', 95, 8400, 'Nguyên vẹn', 'Sạch sẽ, kèm cáp sạc di động', NULL, 0),
(2, 5, 'RETURN', 80, 8890, 'Trầy nhẹ cản trước bên phải', 'Bình thường', 'Trầy nhẹ cản trước + trả trễ', 400000),
(3, 4, 'HANDOVER', 100, 12100, 'Nguyên vẹn', 'Sạch sẽ', NULL, 0),
(3, 4, 'RETURN', 100, 12850, 'Nguyên vẹn', 'Sạch sẽ', NULL, 0),
(4, 5, 'HANDOVER', 100, 21000, 'Nguyên vẹn', 'Sạch sẽ', NULL, 0),
(4, 5, 'RETURN', 100, 21310, 'Nguyên vẹn', 'Sạch sẽ', NULL, 0),
(5, 4, 'HANDOVER', 100, 9500, 'Bóng đẹp, không vết xước', 'Nội thất da nguyên vẹn', NULL, 0),
(5, 4, 'RETURN', 100, 9620, 'Nguyên vẹn', 'Sạch sẽ', NULL, 0),
(10, 4, 'HANDOVER', 100, 11200, 'Nguyên vẹn', 'Sạch sẽ, đủ giấy tờ xe', NULL, 0),
(11, 5, 'HANDOVER', 100, 18400, 'Nguyên vẹn', 'Sạch sẽ, đủ lốp dự phòng', NULL, 0);

-- 7. Maintenance Logs (10 dòng)
INSERT INTO maintenance_logs (car_id, technician_id, maintenance_type, description, cost, service_date, next_service_date, status) VALUES
(11, 4, 'REPAIR', 'Thay bố thắng trước và bảo dưỡng hệ thống điều hòa', 3200000, '2026-11-26', '2027-05-26', 'IN_PROGRESS'),
(22, 5, 'ROUTINE', 'Bảo dưỡng định kỳ 20.000km, thay nhớt và lọc gió động cơ', 2100000, '2026-11-27', '2027-03-27', 'IN_PROGRESS'),
(1, 4, 'ROUTINE', 'Thay nhớt định kỳ 15.000km', 1200000, '2026-09-25', '2027-01-25', 'COMPLETED'),
(4, 5, 'TIRE_CHANGE', 'Thay 2 lốp trước Michelin mới', 3600000, '2026-10-12', '2027-10-12', 'COMPLETED'),
(9, 4, 'ROUTINE', 'Kiểm tra gầm và cân bằng động bánh xe', 900000, '2026-10-28', '2027-02-28', 'COMPLETED'),
(13, 5, 'ROUTINE', 'Thay nhớt máy dầu và lọc nhiên liệu', 2500000, '2026-10-05', '2027-02-05', 'COMPLETED'),
(14, 4, 'INSPECTION_CERT', 'Đăng kiểm định kỳ và phí bảo trì đường bộ', 1850000, '2026-09-15', '2027-09-15', 'COMPLETED'),
(19, 5, 'ROUTINE', 'Bảo dưỡng cấp B tại hãng Mercedes', 6500000, '2026-10-01', '2027-04-01', 'COMPLETED'),
(3, 4, 'ROUTINE', 'Thay lọc gió điều hòa và vệ sinh kim phun', 1100000, '2026-11-10', '2027-03-10', 'COMPLETED'),
(8, 5, 'ROUTINE', 'Lịch kiểm tra hệ thống phanh định kỳ', 1500000, '2026-12-15', '2027-04-15', 'SCHEDULED');

-- 8. Payments (12 dòng)
INSERT INTO payments (rental_id, payment_code, amount, payment_method, payment_type, status, paid_at) VALUES
(1, 'PAY-2026-0001', 2100000, 'VNPAY', 'FINAL_SETTLEMENT', 'PAID', '2026-10-04 08:05:00'),
(2, 'PAY-2026-0002', 3600000, 'BANK_TRANSFER', 'FINAL_SETTLEMENT', 'PAID', '2026-10-05 08:30:00'),
(2, 'PAY-2026-0003', 400000, 'CASH', 'PENALTY', 'PAID', '2026-10-08 13:15:00'),
(3, 'PAY-2026-0004', 7200000, 'VNPAY', 'FINAL_SETTLEMENT', 'PAID', '2026-10-13 18:45:00'),
(4, 'PAY-2026-0005', 3000000, 'BANK_TRANSFER', 'FINAL_SETTLEMENT', 'PAID', '2026-10-17 08:00:00'),
(5, 'PAY-2026-0006', 5600000, 'VNPAY', 'FINAL_SETTLEMENT', 'PAID', '2026-10-22 09:45:00'),
(6, 'PAY-2026-0007', 1360000, 'CASH', 'FINAL_SETTLEMENT', 'PAID', '2026-11-03 08:10:00'),
(7, 'PAY-2026-0008', 3450000, 'BANK_TRANSFER', 'FINAL_SETTLEMENT', 'PAID', '2026-11-08 08:50:00'),
(8, 'PAY-2026-0009', 2700000, 'VNPAY', 'FINAL_SETTLEMENT', 'PAID', '2026-11-12 08:05:00'),
(10, 'PAY-2026-0010', 1000000, 'VNPAY', 'DEPOSIT', 'PAID', '2026-11-26 14:00:00'),
(11, 'PAY-2026-0011', 1000000, 'BANK_TRANSFER', 'DEPOSIT', 'PAID', '2026-11-27 16:20:00'),
(12, 'PAY-2026-0012', 1000000, 'VNPAY', 'DEPOSIT', 'PAID', '2026-11-28 10:10:00');

-- 9. Audit Logs (8 dòng)
INSERT INTO audit_logs (entity_name, entity_id, action, old_value, new_value, performed_by) VALUES
('Rental', 1, 'STATUS_CHANGE', 'IN_PROGRESS', 'COMPLETED', 'staff_minh'),
('Rental', 2, 'PENALTY_ADDED', 'penalty=0', 'penalty=400000', 'tech_tuan'),
('Car', 11, 'STATUS_CHANGE', 'AVAILABLE', 'MAINTENANCE', 'tech_hung'),
('Car', 22, 'STATUS_CHANGE', 'AVAILABLE', 'MAINTENANCE', 'tech_tuan'),
('Rental', 10, 'STATUS_CHANGE', 'APPROVED', 'IN_PROGRESS', 'tech_hung'),
('Rental', 11, 'STATUS_CHANGE', 'APPROVED', 'IN_PROGRESS', 'tech_tuan'),
('Rental', 12, 'STATUS_CHANGE', 'PENDING', 'APPROVED', 'staff_minh'),
('Insurance', 11, 'STATUS_CHANGE', 'ACTIVE', 'EXPIRED', 'SYSTEM');
-- sinh thêm 90 bản ghi lịch sử cho rentals, payments và audit_logs 
DROP PROCEDURE IF EXISTS seed_bulk_records;
DELIMITER $$
CREATE PROCEDURE seed_bulk_records()
BEGIN
    DECLARE i INT DEFAULT 16;
    DECLARE v_cust_id BIGINT;
    DECLARE v_car_id BIGINT;
    DECLARE v_staff_id BIGINT;
    DECLARE v_days INT;
    DECLARE v_rate DECIMAL(12,2);
    DECLARE v_total DECIMAL(12,2);
    DECLARE v_pickup DATETIME;
    DECLARE v_return DATETIME;

    WHILE i <= 105 DO
        SET v_cust_id = 6 + (i % 7);
        SET v_car_id = 1 + (i % 25);
        SET v_staff_id = 2 + (i % 2);
        SET v_days = 1 + (i % 5);
        SELECT daily_rate INTO v_rate FROM cars WHERE id = v_car_id;
        SET v_total = v_rate * v_days;
        SET v_pickup = DATE_SUB('2026-11-25 08:00:00', INTERVAL (i * 2) DAY);
        SET v_return = DATE_ADD(v_pickup, INTERVAL v_days DAY);

        INSERT INTO rentals (id, rental_code, customer_id, car_id, staff_id, pickup_datetime, return_datetime, actual_return_datetime, total_days, daily_rate, total_amount, penalty_amount, status, notes)
        VALUES (
            i,
            CONCAT('RNT-2026-', LPAD(i, 4, '0')),
            v_cust_id,
            v_car_id,
            v_staff_id,
            v_pickup,
            v_return,
            DATE_SUB(v_return, INTERVAL 15 MINUTE),
            v_days,
            v_rate,
            v_total,
            0.00,
            'COMPLETED',
            CONCAT('Đơn thuê lịch sử hoàn tất tự động #', i)
        );

        INSERT INTO payments (rental_id, payment_code, amount, payment_method, payment_type, status, paid_at)
        VALUES (
            i,
            CONCAT('PAY-2026-', LPAD(i, 4, '0')),
            v_total,
            IF(i % 2 = 0, 'VNPAY', 'BANK_TRANSFER'),
            'FINAL_SETTLEMENT',
            'PAID',
            DATE_ADD(v_return, INTERVAL 5 MINUTE)
        );

        INSERT INTO audit_logs (entity_name, entity_id, action, old_value, new_value, performed_by)
        VALUES (
            'Rental',
            i,
            'STATUS_CHANGE',
            'IN_PROGRESS',
            'COMPLETED',
            IF(v_staff_id = 2, 'staff_minh', 'staff_lan')
        );

        SET i = i + 1;
    END WHILE;
END$$
DELIMITER ;

CALL seed_bulk_records();
DROP PROCEDURE seed_bulk_records;

