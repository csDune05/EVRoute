# EVRoute — System Architecture

This document defines the concrete runtime architecture of **EVRoute** — an electric-vehicle (EV) charging infrastructure and battery-aware routing platform built with **Java 21**, **Spring Boot 4.2**, **PostgreSQL / PostGIS / pgRouting**, and **Apache Kafka (KRaft)**.

**References:**
1. *Service-Oriented Architecture: Analysis and Design for Services and Microservices* — Thomas Erl (2nd Edition)
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Clean Architecture: A Craftsman's Guide to Software Structure and Design* — Robert C. Martin

---

## 1. Pattern Selection

| Pattern | Selected? | Derived from | Business / Technical Justification |
|---------|-----------|--------------|------------------------------------|
| **API Gateway** | Yes | Single Entry Point, Security Isolation, Unified CORS & Observability | Exposes a single external HTTP port (`8080`), routes `/charging-infrastructure/**` and `/routing/**` to internal microservices, blocks `/internal/**` from public access, injects/propagates `X-Trace-Id`, and centralizes CORS policy. |
| **Database per Service** | Yes | Independent Evolvability & Workload Isolation | `charging-infrastructure-service` owns `evroute_charging_infrastructure` (PostGIS catalog & availability), while `routing-service` owns `evroute_routing` (PostGIS + pgRouting road graph & local read-model). No service queries another service's database directly. |
| **Shared Database** | No | Rejected (violates loose coupling) | Road-graph topology (`580k+` nodes, `703k+` edges) and charging station catalogs have distinct schemas, indexing strategies, and scaling characteristics. |
| **Event-Driven / Message Broker** | Yes | Loose Coupling & Asynchronous Data Replication | Apache Kafka (KRaft mode, zero ZooKeeper) decouples `charging-infrastructure-service` writes from `routing-service` reads via versioned domain event topics (`evroute.charging.station-profile.v1`, `evroute.charging.station-availability.v1`). |
| **Transactional Outbox** | Yes | Reliable Event Delivery (At-Least-Once) | `charging-infrastructure-service` persists domain state and outbox events (`public.outbox_events`) in the same local DB transaction. An out-of-transaction relay publishes to Kafka with exponential backoff, preventing dual-write inconsistency and never holding DB locks across network I/O. |
| **CQRS (Materialized Read-Model)** | Yes | Low-Latency Multi-Criteria EV Routing (Zero Runtime HTTP Fan-Out) | `routing-service` consumes Kafka events into its own `routing.station_read_model` table and pre-snaps each station to road-graph nodes (`car_node_id`, `motorcycle_node_id`). Online routing queries (`to-best-station`, `plan-trip`) execute locally against PostGIS + pgRouting with zero synchronous calls to `charging-infrastructure-service`. |
| **Clean Architecture (Ports & Adapters)** | Yes | Domain Purity & Maintainability | Every microservice separates `common`, `domain`, `application`, `infrastructure`, and `presentation`. `domain` and `common` stay 100% pure Java (zero Spring/JPA/Jackson/Kafka dependencies), enforced automatically by ArchUnit tests. |
| **Saga** | No (current scope) | No multi-service distributed write transaction yet | Current write flows stay inside `charging-infrastructure-service` and replicate asynchronously. Saga will be evaluated when booking/reservation or payment services are introduced. |
| **Circuit Breaker** | Not required on hot path | Async CQRS removes synchronous inter-service routing dependency | Because `routing-service` reads from its local read-model instead of calling `charging-infrastructure-service` over HTTP, a charging-service outage does not cascade to route calculation. Gateway timeouts (`3s` connect / `10s` read) protect edge traffic. |
| **Service Registry / Discovery** | No (current scope) | Docker Compose internal DNS suffices | Docker bridge network (`evroute-net`) resolves service hostnames (`charging-infrastructure-service`, `routing-service`, `kafka`) natively without extra infrastructure overhead. |

---

## 2. System Components

