# GrabNGo — Unified University Canteen Pre-Order & Queue Management System

GrabNGo is a full-stack university canteen pre-order, online payment, and 15-minute pickup-slot queue management platform with dedicated **Public**, **Student**, and **Admin** portals backed by a shared Spring Boot API and MySQL database.

---

## Overall Project Features

### 1. Public Portal & Role-Based Authentication
- **Public Landing Page:** Live preview of today's canteen menu, pickup time slots, and active dish-voting polls.
- **Role-Isolated Auth (Stateless JWT + BCrypt):**
  - Separate student login/registration (`/login`, `/register`) and admin-only login (`/admin/login`, no public admin registration).
  - Strict RBAC (`ROLE_STUDENT` vs `ROLE_ADMIN`) enforced on all backend endpoints and frontend routes.

### 2. Student Portal (`/dashboard`, `/menu`, `/checkout`, `/orders`, `/suggestions`, `/profile`)
- **Daily Menu Browsing & Search:** Filter dishes by Veg / Non-Veg, search by name, and sort by price or availability.
- **Smart Cart & Checkout:** Server-side cart validation against live menu availability and prices.
- **15-Minute Pickup Slot Queue:** Real-time slot capacity visibility (e.g., `32/50`, `FULL` at 50 orders) with atomic backend capacity enforcement.
- **Razorpay Online Checkout:** Integrated Razorpay Test Mode order creation, signature verification, and failure reporting.
- **8-Digit Daily Order Token (`DDMMXXXX`):** Concurrency-safe per-day token generation in `Asia/Kolkata` (e.g., `18120001`).
- **Live Order Tracking & History:** Real-time status sync (`PLACED`, `RECEIVED`, `NOT_DELIVERED`, `CANCELLED`), past orders, and one-click **Order Again**.
- **Dish Voting & Suggestions:** Vote once per active poll to introduce new canteen dishes, submit suggestions/grievances, and manage student profile/password.

### 3. Admin Portal (`/admin/dashboard`, `/admin/menu`, `/admin/orders`, `/admin/transactions`, `/admin/polls`, `/admin/suggestions`, `/admin/profile`)
- **Daily Sales Analytics Dashboard:** Total daily revenue (from `PAID` orders using order-time unit prices), highest-selling dish spotlight, completed vs. not-delivered order counts, and slot-wise sales charts.
- **Daily Menu Management:** Separate permanent dish catalogue and per-day menu items; add/edit dishes, toggle `AVAILABLE` / `LOW_QUANTITY` / `FINISHED` / `REMOVED`, automated 24-hour daily reset, and business rule keeping zero-quantity dishes orderable as `LOW_QUANTITY` until manually marked `FINISHED`.
- **Order & Slot Queue Management:** Configure opening/closing hours, slot duration, and capacity; inspect **Current Slot**, **Previous Slots**, and **Upcoming Slots**; cancel eligible orders with slot capacity release and preserved payment history.
- **Counter Delivery Verification & Auto-Expiry:** Search by `orderTokenId` or student registration number and mark orders `DELIVERED` (syncing student status to `RECEIVED`); backend `@Scheduled` job automatically marks uncollected expired-slot orders as `NOT_DELIVERED`.
- **Transaction History:** Paginated, searchable, filterable view of persisted Razorpay payment records (`SUCCESS`, `FAILED`, `PENDING`, `REFUNDED`) with period totals and CSV export.
- **New Dish Voting & Suggestions Review:** Create/publish/close polls, select winners, explicitly promote winning dishes to today's live menu, and review student suggestions.

---

## Tech Stack & Architecture

- **Backend (`backend/`):** Spring Boot `3.4.4`, Java `21`, Spring Data JPA, Spring Security (Stateless JWT + RBAC), MySQL `8.4`, H2 (dev/test), Razorpay Java SDK `1.4.8`
- **Frontend (`frontend/`):** React `19`, Vite `6`, React Router `7`, Tailwind CSS v4 (`@tailwindcss/vite`), Axios, Lucide React
- **Timezone:** `Asia/Kolkata` across backend schedulers, slot generation, order tokens, and database connections

---

## Demo Credentials (Seeded when `SEED_DEMO_DATA=true`)

- **Student Portal (`/login`):** `2024CS0104` or `student@grabngo.edu` / `student123`
- **Admin Portal (`/admin/login`):** `ADM-001` / `Admin@123` (or `ADM-002` / `Canteen@123`)

---

## Key API Routes

