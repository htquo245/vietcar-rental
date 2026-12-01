# Stage 1: Build ứng dụng bằng Maven & JDK 17
FROM maven:3.9.9-eclipse-temurin-17-alpine AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Runtime image gọn nhẹ với JRE 17
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Tạo non-root user để chạy ứng dụng an toàn
RUN addgroup -S spring && adduser -S spring -G spring \
    && mkdir -p /app/uploads/cars \
    && chown -R spring:spring /app

COPY --from=builder --chown=spring:spring /build/target/*.jar app.jar

USER spring:spring
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]