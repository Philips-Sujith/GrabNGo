# GrabNGo — Canteen Pre-Order & Queue Management System

Shared Spring Boot + React (Vite) + MySQL platform for the university canteen pre-order & queue management system.

## Architecture Overview

- **Backend**: `backend/` — Spring Boot 3.3.5 (Java 21 target), Spring Data JPA, Spring Security + JWT, MySQL 8
- **Frontend**: `frontend/` — React 18, Vite, Tailwind CSS, Lucide React
- **Timezone**: `Asia/Kolkata` (consistent across backend schedulers, slot generation, daily menu reset, and API timestamps)

## Running Locally

### 1. Backend (Spring Boot + MySQL)
Ensure MySQL 8 is running on `localhost:3306` (database `grabngo` is auto-created via `createDatabaseIfNotExist=true`). Set `DB_USERNAME` and `DB_PASSWORD` if different from `root`/`root`:

```powershell
cd backend
mvn spring-boot:run
```

Run backend integration tests (uses H2 in MySQL mode):
```powershell
cd backend
mvn test
```

### 2. Frontend (React + Vite)
```powershell
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173/admin/login` in your browser.

## Admin Default Seed Credentials (Local Dev)

Admin accounts are pre-seeded in the database (`DataInitializer`) with BCrypt-hashed passwords (no public admin registration):
- **Admin ID**: `ADM-001` | **Password**: `Admin@123`
- **Admin ID**: `ADM-002` | **Password**: `Canteen@123`

## Integration Guide for Student & Payment Modules

See [docs/API_CONTRACT.md](docs/API_CONTRACT.md) for the shared database schema, slot capacity locking, order status lifecycle (`DELIVERED` -> student `RECEIVED`, `NOT_DELIVERED`), and payment transaction contracts.