- **Public:** `GET /api/public/health`, `/api/public/menu`, `/api/public/slots`, `/api/public/polls`
- **Auth:** `POST /api/auth/login`, `/api/auth/register`, `/api/auth/student/login`, `/api/auth/student/register`, `/api/auth/admin/login`, `GET /api/auth/me`
- **Student (`ROLE_STUDENT`):** `/api/student/dashboard`, `/api/student/menu`, `/api/student/cart/validate`, `/api/student/slots`, `/api/student/orders`, `/api/student/orders/history`, `/api/student/orders/{id}/order-again`, `/api/student/profile`, `/api/student/polls/active`, `/api/student/polls/{id}/vote`, `/api/student/suggestions`, `/api/payments/*`
- **Admin (`ROLE_ADMIN`):** `/api/admin/dashboard/analytics`, `/api/admin/menu/*`, `/api/admin/orders/*`, `/api/admin/slots/*`, `/api/admin/transactions`, `/api/admin/polls/*`, `/api/admin/suggestions/*`, `/api/admin/profile/*`

---

# Ways to Run GrabNGo

You can run the project in **three ways** depending on your environment.

---

## Option 1: Run Using Docker Compose (Recommended — No Java, Maven, Node.js, or MySQL Required)

Runs **MySQL 8.4**, **Spring Boot**, and **React + Nginx** in isolated containers with persistent database storage.

### Prerequisites
- **Git**
- **Docker Desktop** (Windows / macOS) or **Docker Engine + Compose v2** (Linux)

```bash
docker --version
docker compose version
```

### Step 1: Clone the repository
```bash
git clone https://github.com/Philips-Sujith/GrabNGo.git
cd GrabNGo
```

### Step 2: Configure environment variables (Optional for local demo)
`compose.yaml` includes safe local development defaults so you can skip straight to Step 3 for quick local testing with the seeded demo accounts.

To customize passwords, `JWT_SECRET`, or Razorpay Test Mode keys, create a root `.env` file from `.env.example`:
- **Windows PowerShell:** `Copy-Item .env.example .env`
- **Linux / macOS:** `cp .env.example .env`

If you create `.env`, configure:
- `MYSQL_PASSWORD` and `DB_PASSWORD` (must match each other)
- `MYSQL_ROOT_PASSWORD`
- `JWT_SECRET` (minimum 32 characters)
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET` (only needed for live Razorpay test checkout)

### Step 3: Start GrabNGo
```bash
docker compose up --build
```
Or in detached background mode:
```bash
docker compose up -d --build
```

### Step 4: Access the application
- **Frontend (Student & Admin Portal):** `http://localhost:3000`
  - Student Login: `http://localhost:3000/login`
  - Admin Login: `http://localhost:3000/admin/login`
- **Backend API (via Nginx reverse proxy):** `http://localhost:3000/api/public/health`

### Step 5: View logs
```bash
docker compose logs -f
docker compose logs -f backend
docker compose logs -f frontend
docker compose logs -f mysql
```

### Step 6: Stop the application (keeps database data)
```bash
docker compose down
```

### Step 7: Rebuild after code changes
```bash
docker compose up --build
```

### Step 8: Reset database volume (deletes persisted data)
```bash
docker compose down -v
```
> **Warning:** `-v` permanently deletes the `grabngo_mysql_data` named volume and erases all persisted data.

### Docker Troubleshooting
- **Port `3000` already in use:** Free port `3000` or change `"3000:80"` in `compose.yaml` (and update `CORS_ALLOWED_ORIGINS` in `.env`).
- **Database connection errors / Backend exits early:** Ensure `DB_USERNAME` matches `MYSQL_USER` and `DB_PASSWORD` matches `MYSQL_PASSWORD`.
- **MySQL health-check failures:** Inspect `docker compose logs mysql` and allow 20–30 seconds on first startup.
- **Backend or API issues:** Inspect `docker compose logs backend`, check `docker compose ps`, and test `http://localhost:3000/api/public/health`.

---

## Option 2: Run Locally with MySQL (Spring Boot + React/Vite)

Requires **Java 21**, **Maven**, **Node.js 20+**, and **MySQL 8** running locally on port `3306`.

1. **Configure environment (`backend/.env`):**
   ```powershell
   Copy-Item backend/.env.example backend/.env
   ```
   Set `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, and optional Razorpay test keys in `backend/.env`.
2. **Start Backend (`http://localhost:8080`):**
   ```bash
   mvn -f backend/pom.xml spring-boot:run
   ```
3. **Start Frontend (`http://localhost:5173`):**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Vite proxies `/api/*` automatically to `http://localhost:8080`.

---

## Option 3: Quick Local Dev Mode with H2 In-Memory Database (No MySQL Needed)

Requires **Java 21**, **Maven**, and **Node.js 20+**. Uses Spring's `dev` profile (`application-dev.yml`) with an in-memory H2 database in MySQL compatibility mode (resets on restart).

1. **Start Backend with `dev` profile (`http://localhost:8080`):**
   ```bash
   mvn -f backend/pom.xml spring-boot:run -Dspring-boot.run.profiles=dev
   ```
2. **Start Frontend (`http://localhost:5173`):**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
