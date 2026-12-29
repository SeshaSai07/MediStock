# MediStock — Smart Pharmacy Inventory Management System

**Sprint Progress: Day 1 of 5 — Foundations & Master Data Setup**

MediStock is a full-stack pharmacy inventory management system built with **Spring Boot 3.5 (Java 21)**, **React + Vite**, and **PostgreSQL**.

Day 1 establishes the independent backend/frontend workspace structure, database configuration, CORS policy, structured error handling, automated tests, and full CRUD REST APIs for **Category** and **Supplier** master data.

---

## Workspace Structure

```text
MediStock/
├── medistock-backend/          # Spring Boot 3.5.10 REST API (Java 21, Maven)
│   ├── src/main/java/com/medistock/
│   │   ├── MedistockApplication.java
│   │   ├── config/CorsConfig.java
│   │   ├── controller/         # CategoryController, SupplierController
│   │   ├── dto/                # Request/Response DTOs
│   │   ├── entity/             # Category, Supplier JPA entities
│   │   ├── exception/          # GlobalExceptionHandler, ErrorResponse, custom exceptions
│   │   ├── repository/         # CategoryRepository, SupplierRepository
│   │   └── service/            # CategoryService, SupplierService
│   ├── src/main/resources/application.yml
│   ├── src/test/               # Unit, MockMvc slice, and full-stack integration tests (H2)
│   ├── .env.example
│   └── pom.xml
└── medistock-frontend/         # React 18 + Vite 6 client
    ├── src/api/client.js       # Axios client reading VITE_API_URL
    ├── src/components/Layout.jsx
    ├── src/pages/HomePage.jsx  # Day 1 connectivity & CORS check
    ├── src/pages/PlaceholderPage.jsx
    ├── .env.example
    └── package.json
```

---

## What Was Built on Day 1

