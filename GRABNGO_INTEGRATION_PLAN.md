# GRABNGO — COMPLETE MULTI-BRANCH INTEGRATION PLAN

**Date:** 2026-12-18  
**Repository:** `https://github.com/Philips-Sujith/GrabNGo.git`  
**Target Integration Branch:** `integration` (original branches `homepage`, `admin-module`, and `student` remain untouched)

---

## 1. Phase 1 Audit: Original Branch Architectures

| Aspect | `origin/homepage` (`bd3126d`) | `origin/admin-module` (`7241a81`) | `origin/student` (`cbd61cd`) |
| :--- | :--- | :--- | :--- |
| **Responsibility** | Student Home/Dashboard, Menu, Filters, Cart, 15-min Slots, Checkout, Razorpay Test Mode, Polls, Suggestions | Admin Dashboard Analytics, Permanent Dish + Daily Menu Mgmt, Slot Config/Generation, Order Verification & Delivery, Transactions, Polls, Admin Profile | Student Registration, Login (RegNo), Profile & Password Update, Order History, Order Again, Suggestions with Dish Tagging |
| **Spring Boot / Java** | Spring Boot `3.4.4`, Java 21, `application.yml` | Spring Boot `3.3.5`, Java 21, `application.properties` | Spring Boot `3.3.x`, Java 21, `application.properties` |
| **User / Auth Model** | `User` (`users`, email + regNo), `POST /api/auth/login` (email) | `Student` (`students`) + `Admin` (`admins`), `POST /api/auth/admin/login`, `POST /api/auth/student/login` | `User` (`users`, regNo), `POST /api/auth/student/register`, `POST /api/auth/student/login` |
| **JWT Claims & Secret** | UTF-8 secret, subject=`email`, claims: `userId`, `regNo`, `role` | UTF-8 secret, subject=`id/regNo`, claims: `role`, `userId`, `name` | Base64 secret, subject=`regNo`, claims: `uid`, `role` |
| **Menu Model** | `Dish` (`dishes`) with direct `DishAvailability` | `Dish` (`dishes`) + `DailyMenu` (`daily_menus`) + `DailyMenuItem` (`daily_menu_items`) | `MenuItem` (`menu_items`) read-only |
| **Order & Payment Model** | `Order` (`DDMM0001`), `OrderItem`, `Transaction` (`transactions`), `RazorpayPaymentService` | `CanteenOrder` (`DDMM0001`), `OrderItem`, `PaymentTransaction` (`payment_transactions`) | `Order`, `OrderItem` (read-only history + `order-again`) |
| **Poll Model** | `Poll`, `PollOption`, `PollVote` | `Poll`, `PollOption`, `Vote` | None |
| **Suggestion Model** | `Suggestion` (`category`, `message`, `status`) | None | `Suggestion` (`category`, `relatedDish`, `description`, `status`, `adminRemarks`) |
| **Frontend Stack** | React 19, Vite 6, React Router 7, Tailwind v4 (`@tailwindcss/vite`), `fetch` | React 18, Vite, React Router 6, Tailwind v3 (`tailwind.config.js`), `axios` | React 18, Vite, React Router 7, Tailwind v3 (`tailwind.config.js`), `fetch` |

---

## 2. Identified Conflicts & Resolutions

1. **Duplicate / Incompatible Entities (`User` vs `Student`, `Dish` vs `MenuItem`/`DailyMenuItem`, `Order` vs `CanteenOrder`, `Transaction` vs `PaymentTransaction`, `PollVote` vs `Vote`):**
   - **Resolution:** Unify onto a single canonical JPA entity set in `com.grabngo.entity`:
     - `User` (`users` table) for Students (supporting both `registrationNumber` and `email` login) + `Admin` (`admins` table) for Admin accounts.
     - `Dish` + `DailyMenu` + `DailyMenuItem` so Admin Daily Menu management, `LOW_QUANTITY` (orderable even at `0` remaining), `FINISHED`, `REMOVED`, and daily resets directly drive the Student Menu & Order Again flows.
     - `Order` (`orders` table) + `OrderItem` (`order_items`) + `DailyOrderSequence` (`DDMM0001`, `LocalDate` PK) + `PaymentTransaction` (`payment_transactions`) combining Razorpay Test Mode order creation, signature verification, idempotency, slot reservation expiry, Admin `DELIVERED` -> Student `RECEIVED`, and scheduled `NOT_DELIVERED`.
     - `Poll`, `PollOption`, `PollVote` combining Admin poll creation/winner-to-menu and Student one-vote-per-poll.
     - `Suggestion` supporting both Dashboard quick feedback and full Suggestions page + Admin review/status updates.

2. **Authentication & Role Security Differences:**
   - **Resolution:** Unified `AuthPrincipal` + `JwtService` + `JwtAuthenticationFilter` + `SecurityConfig`:
     - Public: `/api/auth/**`, `/api/public/**`, `/api/payments/webhook`.
     - Student (`hasRole("STUDENT")`): `/api/student/**`, `/api/payments/**`.
     - Admin (`hasRole("ADMIN")`): `/api/admin/**`.
     - Default: `.anyRequest().authenticated()` (fixing the permissive `.anyRequest().permitAll()` from `homepage`).
     - Auth endpoints support: `POST /api/auth/student/register`, `POST /api/auth/register`, `POST /api/auth/student/login` (`registrationNumber` or `email`), `POST /api/auth/login` (`email` or `registrationNumber`), `POST /api/auth/admin/login` (`adminUniqueId`), `GET /api/auth/me`.

3. **Frontend Tooling & Routing Conflicts:**
   - **Resolution:** Standardize on React 19 + Vite 6 + React Router 7 + Tailwind CSS v4 (`@tailwindcss/vite`), defining the `brand` color scale (`@theme`) and shared `.card`, `.btn-primary`, `.btn-secondary`, `.input-field` utilities in `src/index.css` so all pages from `homepage`, `student`, and `admin-module` render identically without rewriting styles.
   - Unified routes: Public landing (`/`) + `/login`, `/register`, `/admin/login`; Student routes (`/dashboard`, `/menu`, `/checkout`, `/orders`, `/suggestions`, `/profile`) guarded by `RequireStudent`; Admin routes (`/admin/dashboard`, `/admin/menu`, `/admin/orders`, `/admin/transactions`, `/admin/polls`, `/admin/suggestions`, `/admin/profile`) guarded by `RequireAdmin`.

---

## 3. Migration & Execution Plan

1. **Phase 2 (Backups & Branching):** Back up `backend/.env` and current local state; create `integration` branch from `homepage` without altering `homepage`, `admin-module`, or `student`.
2. **Phase 3 (Unified Backend):** Implement unified entities, repositories, services, controllers, scheduled jobs, and `DataInitializer`, keeping `backend/.env` external and git-ignored.
3. **Phase 4 (Unified Frontend):** Merge all pages/components into `frontend/src/` with role-aware `AuthContext`, persistent `CartContext`, and unified `App.jsx` routing.
4. **Phase 5–7 (Verification):** Run `mvn clean test`, `npm run build`, and end-to-end live verification across all 8 workflows (Student registration/login, Admin login, Menu sync, Razorpay Test order lifecycle, Slot capacity, Polls, Suggestions, Security/RBAC).
5. **Phase 8 (Publish):** Update `README.md`, write `GRABNGO_INTEGRATION_REPORT.md`, verify zero secrets staged, and push ONLY to `origin/integration`.
