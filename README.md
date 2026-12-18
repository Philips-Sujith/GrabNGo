# GrabNGo — Unified Canteen Pre-Order & Queue Management System

This `integration` branch unifies all three GrabNGo modules into a single full-stack application:
1. **Homepage & Student Ordering Module** — Public landing page, Student Dashboard, Live Menu & Filtering, Poll Voting, Cart Validation, 15-minute Time Slot Selection, Atomic `DDMMXXXX` Order Tokens, and Razorpay Test-Mode Payment Integration.
2. **Admin Operations Module** — Admin Authentication, Dashboard Analytics, Permanent `Dish` + `DailyMenu` Management, Order Verification & Delivery/Cancellation Sync, Payment Transaction History, Poll Management, and Admin Profile.
3. **Student Account & Order History Module** — Student Registration & Login (Registration Number + BCrypt), Profile Management, Order History, **Order Again** (recalculates at current menu prices & blocks unavailable dishes), and Suggestions/Grievances.

## Tech Stack
- **Frontend:** React 18, Vite, React Router, Tailwind CSS, Lucide React, Axios
- **Backend:** Spring Boot 3.4.x (Java 21), Spring Security (JWT + BCrypt), Spring Data JPA, Razorpay Java SDK
- **Database:** MySQL 8+ (H2 in MySQL mode for automated tests)

## Environment Variables
Configure via environment variables or an untracked `backend/env` file:
- `DB_URL` (default: `jdbc:mysql://localhost:3306/grabngo?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: `root`)
- `JWT_SECRET` (minimum 32 characters)
- `RAZORPAY_KEY_ID` (default: `rzp_test_placeholder`)
- `RAZORPAY_KEY_SECRET` (default: `rzp_test_secret_placeholder`)
- `RAZORPAY_WEBHOOK_SECRET` (default: `rzp_webhook_secret_placeholder`)

## Running Locally

### 1. Backend
```bash
cd backend
mvn clean test
mvn spring-boot:run
```

### 2. Frontend
```bash
cd frontend
npm install
npm run dev
```
The frontend runs on `http://localhost:5173` and proxies `/api` to `http://localhost:8080`.
