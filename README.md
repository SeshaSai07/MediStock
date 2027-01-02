# MediStock — Smart Pharmacy Inventory Management System

**Sprint Progress: Day 3 of 5 — Purchases, FEFO Sales Deduction, Automated Stock Sync & Scheduled Expiry Detection**

MediStock is a full-stack pharmacy inventory management system built with **Spring Boot 3.5 (Java 21)**, **React 18 + Vite 6 + Tailwind CSS v4**, and **Supabase (Managed PostgreSQL)**.

> **Backend milestone complete:** As of Day 3, the backend is feature-complete for Day 4's React operational UI screens.

---

## Sprint Progress Tracker

| Day | Phase | Status |
| --- | --- | --- |
| **Day 1** | Foundations, Supabase PostgreSQL connection, CORS, Global Error Handler, `Category` & `Supplier` CRUD, React health shell | **Completed** |
| **Day 2** | `Medicine`, `MedicineBatch`, `BatchStatus`, stock/expiry/low-stock queries, catalog & batch APIs, idempotent `DataSeeder` | **Completed** |
| **Day 3** | `Purchase` / `Sale` transactions, FEFO deduction, `@Scheduled` expiry check (`ExpiryAlertScheduler`), unified `/api/alerts/*` APIs | **Completed** |
| **Day 4** | React operational screens (`/medicines`, `/suppliers`, `/purchases`, `/sales`) | Upcoming |
| **Day 5** | Dashboard KPIs, QA smoke tests & deployment | Upcoming |

---

## Workspace Structure

