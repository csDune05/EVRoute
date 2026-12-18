# EVRoute — Nền tảng Hạ tầng Trạm sạc, Định tuyến Xe điện & Trợ lý AI

[![Java 21](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot 4.2](https://img.shields.io/badge/Spring%20Boot-4.2-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![React 19](https://img.shields.io/badge/React-19-61dafb.svg)](https://react.dev/)
[![PostgreSQL 18 + PostGIS](https://img.shields.io/badge/PostgreSQL%2018-PostGIS%20%2B%20pgRouting-336791.svg)](https://pgrouting.org/)
[![Apache Kafka](https://img.shields.io/badge/Kafka-3.9%20KRaft-231F20.svg)](https://kafka.apache.org/)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

**EVRoute** là nền tảng bản đồ và điều hướng dành cho người dùng xe điện (ô tô điện & xe máy điện), hỗ trợ tra cứu hạ tầng trạm sạc/đổi pin theo thời gian thực, định tuyến thông minh theo đa tiêu chí & mức pin còn lại, quản trị hạ tầng trạm sạc và hỏi đáp tương tác trực tiếp với **Trợ lý EVRoute AI** đồng bộ bản đồ.

Hệ thống được thiết kế theo kiến trúc **Microservices**, **Clean Architecture (Ports & Adapters)**, **Database-per-Service**, và **Event-Driven CQRS (Transactional Outbox + Apache Kafka)**.

---

## Tính năng chính

### Dành cho Người dùng (Khách & Thành viên)
- **Bản đồ trạm sạc & đổi pin tương tác:** Hiển thị hơn 1.460 trạm trên bản đồ Leaflet (tối ưu Canvas), định vị GPS, lọc theo loại phương tiện (`CAR` / `MOTORCYCLE`), loại dịch vụ (sạc điện / đổi pin), nhà cung cấp, khu vực hành chính, tìm trạm lân cận (PostGIS), xem ảnh trạm độ phân giải cao (lưu trên MinIO) và trạng thái cổng trống thời gian thực.
- **Định tuyến thông minh trên đồ thị đường bộ thật (`pgRouting`):**
  - *Point-to-Point:* Dẫn đường tối ưu riêng cho ô tô điện và xe máy điện trên mạng lưới đường bộ `580k+` nút / `703k+` cạnh.
  - *Best Station (Đa tiêu chí có trọng số động):* Kết hợp `1-to-Many pgr_dijkstraCost` và chấm điểm chuẩn hóa theo khoảng cách, thời gian di chuyển, giá sạc, công suất và số cổng trống.
  - *EV Trip Planner (Theo % pin):* Lập kế hoạch hành trình có xét dung lượng pin, mức pin hiện tại, mức pin an toàn tối thiểu và tự động đề xuất chặng dừng sạc trung gian.
- **Trợ lý EVRoute AI (`ai-assistant-service`):** Hỏi đáp bằng tiếng Việt tự nhiên, sử dụng Tool-Calling nối trực tiếp dữ liệu thật từ các microservice (tìm trạm, kiểm tra chỗ trống, tính tuyến, lập lịch sạc) và trả về `mapActions` để tự động lia bản đồ, đánh dấu trạm hoặc vẽ tuyến ngay trên giao diện. Hỗ trợ cơ chế failover nhiều nhà cung cấp LLM (`Gemini` → `Groq` → `OpenRouter`).
- **Tài khoản & Cá nhân hóa (`iam-service`):** Dùng tự do ở chế độ Khách (Guest) hoặc đăng nhập để lưu xe điện cá nhân (có bộ preset các dòng ô tô/xe máy điện phổ biến tại Việt Nam), danh sách trạm yêu thích và lịch sử hội thoại AI.
- **Thống kê & Bản đồ nhiệt:** Theo dõi tổng quan phân bố trạm, công suất, dịch vụ theo quận/huyện và lớp heatmap mật độ trạm.

### Dành cho Quản trị viên (`ADMIN`)
- Quản trị danh mục trạm sạc/đổi pin (tạo, cập nhật, ngừng hoạt động mềm), cập nhật nhanh trạng thái cổng trống/pin sẵn sàng (tự động đồng bộ sang `routing-service` qua Outbox → Kafka).
- Upload / thay thế / xóa ảnh trạm sạc trực tiếp lên **MinIO Object Storage** (validate định dạng `JPEG`/`PNG`/`WEBP`, magic bytes, giới hạn 5 MB).
- Quản lý tài khoản người dùng và theo dõi bảng sức khỏe trực tiếp của toàn bộ 5 dịch vụ backend.

---

## Kiến trúc hệ thống

```mermaid
flowchart TB
    FE["Frontend Web/Mobile-First\nReact 19 + Vite 8 + Leaflet (:5173)"]
    GW["API Gateway\nSpring Cloud Gateway WebMVC + JWT RBAC (:8080)"]

    subgraph docker["Docker Network: evroute-net (Internal Services)"]
        CS["Charging Infrastructure Service (:5001)\nCatalog, Availability, Stats, MinIO Upload, Outbox Relay"]
        RS["Routing Service (:5002)\npgRouting, Multi-Criteria Scorer, Trip Planner, Kafka Consumer"]
        IAM["IAM Service (:5003)\nJWT Auth, Refresh Rotation, Vehicles, Favorites, Admin Users"]
        AI["AI Assistant Service (:5004)\nMulti-LLM Failover + Real Service Tool-Calling"]
        KAFKA["Apache Kafka 3.9 KRaft (:29092 / :9092)"]
        MINIO["MinIO Object Storage (:9000 / Console :9001)"]
    end

    subgraph pg["PostgreSQL 18 Server (Database per Service)"]
        DB_CS[("evroute_charging_infrastructure\nPostGIS 3.6 + outbox_events")]
        DB_RS[("evroute_routing\nPostGIS 3.6 + pgRouting 4.0 + station_read_model")]
        DB_IAM[("evroute_iam")]
        DB_AI[("evroute_assistant")]
    end

    FE -->|"REST / JSON + Bearer JWT"| GW
    GW -->|"/charging-infrastructure/api/**"| CS
    GW -->|"/routing/api/**"| RS
    GW -->|"/iam/api/**"| IAM
    GW -->|"/assistant/api/**"| AI
    GW -->|"/media/** (GET/HEAD only)"| MINIO

    CS --> DB_CS
    RS --> DB_RS
    IAM --> DB_IAM
    AI --> DB_AI

    CS -->|"Outbox Relay"| KAFKA
    KAFKA -->|"CQRS Read-Model Sync"| RS
    CS -->|"S3 PutObject / RemoveObject"| MINIO
    AI -.->|"Internal Tool-Calling"| CS
    AI -.->|"Internal Tool-Calling"| RS
    AI -.->|"Internal Tool-Calling"| IAM
```

### Danh sách thành phần & Cổng kết nối

| Thành phần | Vai trò chính | Công nghệ | Cổng | Phạm vi truy cập |
|---|---|---|---|---|
| **Frontend** (`frontend/`) | Giao diện bản đồ, định tuyến, thống kê, trợ lý AI & bảng quản trị | React 19, TypeScript, Vite 8, Tailwind CSS v4, Leaflet, TanStack Query, Recharts, Nginx | `3000` (Docker) / `5173` (dev) | Công khai (`host:3000`) |
| **API Gateway** (`gateway/`) | Điểm vào HTTP duy nhất, JWT RBAC, CORS tập trung, `X-Trace-Id`, chặn `/internal/**`, proxy `/media/**` | Java 21, Spring Boot 4.2, Spring Cloud Gateway WebMVC, JJWT | `8080` | Công khai (`host:8080`) |
| **Charging Infrastructure Service** | Danh mục trạm, cổng sạc/tủ đổi pin, giá, khả dụng, thống kê, quản trị CRUD & ảnh MinIO, Outbox Relay | Java 21, Spring Boot 4.2, JPA + JDBC, PostGIS, Spring Kafka, MinIO SDK | `5001` | Nội bộ (`evroute-net`) |
| **Routing Service** | Snap KNN, `pgr_bdDijkstra`, `1-to-Many pgr_dijkstraCost`, chấm điểm đa tiêu chí, lập chuyến đi theo pin, Kafka Read-Model Consumer | Java 21, Spring Boot 4.2, JPA + JDBC, PostGIS, pgRouting 4.0, Spring Kafka | `5002` | Nội bộ (`evroute-net`) |
| **IAM Service** | Xác thực JWT + Refresh Token rotation, hồ sơ, xe cá nhân, trạm yêu thích, quản trị user | Java 21, Spring Boot 4.2, JPA + JDBC, BCrypt, JJWT | `5003` | Nội bộ (`evroute-net`) |
| **AI Assistant Service** | Trợ lý EVRoute AI tiếng Việt, Multi-Provider LLM failover, Tool-Calling, lưu hội thoại & đồng bộ `mapActions` | Java 21, Spring Boot 4.2, JPA + JDBC, RestClient (Gemini / Groq / OpenRouter) | `5004` | Nội bộ (`evroute-net`) |
| **Apache Kafka (KRaft)** | Event backbone cho `station-profile.v1` & `station-availability.v1` | `apache/kafka:3.9.0` | `29092` / `9092` | Nội bộ + local dev |
| **MinIO Object Storage** | Lưu ảnh trạm sạc (bucket `evroute-stations`, volume `evroute-minio-data`) | `pgsty/minio` | `9000` / `9001` | S3 nội bộ, Console `:9001` |
| **Kafka UI** *(profile `tools`)* | Theo dõi topic, partition, consumer lag khi phát triển | `provectuslabs/kafka-ui` | `8090` / `8091` | Local dev (`--profile tools`) |

---

## Cấu trúc thư mục

```text
EVRoute/
├── gateway/                             # API Gateway (:8080)
├── services/
│   ├── charging-infrastructure-service/ # Trạm sạc, khả dụng, MinIO & Outbox (:5001)
│   ├── routing-service/                 # pgRouting, Multi-Criteria & Trip Planner (:5002)
│   ├── iam-service/                     # Auth, RBAC, Vehicles & Favorites (:5003)
│   └── ai-assistant-service/            # EVRoute AI Assistant & Tool-Calling (:5004)
├── frontend/                            # React 19 + Vite 8 + Leaflet SPA (:5173)
├── docs/
│   ├── architecture.md                  # Tài liệu kiến trúc chi tiết & sơ đồ luồng
│   ├── api-specs/                       # OpenAPI 3.0 & Async Event specs của 4 service
│   └── database/                        # Sơ đồ ERD của các cơ sở dữ liệu
├── rules/                               # Bộ quy tắc Clean Architecture, Code, DB & Test
├── scripts/
│   └── migrate-station-images-to-minio.ps1 # Script migrate ảnh trạm sang MinIO
├── docker-compose.yml                   # Dựng toàn bộ backend, Kafka & MinIO
└── .env.example                         # Mẫu biến môi trường cho Docker Compose
```

Mỗi backend microservice đều tuân thủ chặt chẽ **Clean Architecture 4 tầng** (`domain` thuần Java → `application` → `infrastructure` & `presentation`), được kiểm tra tự động bằng **ArchUnit** (`ArchitectureTest`).

---

## Hướng dẫn khởi chạy nhanh (Quick Start)

### Yêu cầu môi trường
- **Docker Desktop** (hỗ trợ Docker Compose v2)
- **PostgreSQL 18** có cài **PostGIS 3.6** và **pgRouting 4.0** với 4 database tách biệt:
  - `evroute_charging_infrastructure`
  - `evroute_routing`
  - `evroute_iam`
  - `evroute_assistant`
- **Node.js 20+** (để chạy Frontend dev server) và **JDK 21** (nếu chạy/test backend trực tiếp ở local).

### 1. Cấu hình biến môi trường
Sao chép file mẫu thành `.env` ở thư mục gốc và điền thông tin DB, JWT, tài khoản ADMIN khởi tạo, MinIO và API key LLM (nếu dùng Trợ lý AI):

```powershell
Copy-Item .env.example .env
```

### 2. Khởi chạy toàn bộ hệ thống (Frontend, Backend, Kafka & MinIO) bằng 1 lệnh Docker
```powershell
docker compose up --build -d
```

*(Tùy chọn)* Bật thêm **Kafka UI** để quan sát message đồng bộ giữa Charging và Routing:
```powershell
docker compose --profile tools up -d
```

Kiểm tra trạng thái các container & mở ứng dụng:
```powershell
docker compose ps
curl http://localhost:8080/health
```
- Mở giao diện EVRoute chạy trong Docker tại: **`http://localhost:3000`**

### 3. (Tùy chọn) Chạy Frontend chế độ dev local có Hot-Reload (HMR)
Nếu đang chỉnh sửa giao diện và muốn hot-reload nhanh trên cổng `:5173` (không xung đột cổng `:3000` của Docker):
```powershell
cd frontend
npm install
npm run dev
```

Mở trình duyệt tại: `http://localhost:5173`

### Các đường dẫn hữu ích khi chạy hệ thống

| Dịch vụ / Giao diện | URL |
|---|---|
| **Frontend App (Docker)** | `http://localhost:3000` |
| **Frontend App (Dev HMR)** | `http://localhost:5173` |
| **API Gateway Health** | `http://localhost:8080/health` |
| **Charging Service Swagger UI** | `http://localhost:8080/charging-infrastructure/swagger-ui/index.html` |
| **Routing Service Swagger UI** | `http://localhost:8080/routing/swagger-ui/index.html` |
| **IAM Service Swagger UI** | `http://localhost:8080/iam/swagger-ui/index.html` |
| **AI Assistant Swagger UI** | `http://localhost:8080/assistant/swagger-ui/index.html` |
| **Station Media Proxy (Read-Only)** | `http://localhost:8080/media/stations/{stationId}/{file}` |
| **MinIO Web Console** | `http://localhost:9001` |
| **Kafka UI** *(profile `tools`)* | `http://localhost:8090` (hoặc theo `KAFKA_UI_PORT` trong `.env`) |

---

## Kiểm thử & Xác minh chất lượng

Charging và Routing dùng Flyway để quản lý schema, đồng thời giữ `ddl-auto=validate`.
Trước lần chạy image mới trên DB có sẵn, thực hiện kiểm kê và baseline chủ động theo
[hướng dẫn migration](docs/operations/database-migrations.md). Không bật tự động baseline.
DB mới được tạo schema bằng migration; catalog và đồ thị định tuyến cần nhập dữ liệu riêng.

### Backend (Unit Test, `@WebMvcTest` & ArchUnit)
Chạy Maven test trong từng module (`gateway` hoặc bất kỳ service nào dưới `services/`):
```powershell
cd services/charging-infrastructure-service
.\mvnw.cmd test
```

Kiểm tra tĩnh quy tắc Clean Architecture & Coding Convention:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File ".agents\skills\evroute-spring-dev\scripts\verify-rules.ps1" -ServiceDir "services\charging-infrastructure-service"
```

### Frontend (Lint, Unit Test & Production Build)
```powershell
cd frontend
npm run lint
npm test
npm run build
```

---

## Tài liệu tham khảo trong repository

| Tài liệu | Mô tả |
|---|---|
| [`docs/architecture.md`](docs/architecture.md) | Chi tiết mẫu kiến trúc, ma trận giao tiếp, luồng CQRS/Kafka & triển khai |
| [`docs/api-specs/charging-infrastructure-service.yaml`](docs/api-specs/charging-infrastructure-service.yaml) | OpenAPI 3.0 & Async Event spec cho Charging Infrastructure Service |
| [`docs/api-specs/routing-service.yaml`](docs/api-specs/routing-service.yaml) | OpenAPI 3.0 & Kafka consumer contract cho Routing Service |
| [`docs/api-specs/iam-service.yaml`](docs/api-specs/iam-service.yaml) | OpenAPI 3.0 cho IAM Service (Auth, Vehicles, Favorites, Admin Users) |
| [`docs/api-specs/ai-assistant-service.yaml`](docs/api-specs/ai-assistant-service.yaml) | OpenAPI 3.0 cho EVRoute AI Assistant Service |
| [`docs/database/`](docs/database/) | Sơ đồ thiết kế cơ sở dữ liệu (Charging, Routing, IAM) |
| [`rules/`](rules/) | Quy tắc Clean Architecture, Clean Code, Database/PostGIS và Testing |

---

## Thành viên thực hiện

| Họ và tên | Mã sinh viên | Vai trò | Đóng góp chính |
|---|---|---|---|
| Đỗ Văn Dũng | | | |

---

## Giấy phép

Dự án được phát hành theo giấy phép [MIT License](LICENSE).
