# MediStock — Smart Pharmacy Inventory Management System

**Sprint Progress: Day 2 of 5 — Medicine Catalog, Batch-Level Stock Model, Expiry & Low-Stock Queries, and Seed Data**

MediStock is a full-stack pharmacy inventory management system built with **Spring Boot 3.5 (Java 21)**, **React 18 + Vite 6 + Tailwind CSS v4**, and **Supabase (Managed PostgreSQL)**.

---

## Sprint Progress Tracker

| Day | Phase | Status |
| --- | --- | --- |
| **Day 1** | Foundations, Supabase PostgreSQL connection, CORS, Global Error Handler, `Category` & `Supplier` CRUD, React health shell | **Completed** |
| **Day 2** | `Medicine`, `MedicineBatch`, `BatchStatus`, stock/expiry/low-stock repository queries, catalog & batch APIs, idempotent `DataSeeder` | **Completed** |
| **Day 3** | Purchases, FEFO sales transactions, automatic `totalStock` sync, `@Scheduled` expiry check & alert APIs | Upcoming |
| **Day 4** | React operational screens (`/medicines`, `/suppliers`, `/purchases`, `/sales`) | Upcoming |
| **Day 5** | Dashboard KPIs, QA smoke tests & deployment | Upcoming |

---

## Workspace Structure

```text
MediStock/
├── medistock-backend/          # Spring Boot 3.5.10 REST API (Java 21, Maven)
│   ├── src/main/java/com/medistock/
│   │   ├── MedistockApplication.java   # @EnableScheduling ready for Day 3
│   │   ├── config/
│   │   │   ├── CorsConfig.java         # Allows http://localhost:5173
│   │   │   └── DataSeeder.java         # Idempotent CommandLineRunner (@Profile("!test"))
│   │   ├── controller/
│   │   │   ├── HealthController.java
│   │   │   ├── CategoryController.java
│   │   │   ├── SupplierController.java
│   │   │   ├── MedicineController.java
│   │   │   └── BatchController.java
│   │   ├── dto/                        # Category, Supplier, Medicine & Batch Request/Response DTOs
│   │   ├── entity/                     # Category, Supplier, Medicine, MedicineBatch, BatchStatus
│   │   ├── exception/                  # GlobalExceptionHandler, ErrorResponse, custom exceptions
│   │   ├── repository/                 # JPA repositories + stock/expiry/search queries
│   │   └── service/                    # Transactional business logic
│   ├── src/main/resources/application.yml
│   ├── src/test/                       # MockMvc slice + full-stack integration tests (H2)
│   ├── .env.example
│   └── pom.xml
└── medistock-frontend/         # React 18 + Vite 6 + Tailwind CSS v4
    ├── src/api/client.js       # Axios instance + error interceptor
    ├── src/App.jsx             # Health check shell (UP / DOWN)
    ├── src/index.css           # Tailwind CSS import
    ├── .env.example
    └── package.json
```

---

## What Was Built