```text
MediStock/
├── medistock-backend/          # Spring Boot 3.5.10 REST API (Java 21, Maven)
│   ├── src/main/java/com/medistock/
│   │   ├── MedistockApplication.java   # @EnableScheduling active
│   │   ├── config/
│   │   │   ├── CorsConfig.java         # Allows http://localhost:5173
│   │   │   └── DataSeeder.java         # Idempotent CommandLineRunner (@Profile("!test"))
│   │   ├── controller/
│   │   │   ├── HealthController.java
│   │   │   ├── CategoryController.java
│   │   │   ├── SupplierController.java
│   │   │   ├── MedicineController.java
│   │   │   ├── BatchController.java
│   │   │   ├── PurchaseController.java
│   │   │   ├── SaleController.java
│   │   │   └── AlertController.java
│   │   ├── dto/                        # Category, Supplier, Medicine, Batch, Purchase, Sale & Alert DTOs
│   │   ├── entity/                     # Category, Supplier, Medicine, MedicineBatch, BatchStatus,
│   │   │                               # Purchase, PurchaseItem, Sale, SaleItem, PaymentMethod
│   │   ├── exception/                  # GlobalExceptionHandler, ErrorResponse, InsufficientStockException
│   │   ├── repository/                 # JPA repositories + FEFO/expiry/search/order queries
│   │   ├── scheduler/
│   │   │   └── ExpiryAlertScheduler.java  # Daily midnight cron + manual trigger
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
- Full DTO-backed CRUD for `Category` (`categories`) and `Supplier` (`suppliers`, with optional `?search=`).
- `GET /api/health` + React + Vite + Axios + Tailwind CSS v4 health check shell (`UP` / `DOWN`).

### Day 2 — Medicine Catalog, Batch Model, Alerts & Seed Data
- `BatchStatus` (`ACTIVE`, `EXPIRED`, `DEPLETED` stored as `STRING`), `Medicine` (`medicines`), and `MedicineBatch` (`medicine_batches`).
- Catalog CRUD with `?search=` & `?categoryId=`, batch creation with status/stock sync, delete conflict guard (`409` if linked batches exist), and `/api/batches/{low-stock,expiring,expired}` endpoints.
- Idempotent `DataSeeder` (`@Profile("!test")`) seeding **3 categories**, **2 suppliers**, **5 medicines**, and **6 batches** only when `categoryRepository.count() == 0` (healthy, expiring-soon, expired, and low-stock scenarios).

### Day 3 — Purchases, FEFO Sales, Scheduler & Unified Alerts
- **Entities & Enum**:
  - `PaymentMethod` enum (`CASH`, `CARD`, `UPI`).
  - `Purchase` (`purchases`) & `PurchaseItem` (`purchase_items`) linked to `Supplier`, `Medicine`, and `MedicineBatch` (`cascade = ALL, orphanRemoval = true`).
  - `Sale` (`sales`) & `SaleItem` (`sale_items`) linked to `Medicine` and `MedicineBatch` (`cascade = ALL, orphanRemoval = true`).
- **Exception Handling**:
  - `InsufficientStockException` mapped to **`400 Bad Request`** (`error: "Insufficient Stock"`) in `GlobalExceptionHandler`.
- **Transactional Automation**:
  - `PurchaseService`: validates supplier/medicine (`404`), unique invoice & batch numbers incl. intra-request duplicates (`409`), non-past expiry dates (`400`); creates `ACTIVE` `MedicineBatch` rows, computes `subtotal` & `totalAmount` server-side, and increments `medicine.totalStock`.
  - `SaleService`: generates unique `RCP-yyyyMMdd-XXXX` receipt numbers; deducts strictly via **FEFO** (`findByMedicineIdAndStatusOrderByExpiryDateAsc`, filtering out `expiryDate < today` and empty batches); marks exhausted batches `DEPLETED`; records one `SaleItem` per touched batch with `batchNumber`; decrements `medicine.totalStock`; rolls back atomically on `InsufficientStockException`.
  - `ExpiryAlertScheduler`: `@Scheduled(cron = "0 0 0 * * ?")` + `@Transactional int markExpiredBatches()` marks past-date `ACTIVE` batches as `EXPIRED` and subtracts their quantity from `medicine.totalStock` (`Math.max(0, ...)`).
  - `AlertService`: powers `/api/alerts/summary` (`totalMedicines`, `totalStockValue`, `lowStockCount`, `expiringSoonCount`, `expiredCount`), `/low-stock`, `/expiring?days=30`, `/expired`, and `/run-expiry-check`.

---

## REST API Reference

### Day 1 — Health & Master Data
| Method | Endpoint | Description | Status Codes |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Backend health & CORS check | `200` |
| `GET/POST` | `/api/categories` | List / create categories | `200`, `201`, `400`, `409` |
| `GET/PUT/DELETE` | `/api/categories/{id}` | Get / update / delete category | `200`, `204`, `400`, `404`, `409` |
| `GET/POST` | `/api/suppliers` | List (optional `?search=`) / create suppliers | `200`, `201`, `400`, `409` |
| `GET/PUT/DELETE` | `/api/suppliers/{id}` | Get / update / delete supplier | `200`, `204`, `400`, `404`, `409` |

### Day 2 — Medicines & Batches
| Method | Endpoint | Description | Status Codes |
| --- | --- | --- | --- |
| `GET/POST` | `/api/medicines` | List (`?search=`, `?categoryId=`) / create medicine (`totalStock: 0`) | `200`, `201`, `400`, `404`, `409` |
| `GET/PUT/DELETE` | `/api/medicines/{id}` | Get / update / delete medicine (`409` if batches exist) | `200`, `204`, `400`, `404`, `409` |
| `GET/POST` | `/api/medicines/{id}/batches` | List (`?status=`, ordered `expiryDate ASC`) / add batch | `200`, `201`, `400`, `404`, `409` |
| `GET` | `/api/batches/low-stock` | Medicines where `totalStock <= reorderLevel` | `200` |
| `GET` | `/api/batches/expiring?days=30` | `ACTIVE` batches expiring within next `days` | `200`, `400` |
| `GET` | `/api/batches/expired` | Batches with status `EXPIRED` | `200` |

### Day 3 — Purchases, Sales (FEFO) & Alerts
| Method | Endpoint | Description | Status Codes |
| --- | --- | --- | --- |
| `POST` | `/api/purchases` | Record supplier purchase, create `ACTIVE` batches, sync stock | `201`, `400`, `404`, `409` |
| `GET` | `/api/purchases` | List purchases newest first (optional `?supplierId=`) | `200` |
| `GET` | `/api/purchases/{id}` | Get purchase with full item details | `200`, `404` |
| `POST` | `/api/sales` | Record FEFO sale (`RCP-yyyyMMdd-XXXX`), atomic rollback on short stock | `201`, `400`, `404` |
| `GET` | `/api/sales` | List sales newest first | `200` |
| `GET` | `/api/sales/{id}` | Get sale receipt with deducted `batchNumber` breakdown | `200`, `404` |
| `GET` | `/api/alerts/summary` | KPI counts (`totalMedicines`, `totalStockValue`, alert counts) | `200` |
| `GET` | `/api/alerts/low-stock` | Medicines where `totalStock <= reorderLevel` | `200` |
| `GET` | `/api/alerts/expiring?days=30` | `ACTIVE` batches expiring within next `days` | `200`, `400` |
| `GET` | `/api/alerts/expired` | Batches with status `EXPIRED` | `200` |
| `POST` | `/api/alerts/run-expiry-check` | Runs expiry scheduler immediately (`{"newlyExpiredBatches": N}`) | `200` |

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

### 2. Automated Tests (No Supabase Required)
Runs all Day 1–3 tests against H2 in PostgreSQL compatibility mode:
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

---

## Verification Status
- **Automated backend suite (`mvn test`)**: `22/22` passing across 6 suites (`HealthControllerTest`, `CategoryControllerTest`, `SupplierControllerTest`, `MedistockApiIntegrationTest`, `MedicineAndBatchIntegrationTest`, `Day3TransactionsAndAlertsIntegrationTest`).
- **Live Supabase verification**: All **8 tables** created (`categories`, `suppliers`, `medicines`, `medicine_batches`, `purchases`, `purchase_items`, `sales`, `sale_items`), `DataSeeder` confirmed idempotent on restart, and end-to-end Purchase (`INV-101` → batch `B-201`), FEFO Sale (`RCP-20261231-NYGH` deducting `B-201` before `PCM-2026-01`), `400 Insufficient Stock`, manual expiry check, and `/api/alerts/summary` KPIs verified live.

---

## Day 3 `curl` Verification Commands
*(In Windows PowerShell, use `curl.exe` instead of `curl`.)*

```bash
# 1. Record a purchase (201 Created, auto-creates batch & increments totalStock)
curl -i -X POST http://localhost:8080/api/purchases \
  -H "Content-Type: application/json" \
  -d '{"supplierId":1,"invoiceNumber":"INV-101","purchaseDate":"2026-12-31","items":[{"medicineId":1,"batchNumber":"B-201","quantity":50,"unitPurchasePrice":15.00,"sellingPrice":22.00,"expiryDate":"2028-01-15"}]}'