| Component | Responsibility | Tech Stack | Port | Exposure |
|-----------|----------------|------------|------|----------|
| **Frontend Client** *(planned)* | Web / mobile EV map UI, station discovery, multi-criteria routing, trip planning | React / Vite (or Mobile) | `3000` / `5173` | Client-side |
| **API Gateway (`gateway`)** | Single public HTTP entry point, path-prefix routing, centralized CORS, JWT verification & RBAC enforcement (`Guest`/`USER`/`ADMIN`), `X-Trace-Id` propagation, `/internal/**` isolation, read-only `/media/**` proxy to MinIO, Swagger UI proxy | Java 21, Spring Boot 4.2, Spring Cloud Gateway Server WebMVC, JJWT | `8080` | Public (`host:8080`) |
| **Charging Infrastructure Service** | Authoritative station catalog, connectors, swap cabinets, pricing, availability, statistics, admin CRUD & station image upload/delete (MinIO), transactional outbox relay, internal snapshot sync | Java 21, Spring Boot 4.2, Spring Data JPA, JDBC, PostGIS, Spring Kafka, MinIO SDK | `5001` | Internal (`evroute-net` only) |
| **Routing Service** | Road-graph routing (`CAR`, `MOTORCYCLE`), `pgr_bdDijkstra`, `1-to-Many pgr_dijkstraCost`, dynamic weighted multi-criteria station ranking, EV battery trip planning, Kafka read-model consumer | Java 21, Spring Boot 4.2, Spring Data JPA, JDBC, PostGIS, pgRouting 4.0, Spring Kafka | `5002` | Internal (`evroute-net` only) |
| **IAM Service** | User & Admin authentication (JWT Access + rotated SHA-256 Refresh Tokens), profile & password management, personal EV vehicles, favorite stations, admin user governance | Java 21, Spring Boot 4.2, Spring Data JPA, JDBC, BCrypt, JJWT | `5003` | Internal (`evroute-net` only) |
| **EVRoute AI Assistant Service** | Natural-language EV assistant with Multi-Provider LLM Failover (Gemini → Groq → OpenRouter), 7 ACL tool-calls to real backend services, GeoJSON payload split (`mapActions` for live map sync), per-IP/user rate limiting, conversation history | Java 21, Spring Boot 4.2, Spring Data JPA, RestClient, Jackson 3 | `5004` | Internal (`evroute-net` only) |
| **MinIO Object Storage** | S3-compatible object storage for station images (bucket `evroute-stations`, persistent volume `evroute-minio-data`) | `pgsty/minio` | `9000` (internal S3) / `9001` (host Console) | S3 internal (`evroute-net`), Console `localhost:9001` |
| **Apache Kafka (KRaft)** | Asynchronous event backbone carrying station profile (compacted) and availability (3-day retention) streams | Apache Kafka `3.9.0` (KRaft, no ZooKeeper) | `29092` (internal) / `9092` (host dev) | Internal + dev localhost |
| **Kafka UI** *(optional `tools` profile)* | Inspect topics, partitions, consumer-group lag, and message payloads during development | `provectuslabs/kafka-ui` | `8090` | Local dev (`--profile tools`) |
| **Charging DB (`evroute_charging_infrastructure`)** | Stores stations, services, connectors, swap capabilities, prices, opening hours, administrative areas, and `public.outbox_events` | PostgreSQL 18 + PostGIS 3.6 | `5432` | Private DB |
| **Routing DB (`evroute_routing`)** | Stores `routing.vehicle_profile`, `routing.road_node` (`580k+`), `routing.road_edge` (`703k+`), `routing.road_edge_profile` (`1.4M+`, `is_main_component`), and `routing.station_read_model` | PostgreSQL 18 + PostGIS 3.6 + pgRouting 4.0 | `5432` | Private DB |
| **IAM DB (`evroute_iam`)** | Stores `users`, `refresh_tokens`, `user_vehicles`, and `user_favorite_stations` | PostgreSQL 18 | `5432` | Private DB |
| **Assistant DB (`evroute_assistant`)** | Stores `conversations` and `chat_messages` (with native JSONB `tool_traces_json`, `map_actions_json`, `suggested_follow_ups_json`) | PostgreSQL 18 | `5432` | Private DB |