### Day 1 — Foundations & Master Data
- Spring Boot `3.5.10` (Java 21) connected to **Supabase PostgreSQL** via `${DB_URL}`, `${DB_USERNAME}`, and `${DB_PASSWORD}` (`ddl-auto: update`, `open-in-view: false`, SSL-ready pooler URL).
- `CorsConfig` allowing `http://localhost:5173` (configurable via `CORS_ALLOWED_ORIGINS`) for `GET`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`.
- `GlobalExceptionHandler` returning standardized JSON errors (`timestamp`, `status`, `error`, `message`, `fieldErrors`, `path`) for `400`, `404`, `409`, and `500`.
- Full DTO-backed CRUD for `Category` (`categories`) and `Supplier` (`suppliers`, with optional `?search=` and blank email normalization to `null`).
- `GET /api/health` returning `{"status":"UP","service":"MediStock API"}`.
- React + Vite + Axios + Tailwind CSS v4 frontend shell verifying live backend health (`UP` / `DOWN`) and CORS.

### Day 2 — Medicine Catalog, Batch Model, Alerts & Seed Data
- **Entities & Enum** (`com.medistock.entity`):
  - `BatchStatus` enum (`ACTIVE`, `EXPIRED`, `DEPLETED`), persisted with `@Enumerated(EnumType.STRING)`.
  - `Medicine` (`medicines` table): `@ManyToOne` to `Category`, unique `name`, `genericName`, `manufacturer`, `unitPrice` (`DECIMAL(10,2)`), `reorderLevel` (default `10`), `totalStock` (default `0`, synced from `ACTIVE` batches only), timestamps.
  - `MedicineBatch` (`medicine_batches` table): `@ManyToOne` to `Medicine`, unique `batchNumber`, `quantityAvailable`, `manufacturingDate`, `expiryDate`, `purchasePrice`, `sellingPrice`, `status`, timestamps.
- **DTOs** (`com.medistock.dto`):
  - `MedicineRequest` / `MedicineResponse` (includes `categoryId`, `categoryName`, and computed `lowStock`).
  - `MedicineBatchRequest` / `MedicineBatchResponse` (includes `medicineId`, `medicineName`, and computed `daysUntilExpiry`).
- **Repository Queries** (`com.medistock.repository`):
  - `MedicineRepository`: `findByNameContainingIgnoreCaseOrGenericNameContainingIgnoreCase`, `findByCategoryId`, `findLowStockMedicines` (`totalStock <= reorderLevel ORDER BY totalStock ASC`).
  - `MedicineBatchRepository`: `findByMedicineIdOrderByExpiryDateAsc`, `findByMedicineIdAndStatusOrderByExpiryDateAsc`, `findByExpiryDateBeforeAndStatus`, `findByExpiryDateBetweenAndStatusOrderByExpiryDateAsc`, `existsByBatchNumberIgnoreCase`, `existsByMedicineId`, `findByStatusOrderByExpiryDateAsc`.
- **Services** (`com.medistock.service`):
  - `MedicineService`: filtering by `?search=` and/or `?categoryId=`, unique name validation (`409`), missing category/medicine handling (`404`), delete conflict guard (`409` if linked batches exist), low-stock query.
  - `MedicineBatchService`: `@Transactional` batch creation enforcing `manufacturingDate <= expiryDate` (`400`), `expiryDate < today` → `EXPIRED` (excluded from `totalStock`), `quantityAvailable == 0` → `DEPLETED`, otherwise `ACTIVE` and increments `medicine.totalStock`.
- **Idempotent Seeder** (`com.medistock.config.DataSeeder`, `@Profile("!test")`):
  - Runs only when `categoryRepository.count() == 0` so restarts never duplicate data.
  - Seeds **3 categories**, **2 suppliers**, **5 medicines**, and **6 batches**:
    - Healthy batches (`12+` months): `PCM-2026-01`, `AMX-2026-01`, `AZI-2026-01`, `VTD-2026-01`
    - Expiring soon (`+15` days, `ACTIVE`): `AMX-2026-02`
    - Already expired (`-45` days, `EXPIRED`): `IBU-2025-01`
    - Low-stock medicines (`totalStock <= reorderLevel`): `Ibuprofen 400mg` (`0 <= 20`), `Azithromycin 250mg` (`12 <= 30`)

---

## REST API Reference

### Day 1 — Health & Master Data
| Method | Endpoint | Description | Status Codes |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Backend health & CORS check | `200` |
| `GET` | `/api/categories` | List all categories | `200` |
| `GET` | `/api/categories/{id}` | Get category by ID | `200`, `400`, `404` |
| `POST` | `/api/categories` | Create a category | `201`, `400`, `409` |
| `PUT` | `/api/categories/{id}` | Update a category | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/categories/{id}` | Delete a category | `204`, `404` |
| `GET` | `/api/suppliers` | List suppliers (optional `?search=`) | `200` |
| `GET` | `/api/suppliers/{id}` | Get supplier by ID | `200`, `400`, `404` |
| `POST` | `/api/suppliers` | Create a supplier | `201`, `400`, `409` |
| `PUT` | `/api/suppliers/{id}` | Update a supplier | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/suppliers/{id}` | Delete a supplier | `204`, `404` |

### Day 2 — Medicines, Batches & Stock Alerts
| Method | Endpoint | Description | Status Codes |
| --- | --- | --- | --- |
| `GET` | `/api/medicines` | List medicines (optional `?search=`, `?categoryId=`) | `200` |
| `GET` | `/api/medicines/{id}` | Get medicine by ID | `200`, `400`, `404` |
| `POST` | `/api/medicines` | Create a medicine (`totalStock: 0`) | `201`, `400`, `404`, `409` |
| `PUT` | `/api/medicines/{id}` | Update a medicine | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/medicines/{id}` | Delete a medicine (blocked if batches exist) | `204`, `404`, `409` |
| `GET` | `/api/medicines/{id}/batches` | List batches ordered by `expiryDate ASC` (optional `?status=`) | `200`, `400`, `404` |
| `POST` | `/api/medicines/{id}/batches` | Add a batch & sync `totalStock` if `ACTIVE` | `201`, `400`, `404`, `409` |
| `GET` | `/api/batches/low-stock` | Medicines where `totalStock <= reorderLevel` | `200` |
| `GET` | `/api/batches/expiring?days=30` | `ACTIVE` batches expiring between today and `today + days` | `200`, `400` |
| `GET` | `/api/batches/expired` | Batches with status `EXPIRED` | `200` |

