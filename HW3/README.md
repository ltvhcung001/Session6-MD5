# Bài 1: Chạy Spring Boot Service cùng Database bằng Docker Compose

## 1. Giới thiệu & Mục tiêu
Dự án mẫu thiết lập môi trường chạy ứng dụng Spring Boot kết nối PostgreSQL Database sử dụng **Docker Compose**, đảm bảo:
- Đóng gói ứng dụng Spring Boot thành Docker image bằng multi-stage `Dockerfile`.
- Cấu hình 2 services song song trong `docker-compose.yml`:
  - `core-db`: PostgreSQL 16 Alpine, tự động khởi tạo database `banking_db`, mở port `5432:5432`.
  - `banking-app`: Ứng dụng Spring Boot kết nối tới `core-db:5432/banking_db`, mở port `8080:8080`.
- Sử dụng cơ chế `healthcheck` trên PostgreSQL và `depends_on (condition: service_healthy)` để đảm bảo ứng dụng không bao giờ bị lỗi `Connection Refused` khi khởi động.

---

## 2. Cấu trúc thư mục dự án (`HW1`)

```text
HW1/
├── Dockerfile                  # Multi-stage Docker build cho Spring Boot
├── docker-compose.yml          # Cấu hình 2 service: core-db và banking-app
├── pom.xml                     # Maven dependencies (Spring Data JPA, Web, PostgreSQL)
├── README.md                   # Hướng dẫn chi tiết
├── mvnw / mvnw.cmd             # Maven Wrapper
└── src/
    ├── main/
    │   ├── java/com/example/banking/
    │   │   ├── BankingAppApplication.java   # Main application & CommandLineRunner log DB test
    │   │   ├── controller/
    │   │   │   └── BankingController.java   # REST API (/api/health, /api/accounts)
    │   │   ├── entity/
    │   │   │   └── BankAccount.java         # JPA Entity
    │   │   └── repository/
    │   │       └── BankAccountRepository.java
    │   └── resources/
    │       └── application.properties       # Cấu hình Spring Datasource
    └── test/
```

---

## 3. Cấu hình chi tiết

### 3.1. `docker-compose.yml`
```yaml
version: "3.8"

services:
  core-db:
    image: postgres:16-alpine
    container_name: core-db
    restart: always
    environment:
      POSTGRES_DB: banking_db
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: postgres
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres -d banking_db"]
      interval: 5s
      timeout: 5s
      retries: 5
      start_period: 5s

  banking-app:
    build:
      context: .
      dockerfile: Dockerfile
    container_name: banking-app
    restart: on-failure
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://core-db:5432/banking_db
      SPRING_DATASOURCE_USERNAME: postgres
      SPRING_DATASOURCE_PASSWORD: postgres
      SPRING_JPA_HIBERNATE_DDL_AUTO: update
    depends_on:
      core-db:
        condition: service_healthy

volumes:
  pgdata:
```

### 3.2. `Dockerfile` (Multi-stage build)
```dockerfile
# Stage 1: Build stage with Maven
FROM maven:3.9.8-eclipse-temurin-17-alpine AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B || true
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Runtime stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## 4. Hướng dẫn chạy và kiểm thử

### Bước 1: Khởi động hệ thống bằng Docker Compose
Từ thư mục `HW1`, chạy lệnh:
```bash
docker compose up --build -d
```

### Bước 2: Xem logs container `banking-app`
```bash
docker logs banking-app
```
**Kết quả hiển thị trong log:**
```text
com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Starting...
com.zaxxer.hikari.pool.HikariPool        : HikariPool-1 - Added connection org.postgresql.jdbc.PgConnection@...
com.zaxxer.hikari.HikariDataSource       : HikariPool-1 - Start completed.
...
Tomcat started on port 8080 (http) with context path '/'
Started BankingAppApplication in 7.375 seconds
================================================================================
>>> DATABASE CONNECTION SUCCESSFUL! <<<
Database URL: jdbc:postgresql://core-db:5432/banking_db
Database Catalog: banking_db
Database Product: PostgreSQL 16.15
================================================================================
```

### Bước 3: Kiểm tra API endpoints
- **Kiểm tra trạng thái Service & Database:**
```bash
curl http://localhost:8080/api/health
```
*Phản hồi mẫu:*
```json
{
  "status": "UP",
  "service": "banking-app",
  "database": "PostgreSQL (banking_db)",
  "totalAccounts": 0
}
```

- **Tạo tài khoản ngân hàng mới:**
```bash
curl -X POST http://localhost:8080/api/accounts \
  -H "Content-Type: application/json" \
  -d '{"accountNumber":"ACC10001","ownerName":"Nguyen Van A","balance":50000000.00}'
```

- **Lấy danh sách tài khoản:**
```bash
curl http://localhost:8080/api/accounts
```

### Bước 4: Dừng hệ thống khi hoàn thành
```bash
docker compose down -v
```