---

## 3. Communication

### Inter-Service Communication Matrix

| Value | Meaning |
|-------|---------|
| `REST` | Synchronous HTTP/JSON (RFC 9457 `ProblemDetails` on errors, `X-Trace-Id` header) |
| `async/event` | Asynchronous domain events via Apache Kafka (`x-async-events` in OpenAPI specs) |
| `TCP` | Direct PostgreSQL JDBC connection (strictly service → its own database) |
| `—` | No direct communication |

| From \ To | API Gateway | Charging Service | Routing Service | Kafka Broker | Charging DB | Routing DB |
|-----------|-------------|------------------|-----------------|--------------|-------------|------------|
| **Frontend / Client** | `REST` | `—` | `—` | `—` | `—` | `—` |
| **API Gateway** | `—` | `REST` | `REST` | `—` | `—` | `—` |
| **Charging Service** | `—` | `—` | `—` | `async/event` (publish) | `TCP` | `—` |
| **Routing Service** | `—` | `—` | `—` | `async/event` (consume) | `—` | `TCP` |

**Communication invariants:**
- External clients **never** call `:5001` or `:5002` directly in container deployments; all external traffic enters through API Gateway (`:8080`).
- `/internal/**` endpoints (such as `POST /internal/v1/sync/stations/publish-all` for initial/recovery snapshot backfill) are **never** routed by the Gateway and are callable only inside the private network.
- `routing-service` performs **zero** runtime HTTP calls to `charging-infrastructure-service` during route calculation.

### Gateway Route Table

| Public Path (on `:8080`) | Target Upstream | Forwarded Path | Notes |
|--------------------------|-----------------|----------------|-------|
| `/charging-infrastructure/api/**` | `charging-infrastructure-service:5001` | `/api/**` | `StripPrefix=1`, centralized CORS |
| `/charging-infrastructure/swagger-ui/**`, `/v3/api-docs/**` | `charging-infrastructure-service:5001` | `/swagger-ui/**`, `/v3/api-docs/**` | Rewritten with `X-Forwarded-Prefix` |
| `/routing/api/**` | `routing-service:5002` | `/api/**` | `StripPrefix=1`, centralized CORS |
| `/routing/swagger-ui/**`, `/v3/api-docs/**` | `routing-service:5002` | `/swagger-ui/**`, `/v3/api-docs/**` | Rewritten with `X-Forwarded-Prefix` |
| `/iam/api/**` | `iam-service:5003` | `/api/**` | `StripPrefix=1`, JWT RBAC (`/users/me/**` → auth, `/admin/**` → `ADMIN`) |
| `/iam/swagger-ui/**`, `/v3/api-docs/**` | `iam-service:5003` | `/swagger-ui/**`, `/v3/api-docs/**` | Rewritten with `X-Forwarded-Prefix` |
| `/assistant/api/**` | `ai-assistant-service:5004` | `/api/**` | `StripPrefix=1`, `45s` read-timeout, Guest+User on `/chat`, Auth required on `/conversations/**` |
| `/assistant/swagger-ui/**`, `/v3/api-docs/**` | `ai-assistant-service:5004` | `/swagger-ui/**`, `/v3/api-docs/**` | Rewritten with `X-Forwarded-Prefix` |
| `/media/**` *(GET, HEAD only)* | `minio:9000` | `/evroute-stations/**` | Public read-only station media proxy (`StripPrefix=1`, `PrefixPath=/evroute-stations`, strips `Authorization` & `Origin`) |
| `/internal/**` *(any prefix)* | *Blocked* | *403 Forbidden* | Never exposed externally |

---

## 4. Architecture Diagrams

