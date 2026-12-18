# GrabNGo — Canteen Pre-Order & Queue Management System (Student Module)

This repository contains the shared Spring Boot + MySQL + React (Vite) foundation and **Student Module: Student Account, Order History, Order Again & Suggestions**.

## Tech Stack
- **Frontend:** React.js (Vite), Tailwind CSS, Lucide React, React Router
- **Backend:** Spring Boot 3.4 (Java 17+), Spring Security (JWT + BCrypt), Spring Data JPA
- **Database:** MySQL 8+

## Project Structure
- `backend/` — Spring Boot REST API, shared entities (`User`, `MenuItem`, `TimeSlot`, `Order`, `OrderItem`, `Suggestion`), shared JWT security (`JwtService`, `JwtAuthenticationFilter`, `SecurityConfig`), and Module A controllers/services.
- `frontend/` — Vite + React student portal (`RegisterPage`, `LoginPage`, `ProfilePage`, `OrderHistoryPage`, `SuggestionsPage`, `CartIntegrationPage`, and shared `AuthContext` / `CartContext`).

## Implemented API Contracts (Module A + Shared)
- `POST /api/auth/student/register` — Student registration (BCrypt password hashing, unique registration number)
- `POST /api/auth/student/login` — Student login (returns JWT + student profile)
- `GET /api/student/profile` — Authenticated student's profile
- `PUT /api/student/profile` — Update name, mobile number, and optional password (requires current password)
- `GET /api/student/orders/history` — Authenticated student's order history
- `POST /api/student/orders/{orderId}/order-again` — Prepares cart items at current menu prices & availability (excludes unavailable items; never reuses old order ID, slot, or transaction reference)
- `GET /api/student/suggestions` — List authenticated student's suggestions/grievances
- `POST /api/student/suggestions` — Submit a suggestion/grievance
- `GET /api/menu` & `GET /api/slots` — Shared read-only menu & active pickup slots

## Running Locally

### 1. Backend (Spring Boot + MySQL)
Ensure MySQL is running and configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (defaults to `jdbc:mysql://localhost:3306/grabngo_db`, `root`/`root`):
```bash
cd backend
mvn spring-boot:run
```
Run tests (uses H2 in MySQL compatibility mode):
```bash
cd backend
mvn test
```

### 2. Frontend (React + Vite)
```bash
cd frontend
npm install
npm run dev
```
The frontend runs on `http://localhost:5173` and proxies `/api` to `http://localhost:8080`.

## Pushing to `module-student` Branch
```bash
git init
git remote add origin https://github.com/Philips-Sujith/GrabNGo.git
git checkout -b module-student
git add .
git commit -m "feat(module-a): student auth, profile, order history, order again, and suggestions"
git push -u origin module-student
```
