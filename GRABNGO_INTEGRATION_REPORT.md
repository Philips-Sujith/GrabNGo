# GRABNGO — COMPLETE MULTI-BRANCH INTEGRATION REPORT

**Date:** 2026-12-18  
**Branch:** `integration`  
**Repository:** `https://github.com/Philips-Sujith/GrabNGo.git`

---

## 1. Original Branch Architectures

1. **`origin/homepage` (`bd3126d`):** Spring Boot `3.4.4` + React 19 + Vite 6 + Tailwind v4. Implemented Student Dashboard, Menu browsing/filtering, Cart, 15-min Slots, Razorpay Test Mode Checkout, atomic `DDMM0001` Order IDs, Polls voting, and Dashboard Suggestion Box.
2. **`origin/admin-module` (`7241a81`):** Spring Boot `3.3.5` + React 18 + Vite + Tailwind v3 + Axios. Implemented Admin Login (`ADM-001`), Daily Sales Analytics, Permanent Dish + Daily Menu management, Slot Config & Queue Console, Order Verification & Mark Delivered (`DELIVERED` → `RECEIVED`), Transaction History, Poll Management & Winner-to-Menu promotion, and Admin Profile.
3. **`origin/student` (`cbd61cd`):** Spring Boot `3.3.x` + React 18 + Vite + Tailwind v3. Implemented Student Registration, Login by Registration Number, Profile & Password Update, Order History, Order Again (price/availability validation), and Suggestions with optional dish tagging & admin remarks.

---

## 2. Final Unified Architecture

- **Backend:** Single Spring Boot `3.4.4` (`com.grabngo`) application on port `8080` connected to MySQL `8.4.9` (`grabngo`), preserving all existing tables and adding non-destructive `DataInitializer` legacy backfill.
- **Frontend:** Single React `19` + Vite `6` + React Router `7` + Tailwind CSS v4 (`@tailwindcss/vite`) application on port `5173` proxying `/api` → `http://localhost:8080`, unifying Public Landing (`/`), Student Portal (`/dashboard`, `/menu`, `/checkout`, `/orders`, `/suggestions`, `/profile`), and Admin Portal (`/admin/*`).

---

## 3. Files Added, Changed, and Preserved

- **Plans & Docs:** Created `GRABNGO_INTEGRATION_PLAN.md`, `GRABNGO_INTEGRATION_REPORT.md`; updated `README.md`.
- **Backend Added/Unified:**
  - Entities: `Admin`, `CanteenSettings`, `DailyMenu`, `DailyMenuItem`, `AdminOrderStatus`, `StudentOrderStatus`, `PollStatus`, `SuggestionStatus`; updated `User`, `Dish`, `Order`, `OrderItem`, `Transaction`, `Poll`, `PollOption`, `Suggestion`.
  - Security: `AuthPrincipal`, unified `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig` (strict RBAC + `.anyRequest().authenticated()`).
  - Services: `AuthService`, `MenuService`, `SlotService`, `OrderService`, `PollService`, `DashboardService`, `TransactionService`, `ProfileService`, `AdminSuggestionService`, updated `StudentService`, `RazorpayPaymentService`, `OrderLifecycleScheduler`, `DataInitializer`.
  - Controllers: `PublicController`, `AdminDashboardController`, `AdminMenuController`, `AdminOrderController`, `AdminSlotController`, `AdminTransactionController`, `AdminPollController`, `AdminSuggestionController`, `AdminProfileController`; updated `AuthController`, `StudentController`, `PaymentController`.
  - Tests: Updated `StudentModuleIntegrationTest`, added `SecurityAndEndToEndApiTest`.
- **Frontend Added/Unified:**
  - Added `axios` to `frontend/package.json`; added `@theme` brand tokens + shared utilities to `frontend/src/index.css`.
  - Unified `api/client.js`, `context/AuthContext.jsx`, `context/CartContext.jsx`, `App.jsx`.
  - Added `LandingPage.jsx`, `RegisterPage.jsx`, `OrderHistoryPage.jsx`, `SuggestionsPage.jsx`, `ProfilePage.jsx`.
  - Added `components/AdminLayout.jsx`, `components/Modal.jsx`, `components/StatusBadges.jsx`, and `pages/admin/*` (`AdminLoginPage`, `AdminDashboardPage`, `ManageMenuPage`, `ManageOrdersPage`, `TransactionHistoryPage`, `VotingPage`, `AdminSuggestionsPage`, `AdminProfilePage`).