### 4.1 System Context

```mermaid
flowchart LR
    driver["EV Driver\n(Web / Mobile App)"]
    admin["Station / Operations Admin"]

    subgraph evroute["EVRoute Platform"]
        gateway["API Gateway (:8080)"]
        charging["Charging Infrastructure Service (:5001)"]
        routing["Routing Service (:5002)"]
    end

    osm["OSM Road Network Data\n(Offline Graph Import)"]

    driver -->|"HTTPS / REST\nSearch stations, route, plan EV trip"| gateway
    admin -->|"HTTPS / REST\nManage stations & availability"| gateway
    gateway -->|"HTTP / REST"| charging
    gateway -->|"HTTP / REST"| routing
    osm -.->|"Offline SQL / Graph Build"| routing
```

### 4.2 Container & Deployment View (Docker Compose `evroute-net`)

```mermaid
flowchart TB
    client["Browser / Mobile / Swagger UI"]

    subgraph docker["Docker Network: evroute-net"]
        gw["API Gateway\nSpring Cloud Gateway WebMVC\nHost :8080 -> Container :8080"]

        cs["Charging Infrastructure Service\nSpring Boot 4.2 (Internal :5001)\nOutbox Relay + REST API"]

        rs["Routing Service\nSpring Boot 4.2 (Internal :5002)\npgRouting + Multi-Criteria Scorer\n+ Kafka Read-Model Consumer"]

        kafka["Apache Kafka 3.9.0 (KRaft)\nInternal kafka:29092\nTopics:\n- evroute.charging.station-profile.v1\n- evroute.charging.station-availability.v1"]

        kui["Kafka UI (Optional tools profile)\nHost :8090"]
    end

    subgraph pg["PostgreSQL 18 Server (Database per Service)"]
        db_cs[("evroute_charging_infrastructure\nPostGIS 3.6\nstations, capabilities, prices,\noutbox_events")]
        db_rs[("evroute_routing\nPostGIS 3.6 + pgRouting 4.0\nroad_node, road_edge, road_edge_profile,\nstation_read_model")]
    end

    client -->|"HTTP / REST + X-Trace-Id"| gw
    gw -->|"/charging-infrastructure/api/**"| cs
    gw -->|"/routing/api/**"| rs

    cs -->|"JDBC / TCP (Read & Write)"| db_cs
    rs -->|"JDBC / TCP (Graph & Read-Model)"| db_rs

    cs -->|"Outbox Relay -> Publish\nKey = stationId"| kafka
    kafka -->|"Consumer Group:\nrouting-service-station-sync"| rs
    kui -.->|"Inspect (dev)"| kafka
```

### 4.3 Event-Driven CQRS Sync & Zero-HTTP Online Routing Flow

```mermaid
sequenceDiagram
    autonumber
    participant Admin as Admin / Telemetry
    participant GW as API Gateway (:8080)
    participant CS as Charging Service (:5001)
    participant CSDB as evroute_charging_infrastructure
    participant Kafka as Kafka (KRaft)
    participant RS as Routing Service (:5002)
    participant RSDB as evroute_routing

    rect rgb(240, 248, 255)
        Note over Admin,RSDB: Asynchronous Write & Read-Model Synchronization
        Admin->>GW: PATCH /charging-infrastructure/api/v1/admin/stations/{id}/availability
        GW->>CS: Forward request + X-Trace-Id
        CS->>CSDB: BEGIN TX: update availability + INSERT outbox_events -> COMMIT
        CS-->>Admin: 200 OK (updated availability)
        CS->>CSDB: OutboxKafkaRelay polls PENDING rows (no TX across network)
        CS->>Kafka: Produce station-availability.v1 (key = stationId)
        CS->>CSDB: Mark outbox row PUBLISHED
        Kafka-->>RS: Deliver event to group routing-service-station-sync
        RS->>RSDB: Idempotent & monotonic upsert into routing.station_read_model\n(+ GiST KNN pre-snap car_node_id / motorcycle_node_id on profile changes)
    end

    rect rgb(245, 255, 245)
        Note over Admin,RSDB: Online Routing (Zero HTTP Calls to Charging Service)
        Admin->>GW: POST /routing/api/v1/routes/to-best-station
        GW->>RS: Forward request + X-Trace-Id
        RS->>RSDB: 1) GiST KNN snap origin -> road node (is_main_component = true)
        RS->>RSDB: 2) Filter eligible stations from routing.station_read_model
        RS->>RSDB: 3) 1-to-Many pgr_dijkstraCost (origin -> candidate station nodes)
        RS->>RS: 4) MultiCriteriaStationScorer (normalized weights + UNKNOWN handling)
        RS->>RSDB: 5) Fetch route geometry for top-K ranked stations
        RS-->>Admin: 200 OK (recommendations + scoreBreakdown + GeoJSON)
    end
```

