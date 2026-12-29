# MediStock — Smart Pharmacy Inventory Management System (Day 1)

**Sprint Day 1 of 5:** Foundations, Supabase PostgreSQL Connection, Master Data Entities & Exact REST Endpoint Contracts.

## Stack
- **Backend (`medistock-backend/`)**: Java 21, Spring Boot 3.5.10, Spring Web, Spring Data JPA, Jakarta Validation, Lombok, PostgreSQL Driver (Maven)
- **Database**: Supabase (Managed PostgreSQL via JDBC env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`)
- **Frontend (`medistock-frontend/`)**: React 18 (Vite 6), Axios (with error interceptor), Tailwind CSS v4

## Day 1 Endpoints
- `GET /api/health` → `{"status":"UP","service":"MediStock API"}`
- `GET/POST /api/categories`, `GET/PUT/DELETE /api/categories/{id}`
- `GET/POST /api/suppliers` (supports optional `?search=`), `GET/PUT/DELETE /api/suppliers/{id}`

## Run Backend
```powershell
cd medistock-backend
$env:DB_URL="jdbc:postgresql://aws-0-<REGION>.pooler.supabase.com:6543/postgres?prepareThreshold=0&sslmode=require"
$env:DB_USERNAME="postgres.<YOUR-PROJECT-REF>"
$env:DB_PASSWORD="<YOUR-SUPABASE-DB-PASSWORD>"
mvn spring-boot:run
```

## Run Automated Tests (No Supabase Required)
Uses test-scoped H2 in PostgreSQL compatibility mode:
```powershell
cd medistock-backend
mvn test
```

## Run Frontend
```powershell
cd medistock-frontend
copy .env.example .env
npm install
npm run dev
```
Open `http://localhost:5173` to verify live backend health (`UP` / `DOWN`) and CORS.

## 5 Verification `curl` Commands
*(On PowerShell, use `curl.exe` instead of `curl`.)*
```bash
# 1. Health check (200 OK)
curl -i http://localhost:8080/api/health

# 2. Category CRUD — create & list (201 Created / 200 OK)
curl -i -X POST http://localhost:8080/api/categories -H "Content-Type: application/json" -d '{"name":"Antibiotics","description":"Bacterial infection meds"}'
curl -i http://localhost:8080/api/categories

# 3. Supplier CRUD + search (201 Created / 200 OK)
curl -i -X POST http://localhost:8080/api/suppliers -H "Content-Type: application/json" -d '{"name":"MedCore Distributors","contactPerson":"Ravi Kumar","phone":"9876543210","email":"sales@medcore.in","address":"Hyderabad"}'
curl -i "http://localhost:8080/api/suppliers?search=medcore"

# 4. Validation error (400 Bad Request with fieldErrors)
curl -i -X POST http://localhost:8080/api/suppliers -H "Content-Type: application/json" -d '{"name":"","phone":"","email":"invalid-email"}'

# 5. Duplicate error (409 Conflict)
curl -i -X POST http://localhost:8080/api/categories -H "Content-Type: application/json" -d '{"name":"Antibiotics","description":"Duplicate test"}'
```

## Scope Guardrails
Medicine, MedicineBatch, Purchase, Sale, FEFO logic, `@Scheduled` jobs, and full Day 4 operational UI screens are intentionally excluded from Day 1.
