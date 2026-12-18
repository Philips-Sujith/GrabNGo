# GrabNGo — Unified University Canteen Pre-Order & Queue Management System

Complete full-stack integration of the **Public Homepage**, **Student Module** (Dashboard, Menu, Cart, 15-min Time Slots, Razorpay Test Mode Checkout, Order History, Order Again, Polls, Suggestions, Profile), and **Admin Module** (Sales Analytics, Daily Menu Management, Queue & Order Verification, Transactions, Dish Voting Polls, Student Suggestions Review, Admin Profile).

## Architecture

- **Backend (`backend/`):** Spring Boot `3.4.4`, Java `21`, Spring Data JPA, Spring Security (Stateless JWT + RBAC), MySQL `8.4.9`, Razorpay Java SDK `1.4.8`
- **Frontend (`frontend/`):** React `19`, Vite `6`, React Router `7`, Tailwind CSS v4 (`@tailwindcss/vite`), Axios, Lucide React

## Environment Configuration

Copy `backend/.env.example` to `backend/.env` and configure:

- `DB_URL` (defaults to `jdbc:mysql://localhost:3306/grabngo?...`)
- `DB_USERNAME`, `DB_PASSWORD`
- `JWT_SECRET` (minimum 32-byte / 256-bit cryptographically random secret)
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` (Razorpay Test Mode)
- `RAZORPAY_WEBHOOK_SECRET` (configure from Razorpay Dashboard when enabling webhooks)

> **Security Note:** `backend/.env` is excluded by `.gitignore`. Never commit secrets or expose them in `frontend/`.

## Running Locally

### 1. Start Backend (`http://localhost:8080`)

```bash
mvn -f backend/pom.xml spring-boot:run
```

For quick H2 in-memory testing without MySQL:

```bash
mvn -f backend/pom.xml spring-boot:run -Dspring-boot.run.profiles=dev
```

### 2. Start Frontend (`http://localhost:5173`)

```bash
cd frontend
npm install
npm run dev
```

Vite proxies `/api/*` automatically to `http://localhost:8080`.

### Demo Credentials (Seeded when `SEED_DEMO_DATA=true`)

- **Student Portal (`/login`):** `2024CS0104` or `student@grabngo.edu` / `student123`
- **Admin Portal (`/admin/login`):** `ADM-001` / `Admin@123` (or `ADM-002` / `Canteen@123`)

## Key API Routes

- **Public:** `GET /api/public/health`, `/api/public/menu`, `/api/public/slots`, `/api/public/polls`
- **Auth:** `POST /api/auth/login`, `/api/auth/register`, `/api/auth/student/login`, `/api/auth/student/register`, `/api/auth/admin/login`, `GET /api/auth/me`
- **Student (`ROLE_STUDENT`):** `/api/student/dashboard`, `/api/student/menu`, `/api/student/cart/validate`, `/api/student/slots`, `/api/student/orders`, `/api/student/orders/history`, `/api/student/orders/{id}/order-again`, `/api/student/profile`, `/api/student/polls/active`, `/api/student/polls/{id}/vote`, `/api/student/suggestions`, `/api/payments/*`
- **Admin (`ROLE_ADMIN`):** `/api/admin/dashboard/analytics`, `/api/admin/menu/*`, `/api/admin/orders/*`, `/api/admin/slots/*`, `/api/admin/transactions`, `/api/admin/polls/*`, `/api/admin/suggestions/*`, `/api/admin/profile/*`