---

## 4. Database Changes

- **Zero destructive changes.** All existing MySQL `grabngo` tables (`users`, `dishes`, `time_slots`, `daily_order_sequences`, `orders`, `order_items`, `transactions`, `polls`, `poll_options`, `poll_votes`, `suggestions`) were preserved.
- Added new tables: `admins`, `canteen_settings`, `daily_menus`, `daily_menu_items`.
- Added non-destructive columns (`active`, `admin_status`, `student_status`, `slot_label`, `daily_menu_item_id`, `status` on `polls`, `related_dish_id`/`admin_remarks` on `suggestions`) plus startup backfill in `DataInitializer.backfillLegacyRecords()` for existing MySQL rows.

---

## 5. API Changes

- Unified student auth endpoints: supports both `POST /api/auth/login` (`email` or `registrationNumber`) and `POST /api/auth/student/login`, plus `POST /api/auth/register` & `POST /api/auth/student/register`.
- Added Admin auth (`POST /api/auth/admin/login`) and full `/api/admin/**` suite, `/api/public/**` endpoints, `/api/student/orders/history`, `/api/student/orders/{id}/order-again`, `/api/student/profile`, and `/api/admin/suggestions`.

---

## 6. Authentication & Security Changes

- Tightened `SecurityConfig`: replaced `.anyRequest().permitAll()` with `.anyRequest().authenticated()`, enforced `hasRole("ADMIN")` on `/api/admin/**` and `hasRole("STUDENT")` on `/api/student/**` and `/api/payments/**` (except public `/api/payments/webhook`).
- Added JSON 401/403 handlers and `HttpMessageNotReadableException` handling in `GlobalExceptionHandler`.
- Confirmed `backend/.env` remains git-ignored and zero secrets appear in frontend code.

---

## 7. Test Results

- `mvn -f backend\pom.xml clean test`: **PASSED** (`Tests run: 6, Failures: 0, Errors: 0, Skipped: 0` across `StudentModuleIntegrationTest` and `SecurityAndEndToEndApiTest`).
- `cd frontend; npm run build`: **PASSED** (`vite build` succeeded in `9.69s`, 0 errors).

---

## 8. Verified Workflows

1. **Student Registration & Login:** Verified via MockMvc (`SecurityAndEndToEndApiTest`) and live MySQL (`student@grabngo.edu`).
2. **Admin Login & Analytics:** Verified via MockMvc and live MySQL (`ADM-001` → `200 OK` on `/api/admin/dashboard/analytics`, `menu`, `orders`, `transactions`, `polls`, `suggestions`).
3. **Menu Synchronization:** Verified Admin `POST /api/admin/menu` immediately appears in `GET /api/student/menu` (`SecurityAndEndToEndApiTest`).
4. **Order Lifecycle & Razorpay Test Signature Verification:** Verified order creation (`DDMM0001`), HMAC-SHA256 verification, idempotent callbacks, slot `reservedCount` → `enrolledCount`, Admin `markAsDelivered` → Student `RECEIVED`, and `Order Again` (`StudentModuleIntegrationTest`).
5. **Time-Slot Capacity:** Verified full `50/50` slot rejection and atomic `LOW_QUANTITY` (`0` remaining) ordering (`StudentModuleIntegrationTest`).
6. **Polls:** Verified Admin poll creation, Student single-vote enforcement, and duplicate-vote `409 ALREADY_VOTED` rejection (`StudentModuleIntegrationTest`).
7. **Suggestions & Grievances:** Verified Student submission and Admin status/remarks review (`StudentModuleIntegrationTest`).
8. **RBAC Security:** Verified unauthenticated → `401`, Student → Admin → `403`, Admin → Student → `403`, and invalid JWT → `401` both in MockMvc and live on MySQL (`port 8081`).

---

## 9. Remaining Issues

- **Razorpay Webhook Secret (`RAZORPAY_WEBHOOK_SECRET`):** Still a placeholder in `backend/.env`; live Razorpay Dashboard webhook delivery cannot be verified until configured.
- **Bundle Size Notice:** Vite production bundle (`index-*.js` at `521.35 kB`) exceeds Vite's default 500 kB chunk warning (informational only; does not affect functionality).

---

## 10. Running the Unified Application

See [README.md](file:///y:/Projects/Infinix%20Project/README.md) for full startup commands and environment variables.