---

## 5. Deployment

### Local Containerized Deployment (`docker-compose.yml`)

1. Copy `.env.example` to `.env` at the repository root and configure database credentials (`CHARGING_DB_PASSWORD`, `ROUTING_DB_PASSWORD`).
2. Start core infrastructure and services:
   ```bash
   docker compose up --build -d
   ```
3. *(Optional)* Start Kafka UI (`http://localhost:8090`) for topic inspection:
   ```bash
   docker compose --profile tools up -d
   ```
4. Access APIs and interactive Swagger documentation exclusively via the API Gateway (`http://localhost:8080`):
   - Charging Swagger UI: `http://localhost:8080/charging-infrastructure/swagger-ui/index.html`
   - Routing Swagger UI: `http://localhost:8080/routing/swagger-ui/index.html`
   - IAM Swagger UI: `http://localhost:8080/iam/swagger-ui/index.html`
   - Station Media Proxy (read-only): `http://localhost:8080/media/stations/{stationId}/{file}`
   - MinIO Web Console (local admin): `http://localhost:9001`
   - Gateway Health: `http://localhost:8080/health`

**Operational Notes:**
- Inside `evroute-net`, containers communicate via Compose service DNS names (`charging-infrastructure-service:5001`, `routing-service:5002`, `kafka:29092`), never `localhost`.
- Both backend microservices expose only internal Docker ports (`expose`) without publishing host ports, guaranteeing that external traffic cannot bypass the API Gateway.
- Database migrations are stored versioned under each service's `src/main/resources/db/migration/` directory.
  Charging and Routing run Flyway before Hibernate validation. Existing databases require an explicit,
  audited baseline; empty databases use the reviewed B3/B2 schema baselines. Catalog/road-graph rows
  are imported separately. See [database migration operations](operations/database-migrations.md).

---

## 6. API & Async Event Specifications

Each service's REST contract and Kafka event contract (`x-async-events`) are maintained as the single source of truth under `docs/api-specs/`:

| Service | Specification File | Highlights |
|---------|--------------------|------------|
| **Charging Infrastructure Service** | [`docs/api-specs/charging-infrastructure-service.yaml`](api-specs/charging-infrastructure-service.yaml) | 15 REST endpoints (discovery, map pins, nearby PostGIS, detail, availability, statistics, admin CRUD, internal snapshot sync) + Kafka producer schemas (`station-profile.v1`, `station-availability.v1`) |
| **Routing Service** | [`docs/api-specs/routing-service.yaml`](api-specs/routing-service.yaml) | 5 REST endpoints (`health`, `vehicle-profiles`, `routes/point-to-point`, `routes/to-best-station`, `routes/plan-trip`) + Kafka consumer contract (`routing-service-station-sync`) |
| **IAM Service** | [`docs/api-specs/iam-service.yaml`](api-specs/iam-service.yaml) | Auth (`register`, `login`, `refresh`, `logout`, `logout-all`), user profile & password, personal EV vehicles, favorite stations, and ADMIN user governance |
