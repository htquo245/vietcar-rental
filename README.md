# VietCar Rental — Self-Driving Car Rental Management System

![Java](https://img.shields.io/badge/Java-17%2B-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.0-brightgreen)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![Docker](https://img.shields.io/badge/Docker-Ready-2496ED)
![License](https://img.shields.io/badge/License-MIT-yellow)

A full-stack web application designed to streamline self-driving car rental operations. The system supports end-to-end workflows across four distinct user roles—from customers searching and booking vehicles online, to staff managing fleets and insurance policies, technicians conducting vehicle inspections and maintenance, and administrators monitoring business metrics and system audit logs.

* **Live Demo URL:** 
* **GitHub Repository:** https://github.com/htquo245/vietcar-rental

> **Note on Live Demo:** The application is hosted on Render's free tier, which automatically spins down after 15 minutes of inactivity. The first request after an idle period may take **30–50 seconds** to wake up the server.

---

## 1. Team Members & Roles

| Role & Key Responsibilities | Name |

| ** Backend:** System architecture, Spring Security (RBAC), booking conflict logic, cloud deployment (Render & Aiven) | Hoang |

| **Database & Backend:** ER modeling, 3NF normalization, seed scripts, technical inspection/maintenance workflows, REST API & data export | Tuan |

| **Frontend & QA:** Responsive UI (Thymeleaf, Dark Mode), multi-criteria search & filtering, client-side validation, testing | Thang

---

## 2. Key Features

### Role-Based Access Control (4 Roles)
* **Customer (`CUSTOMER`):**
  * Register and authenticate securely with BCrypt password hashing.
  * Browse vehicles with multi-criteria search (car name, brand, license plate), 7+ filters (brand, seats, transmission, fuel type, availability status, min/max price), multi-column sorting, and pagination.
  * Create rental bookings with date-range validation and conflict detection, track rental history, and update personal profile/password.
* **Staff (`STAFF`):**
  * Perform full CRUD operations on vehicles including image upload and preview.
  * Manage vehicle insurance contracts and expiration tracking.
  * Review, approve, hand over, and complete customer rental orders.
* **Technician (`TECH`):**
  * Record pre-rental and post-rental vehicle condition inspections.
  * Log and track vehicle maintenance and repair history.
* **Administrator (`ADMIN`):**
  * View executive dashboard with operational statistics and system alerts.
  * Manage user accounts (create, activate/deactivate, assign roles).
  * Export system reports and monitor user actions via **Audit Logs**.

### Advanced & Technical Features
* **File Upload & Management:** Vehicle image upload with file type/size validation (`5MB` per file, `10MB` per request).
* **Analytics & Reporting:** Interactive admin dashboard metrics and downloadable data exports (`ExportController`).
* **Audit Trail:** Automatic logging of critical state changes (e.g., rental status transitions) with actor and timestamp tracking.
* **Public REST API:** JSON endpoints for querying public vehicle listings (`PublicCarRestController`), documented with a Postman collection.
* **Responsive & Adaptive UI:** Supports desktop, tablet, and mobile viewports with a built-in Light/Dark theme switcher.

---

## 3. Technology Stack

| Layer | Technologies & Versions |
| :--- | :--- |
| **Backend** | Java 17+, Spring Boot 4.0.0, Spring Security, Spring Data JPA (Hibernate 7.1), Jakarta Validation, Lombok |
| **Frontend** | Thymeleaf, HTML5, CSS3, Vanilla JavaScript (Responsive design + Dark Mode) |
| **Database** | MySQL 8.0 (Local MySQL & Aiven Cloud MySQL with SSL) |
| **DevOps & Tools** | Maven (`mvnw`), Docker, Docker Compose, Render, GitHub, Postman |

---

## 4. Prerequisites

Before running the project locally, ensure you have the following installed:
* **Java Development Kit (JDK):** Version 17 or higher
* **Maven:** Version 3.8+ (or use the included `./mvnw` / `mvnw.cmd` wrapper)
* **MySQL Server:** Version 8.0+
* **Docker & Docker Compose:** *(Optional)* Required only if running via containers

---

## 5. Environment Variables

Copy `.env.example` to `.env` in the root directory (or configure these variables in your OS / hosting platform):

| Variable | Description | Default / Local Example |
| :--- | :--- | :--- |
| `SPRING_DATASOURCE_URL` | JDBC connection URL for MySQL | `jdbc:mysql://localhost:3306/car_renting_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Ho_Chi_Minh&characterEncoding=UTF-8` |
| `SPRING_DATASOURCE_USERNAME` | MySQL database username | `root` |
| `SPRING_DATASOURCE_PASSWORD` | MySQL database password | `123456` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Hibernate schema mode (`validate` or `update`) | `update` |
| `FILE_UPLOAD_DIR` | Directory path for uploaded vehicle images | `uploads/cars` |
| `PORT` | Embedded Tomcat server port | `8080` |

---

## 6. Installation & Local Setup

### Option A: Run Locally with Maven

1. **Clone the repository:**
   ```bash
   git clone [https://github.com/htquo245/vietcar-rental.git](https://github.com/htquo245/vietcar-rental.git)
   cd vietcar-rental
   ```

2. **Create the MySQL database:**
   Open MySQL Workbench or MySQL CLI and execute:
   ```sql
   CREATE DATABASE car_renting_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

3. **Configure environment variables:**
   Create a `.env` file from `.env.example` (or update `src/main/resources/application.yml` with your local MySQL credentials).

4. **Initialize schema & seed sample data:**
   * Start the application once with `SPRING_JPA_HIBERNATE_DDL_AUTO=update` so Hibernate generates all tables automatically (or run `database/schema.sql`).
   * Import `database/seed-data.sql` into `car_renting_db` to populate roles, test accounts, vehicles, and sample rental records.

5. **Run the application:**
   * **Linux / macOS:**
     ```bash
    mvn spring-boot:run
     ```
   * **Windows:**
     ```cmd
     mvn spring-boot:run
     ```
     or run through your IDE (CarRentingApplication.java)
   Open your browser and navigate to `http://localhost:8080`.

### Option B: Run with Docker Compose

1. Ensure Docker Desktop is running, then execute from the project root:
   ```bash
   docker-compose up --build -d
   ```
2. Access the application at `http://localhost:8080`.

---

## 7. Running Tests & API Testing

* **Run automated unit/integration tests:**
  ```bash
  ./mvnw test
  ```
* **Test Public REST APIs with Postman:**
  Import `docs/vietcar-postman-collection.json` into Postman to test endpoints under `/api/...`.

---

## 8. Test Account Credentials

Use the following pre-seeded accounts from `database/seed-data.sql` to explore each role on the live demo or local instance:

| Role | Username | Password | Access Scope |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `password` | Full system administration, dashboard, user management, audit logs |
| **Staff** | `staff_minh` | `password` | Fleet management, insurance contracts, rental order processing |
| **Technician** | `[TECH_USERNAME]` | `password` | Vehicle pre/post-rental inspections & maintenance logs |
| **Customer** | `[CUSTOMER_USERNAME]` | `password` | Vehicle search, online booking, personal rental history & profile |

---

## 9. Project Structure

```text
vietcar-rental/
├── database/
│   ├── ER-diagram.png                  # Entity-Relationship Diagram
│   └── seed-data.sql                   # Sample data & bulk seeding procedure
├── docs/
│   └── vietcar-postman-collection.json # Postman API collection
├── src/main/
│   ├── java/com/vietcar/rental/
│   │   ├── config/                     # Spring Security & WebMVC configurations
│   │   ├── controller/                 # MVC & REST controllers
│   │   ├── dto/                        # Request/Response DTOs with validation
│   │   ├── entity/                     # JPA entities (User, Role, Car, Rental, Payment...)
│   │   ├── exception/                  # Global exception handler & custom error pages
│   │   ├── repository/                 # Spring Data JPA repositories
│   │   ├── security/                   # UserDetails & authentication services
│   │   └── service/                    # Core business logic
│   └── resources/
│       ├── static/images/cars/         # Default vehicle images
│       ├── templates/                  # Thymeleaf HTML views
│       └── application.yml             # Application configuration
├── .env.example                        # Environment variable template
├── docker-compose.yml                  # Multi-container setup
├── Dockerfile                          # Production container image definition
├── LICENSE                             # MIT License
├── pom.xml                             # Maven dependencies & build config
└── README.md                           # Project documentation
```

---

## 10. Database Schema (ER Diagram)

![ER Diagram](database/ER-diagram.png)

---

## 11. Screenshots

*(Save screenshots of the running application inside `docs/screenshots/` to display them here)*

| Public Car Catalog & Multi-Filter Search | Vehicle Details & Online Booking |
| :---: | :---: |
| ![Car Catalog](docs/screenshots/car-list.png) | ![Booking Page](docs/screenshots/booking.png) |

| Admin Dashboard & Analytics | Staff Rental & Fleet Management |
| :---: | :---: |
| ![Admin Dashboard](docs/screenshots/admin-dashboard.png) | ![Fleet Management](docs/screenshots/management.png) |

---

## 12. Known Issues & Limitations

* **Ephemeral File Storage on Free Cloud Hosting:** Newly uploaded vehicle images stored locally in `uploads/cars` on Render are reset whenever the container restarts or redeploys. Integrating external cloud object storage (such as Cloudinary or AWS S3) is planned for future releases.
* **Cold Start Latency:** On Render's free tier, requests made after 15 minutes of inactivity experience a 30–50 second startup delay.
* **Payment Gateway Simulation:** Payment records are currently managed internally within the rental workflow; integrating sandbox payment gateways (VNPay / Stripe) is planned as a future enhancement.

---

## 13. License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