### Backend (`medistock-backend/`)
- Maven Spring Boot `3.5.10` project targeting **Java 21** with Spring Web, Spring Data JPA, Jakarta Bean Validation, Lombok, and PostgreSQL driver (`mysql-connector-j` documented as a commented alternative).
- Environment-driven configuration in `src/main/resources/application.yml` (`SERVER_PORT`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER`, `JPA_DDL_AUTO`, `JPA_SHOW_SQL`, `CORS_ALLOWED_ORIGINS`) with `.env.example`.
- `CorsConfig` allowing `GET`, `POST`, `PUT`, `DELETE`, and `OPTIONS` on `/api/**` from `http://localhost:5173` (and comma-separated custom origins).
- `GlobalExceptionHandler` returning structured JSON errors (`timestamp`, `status`, `error`, `message`, `path`, optional `fieldErrors`) for `400`, `404`, `409`, and `500`.
- Full DTO-backed CRUD APIs (JPA entities are not exposed directly from controllers):
  - **Category** (`categories` table): `id`, `name` (required, unique case-insensitively, max 100), `description` (optional, max 255), `createdAt`, `updatedAt`.
  - **Supplier** (`suppliers` table): `id`, `name` (required, max 150), `contactPerson` (optional, max 150), `phone` (required, max 30), `email` (optional, valid email, unique when non-null; blank/whitespace values normalized to `null`), `address` (optional), `createdAt`, `updatedAt`.
- **Automated Tests (23 passing)**:
  - `CategoryServiceTest` & `SupplierServiceTest` (unit tests)
  - `CategoryControllerTest` & `SupplierControllerTest` (`@WebMvcTest` MockMvc slice tests incl. CORS preflight)
  - `MedistockApiIntegrationTest` (`@SpringBootTest(webEnvironment = RANDOM_PORT)` with test-scoped H2 in PostgreSQL compatibility mode verifying real HTTP requests, Hibernate DDL, validation, conflicts, and CORS)

### Frontend (`medistock-frontend/`)
- Scaffolded with React 18, Vite 6, `axios`, and `react-router-dom`.
- Axios client in `src/api/client.js` configured via `import.meta.env.VITE_API_URL` (default `http://localhost:8080/api`).
- Minimal layout shell with navigation (`Status`, `Categories`, `Suppliers`, plus Day 2+/3+ placeholders).
- Home view runs a live `GET /api/categories` connectivity check (with no Vite dev proxy) to verify end-to-end API reachability and CORS headers from `http://localhost:5173`.

---

## REST API Reference

| Resource | Method | Endpoint | Description | Status Codes |
| --- | --- | --- | --- | --- |
| Categories | `GET` | `/api/categories` | List all categories | `200` |
| Categories | `GET` | `/api/categories/{id}` | Get category by ID | `200`, `400`, `404` |
| Categories | `POST` | `/api/categories` | Create a category | `201`, `400`, `409` |
| Categories | `PUT` | `/api/categories/{id}` | Update a category | `200`, `400`, `404`, `409` |
| Categories | `DELETE` | `/api/categories/{id}` | Delete a category | `204`, `404` |
| Suppliers | `GET` | `/api/suppliers` | List all suppliers | `200` |
| Suppliers | `GET` | `/api/suppliers/{id}` | Get supplier by ID | `200`, `400`, `404` |
| Suppliers | `POST` | `/api/suppliers` | Create a supplier | `201`, `400`, `409` |
| Suppliers | `PUT` | `/api/suppliers/{id}` | Update a supplier | `200`, `400`, `404`, `409` |
| Suppliers | `DELETE` | `/api/suppliers/{id}` | Delete a supplier | `204`, `404` |

---

## Getting Started

### Prerequisites
- **Java 21** (`JAVA_HOME` pointing to your JDK root directory)
- **Maven 3.9+**
- **Node.js 20+** and **npm**
- **PostgreSQL 14+** (for running the backend locally)

### 1. Create the PostgreSQL Database
```sql
CREATE DATABASE medistock;
```

### 2. Run the Backend
Configure environment variables (see `medistock-backend/.env.example`), then run:
```bash
cd medistock-backend
mvn spring-boot:run
```
On startup, Hibernate (`ddl-auto: update`) creates the `categories` and `suppliers` tables automatically.

To run the automated test suite (uses test-scoped H2 in PostgreSQL compatibility mode; no local PostgreSQL required):
```bash
cd medistock-backend
mvn test
```

### 3. Run the Frontend
```bash
cd medistock-frontend
cp .env.example .env   # optional; defaults to http://localhost:8080/api
npm install
npm run dev
```
Open `http://localhost:5173` and verify the connectivity banner shows **Connected & CORS verified** with no CORS errors in the browser console.

---

## Quick `curl` Verification

```bash
# Categories
curl -i -X POST http://localhost:8080/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name":"Antibiotics","description":"Bacterial infection treatments"}'

curl -i http://localhost:8080/api/categories

curl -i -X PUT http://localhost:8080/api/categories/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"Antibiotics","description":"Updated description"}'

curl -i -X DELETE http://localhost:8080/api/categories/1

# Suppliers
curl -i -X POST http://localhost:8080/api/suppliers \
  -H "Content-Type: application/json" \
  -d '{"name":"MedLife Distributors","contactPerson":"Asha Patel","phone":"+91-9876543210","email":"orders@medlife.example","address":"12 Pharma Park, Bengaluru"}'

curl -i http://localhost:8080/api/suppliers

curl -i -X PUT http://localhost:8080/api/suppliers/1 \
  -H "Content-Type: application/json" \
  -d '{"name":"MedLife Distributors","contactPerson":"Rohan Rao","phone":"+91-9876543211","email":"orders@medlife.example","address":"14 Pharma Park, Bengaluru"}'

curl -i -X DELETE http://localhost:8080/api/suppliers/1

# Invalid payload (400 Bad Request)
curl -i -X POST http://localhost:8080/api/categories \
  -H "Content-Type: application/json" \
  -d '{"name":"   ","description":"Missing required name"}'
```

> On Windows PowerShell, use `curl.exe` instead of `curl` (which aliases `Invoke-WebRequest`).

---

## Day 1 Scope Guardrails
Intentionally **excluded** from Day 1 to keep the foundation clean:
- `Medicine` and `MedicineBatch` entities/APIs (planned for Day 2)
- `Purchase`, `Sale`, and inventory stock movements (planned for Day 3+)
- `@Scheduled` expiry jobs
- Authentication / JWT security
- Full frontend CRUD UI screens (planned for Day 4)