# 2. Record a FEFO sale (201 Created, shows deducted batchNumber(s) & receiptNumber)
curl -i -X POST http://localhost:8080/api/sales \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Anil","customerPhone":"9876543210","paymentMethod":"UPI","items":[{"medicineId":1,"quantity":12}]}'

# 3. Trigger insufficient-stock error (400 Bad Request, full transaction rollback)
curl -i -X POST http://localhost:8080/api/sales \
  -H "Content-Type: application/json" \
  -d '{"customerName":"Test","paymentMethod":"CASH","items":[{"medicineId":1,"quantity":99999}]}'

# 4. Run manual expiry check (200 OK -> {"newlyExpiredBatches": N})
curl -i -X POST http://localhost:8080/api/alerts/run-expiry-check

# 5. Fetch alert KPI summary (200 OK)
curl -i http://localhost:8080/api/alerts/summary
```

---

## Upcoming Scope
- **Day 4**: React operational UI screens (`/medicines`, `/suppliers`, `/purchases`, `/sales` POS cart with live stock validation)
- **Day 5**: KPI dashboard, QA smoke tests, Docker/deployment configs

> Backend Render deployment guide (Supabase PostgreSQL + Google AI Studio CORS): see [RENDER_DEPLOY.md](RENDER_DEPLOY.md).