---

## Running Locally

### 1. Backend (Supabase PostgreSQL Pooler)
```powershell
cd medistock-backend
$env:DB_URL = "jdbc:postgresql://aws-0-<REGION>.pooler.supabase.com:6543/postgres?prepareThreshold=0&sslmode=require"
$env:DB_USERNAME = "postgres.<YOUR-PROJECT-REF>"
$env:DB_PASSWORD = '<YOUR-SUPABASE-DB-PASSWORD>'
mvn spring-boot:run
```
On first startup against an empty database, Hibernate creates `categories`, `suppliers`, `medicines`, and `medicine_batches`, and `DataSeeder` inserts the sample records once.

### 2. Automated Tests (No Supabase Required)
Runs all Day 1 & Day 2 unit, MockMvc slice, and full-stack integration tests against H2 in PostgreSQL compatibility mode:
```powershell
cd medistock-backend
mvn test
```

### 3. Frontend
```powershell
cd medistock-frontend
copy .env.example .env
npm install
npm run dev
```
Open `http://localhost:5173` and verify the health banner shows **`UP`** (`Connected to MediStock API`).

---

## Verification Status
- **Automated backend suite (`mvn test`)**: `19/19` passing (`HealthControllerTest`, `CategoryControllerTest`, `SupplierControllerTest`, `MedistockApiIntegrationTest`, `MedicineAndBatchIntegrationTest`).
- **Frontend build (`vite build`)**: passing (`87` modules).
- **Live Supabase verification**: All 4 tables (`categories`, `suppliers`, `medicines`, `medicine_batches`) created and seeded (`3`, `2`, `5`, `6` rows), and Day 1 + Day 2 GET/alert endpoints verified against live Supabase PostgreSQL.

---

## Day 2 `curl` Verification Commands
*(In Windows PowerShell, use `curl.exe` instead of `curl`.)*

```bash
# 1. Create a medicine (201 Created, totalStock: 0)
curl -i -X POST http://localhost:8080/api/medicines \
  -H "Content-Type: application/json" \
  -d '{"name":"Cetirizine 10mg","genericName":"Cetirizine Hydrochloride","manufacturer":"Cipla","categoryId":2,"unitPrice":35.00,"reorderLevel":15}'

# 2. Search medicines by name or generic name (200 OK)
curl -i "http://localhost:8080/api/medicines?search=para"

# 3. Add a batch to a medicine (201 Created, updates totalStock if ACTIVE)
curl -i -X POST http://localhost:8080/api/medicines/1/batches \
  -H "Content-Type: application/json" \
  -d '{"batchNumber":"PCM-2026-02","quantityAvailable":50,"manufacturingDate":"2026-02-01","expiryDate":"2028-02-01","purchasePrice":18.00,"sellingPrice":25.00}'

# 4. Low-stock medicines (200 OK)
curl -i http://localhost:8080/api/batches/low-stock

# 5. Expiring-soon ACTIVE batches (200 OK)
curl -i "http://localhost:8080/api/batches/expiring?days=30"

# 6. Expired batches (200 OK)
curl -i http://localhost:8080/api/batches/expired
```

---

## Scope Guardrails
Intentionally **not** yet implemented (scheduled for Day 3+):
- `Purchase` and `Sale` transaction tables / FEFO deduction flows
- `@Scheduled` midnight expiry job
- Authentication / JWT security
- Full Day 4 operational frontend screens
