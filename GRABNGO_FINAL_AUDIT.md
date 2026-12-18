# GRABNGO — FINAL PROJECT AUDIT

**Audit Date:** 2026-12-18  
**Project Root:** `Y:\Projects\Infinix Project\`  
**Scope:** Full-stack pre-demonstration & pre-deployment audit (Read-Only; no source or configuration files modified).

---

## A. Executive Summary

GrabNGo's **Student Ordering, Dashboard, Menu, Cart, Time-Slot Selection, and Razorpay Test-Mode Payment** module is implemented end-to-end with a React + Vite + Tailwind CSS frontend (`frontend/`) and a Spring Boot 3.4.4 + Java + MySQL 8.4.9 backend (`backend/`).

- **What is verified working:** Production frontend build (`vite build`), all 5 backend integration tests (`mvn test`), live MySQL 8.4.9 connectivity, JWT authentication (`/api/auth/login`, `/api/auth/register`, `/api/auth/me`), student dashboard, menu filtering/sorting, active poll API, time-slot listing, and Vite `/api` proxy forwarding on port `5173` → `8080`.
- **What is partially verified / unverified:** Razorpay Test Mode payment order creation and HMAC-SHA256 signature verification are verified in automated integration tests (`StudentModuleIntegrationTest`), while live Razorpay Test Checkout UI and live Razorpay webhooks are **NOT TESTED** (webhook secret is currently a placeholder `REPLACE_WITH_RAZORPAY_WEBHOOK_SECRET`).
- **What is missing (other team modules):** Admin dashboard/APIs (`/api/admin/**` for menu CRUD, slot management, marking orders `DELIVERED`, transaction history, poll creation) and the Student Profile / full Order History pages belong to the other two team modules and are not yet present in the repository.

---

## B. Architecture Verification

| Layer | Expected | Verified Actual | Evidence |
| :--- | :--- | :--- | :--- |
| **Frontend** | React + Vite + Tailwind CSS | React `19.0.0`, Vite `6.2.0`, Tailwind CSS `4.0.9`, Lucide React `0.475.0`, React Router `7.2.0` | `frontend/package.json` |
| **Frontend Port & Proxy** | `5173` proxying `/api` → `8080` | `server.port: 5173`, `/api` → `http://localhost:8080` | `frontend/vite.config.js` |
| **Backend** | Java + Spring Boot 3.4.4 + Maven | Spring Boot `3.4.4`, `java.version: 21` (running on JDK `26.0.2`), Maven | `backend/pom.xml` |
| **Security** | Spring Security + JWT | Stateless Spring Security + JJWT `0.12.6` + BCrypt | `SecurityConfig.java`, `JwtService.java` |
| **Database** | MySQL 8.4.9 (`grabngo`) | MySQL `8.4.9` (`com.mysql.cj.jdbc.Driver`, DB `grabngo`); H2 used only in `test`/`dev` profiles | `application.yml`, `application-dev.yml`, `application-test.yml` |
| **Payment** | Razorpay Test Mode | `com.razorpay:razorpay-java:1.4.8` + Checkout script in `index.html`; Test Mode keys in `backend/.env` | `pom.xml`, `index.html`, `RazorpayPaymentService.java` |
| **Live Processes** | `5173` & `8080` | Both ports actively listening (`PID 12056` on `5173`, `PID 8592` on `8080`) | `Get-NetTCPConnection` |

---

## C. Feature-by-Feature Audit

| Feature | Status | Evidence | Issues |
| :--- | :--- | :--- | :--- |
| **Student Login & Registration** | **Verified Working** | `AuthController.java`, `LoginPage.jsx`; live `POST /api/auth/login` returned `200` (valid) and `401` (invalid) | None |
| **Student Dashboard** | **Verified Working** | `DashboardPage.jsx`, `GET /api/student/dashboard` returned `200` with active order & student profile | Polls every 15s (minor network overhead) |
| **Visual Order Tracking** | **Partially Verified** | `OrderTracker.jsx` renders 4 stages + `NOT_DELIVERED` / `CANCELLED` | `DELIVERED` transition requires Admin API (not yet built) |
| **Menu Browsing & Filtering** | **Verified Working** | `MenuPage.jsx`, `GET /api/student/menu` returned 7 dishes; integration test verifies `REMOVED` exclusion & `VEG`/`price_asc` | External Unsplash image URLs require internet |
| **Low-Quantity & Finished Rules** | **Verified Working** | `StudentService.java`, `StudentModuleIntegrationTest.lowQuantityWithZeroRemainingIsOrderableButFinishedIsRejected` | None |
| **Persistent Cart & Validation** | **Verified Working** | `CartContext.jsx` (`localStorage` + `POST /api/student/cart/validate`) | None |
| **Time Slot Selection (15-min, 50 cap)** | **Verified Working** | `CartCheckoutPage.jsx`, `GET /api/student/slots` returned 32 slots; `TimeSlotRepository.findByIdForUpdate` + integration test | None |
| **Atomic `DDMM0001` Order ID** | **Verified Working** | `OrderIdGeneratorService.java` + `DailyOrderSequence.java` (`LocalDate` PK preserves year) | None |
| **Razorpay Test Order & Signature Verification** | **Partially Verified** | `RazorpayPaymentService.java` + integration test passed; live Checkout UI not executed | Live Razorpay modal not tested interactively |
| **Razorpay Webhook Verification** | **Not Tested** | `POST /api/payments/webhook` uses `webhookSecret` | `RAZORPAY_WEBHOOK_SECRET` is still a placeholder |
| **Dish Voting Polls** | **Verified Working** | `PollSection.jsx`, `GET /api/student/polls/active` returned 1 poll; one-vote-per-student test passed | None |
| **Suggestion / Grievance Box** | **Verified Working (Code + Build)** | `DashboardPage.jsx`, `POST /api/student/suggestions`, `GET /api/student/suggestions/my` | Live POST not run during read-only audit |
| **Admin Dashboard / Menu / Slot / Order Mgmt** | **Missing (Other Module)** | Not present in `backend/` or `frontend/` | Belongs to Admin developer |
| **Student Profile & Full Order History** | **Missing (Other Module)** | `OrderRepository.findByStudentIdOrderByCreatedAtDesc` exists, no controller/page | Belongs to Student Account developer |

---

## D. Frontend Audit

- **Pages & Routing (`frontend/src/App.jsx`):** Protected routes for `/dashboard`, `/menu`, `/checkout`, plus `/login` and fallback `*` → `/dashboard`.
- **State & Persistence:** `AuthContext.jsx` manages JWT + user profile in `localStorage`; `CartContext.jsx` persists cart in `localStorage` and syncs prices/availability via `POST /api/student/cart/validate`.
- **Data Source:** All menu items, time slots, polls, active orders, and suggestions are fetched from `/api/*` via `frontend/src/api/client.js`. No hardcoded mock menu items or fake payment results exist in React.
- **UX States:** Loading skeletons, empty states (`DashboardPage.jsx`, `MenuPage.jsx`, `CartCheckoutPage.jsx`), error banners, and responsive desktop/mobile layouts (`Layout.jsx`) are implemented.
- **Build & Tooling:** `npm run build` (`vite build`) succeeded in `5.95s` (`dist/assets/index-CNrT1waP.js` `326.39 kB`, `97.82 kB` gzip). No `lint` or `test` scripts are configured in `frontend/package.json`.

---

## E. Backend Audit

- **Controllers:** `AuthController`, `StudentController`, `PaymentController` map cleanly to all `frontend/src/api/client.js` calls.
- **Exception Handling:** `GlobalExceptionHandler.java` handles `ApiException` and `MethodArgumentNotValidException` with structured JSON (`timestamp`, `code`, `message`). Unhandled `HttpMessageNotReadableException` falls back to Spring Boot's default `400 Bad Request` JSON.
- **Concurrency & Locking:** `DailyOrderSequenceRepository.findByOrderDateForUpdate` and `TimeSlotRepository.findByIdForUpdate` use `PESSIMISTIC_WRITE` locks to prevent duplicate order numbers and slot overbooking.
- **Lifecycle Scheduler:** `OrderLifecycleScheduler.java` runs every 60s (`@Scheduled(fixedDelay = 60000)`) to release expired `PENDING_PAYMENT` slot reservations and mark uncollected `CONFIRMED` orders past slot `endTime` as `NOT_DELIVERED`.
- **Minor N+1 / Classpath Observations:** `spring.jpa.open-in-view` is `false` (good). Lazy associations on `Order`/`Poll` are initialized inside `@Transactional` methods. Maven logs note duplicate `org.json.JSONObject` on the classpath (`org.json:json` vs `android-json` from `spring-boot-starter-test`).

---

## F. Authentication and Security Audit

- **Password Hashing:** BCrypt (`BCryptPasswordEncoder` in `SecurityConfig.java`). Passwords are never stored or returned in plain text.
- **JWT:** Signed with HMAC-SHA using a 48-byte (384-bit) CSPRNG secret stored in `backend/.env`; expiration configured (`86400000` ms / 24h).
- **Authorization & Data Isolation:** `StudentController` and `PaymentController` scope all queries to `@AuthenticationPrincipal User student` (`findByIdAndStudentId`), preventing IDOR access to another student's orders.
- **Gaps Identified:**
  1. `SecurityConfig.java` line 49 has `.anyRequest().permitAll()` and line 47 has `.requestMatchers("/h2-console/**").permitAll()`. Any newly added controller (e.g., `/api/admin/**`) would be public unless explicitly secured.
  2. `SecurityConfig.java` line 48 uses `.authenticated()` without role checks (`hasRole("STUDENT")`), so an `ADMIN` token can also call `/api/student/**`.
  3. `JwtAuthenticationFilter.java` queries `userRepository.findByEmail(email)` on every authenticated request (validates user existence, slight DB overhead).

---

## G. Razorpay Payment Audit

- **Verified in Automated Tests (`StudentModuleIntegrationTest`):**
  - Backend calculates authoritative `totalAmount` from `Dish.price` in DB (ignores frontend prices).
  - `RazorpayPaymentService.verifySignature` validates HMAC-SHA256 (`razorpayOrderId + "|" + razorpayPaymentId`) using `RAZORPAY_KEY_SECRET` and constant-time `MessageDigest.isEqual`.
  - Duplicate verification callbacks are idempotent (`CONFIRMED` + `PAID` orders do not double-increment `enrolledCount`).
  - Failed/cancelled payments release `reservedCount` on `TimeSlot` and record `TransactionStatus.FAILED`.
- **Verified in Configuration:**
  - `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` exist only in `backend/.env` and are never sent to React.
  - `handleWebhook` uses `webhookSecret` (`app.razorpay.webhook-secret`), separate from `keySecret`.
- **Not Verified / Blocked:**
  - Live Razorpay Test Checkout UI transaction was **not** executed.
  - `POST /api/payments/webhook` cannot verify real Razorpay webhooks until `RAZORPAY_WEBHOOK_SECRET` is configured from the Razorpay Dashboard.

---

## H. Database Audit

- **Engine:** MySQL `8.4.9`, database `grabngo` (`ddl-auto: update`).
- **Tables:** `users`, `dishes`, `time_slots`, `daily_order_sequences`, `orders`, `order_items`, `transactions`, `polls`, `poll_options`, `poll_votes`, `suggestions`.
- **Constraints:** Unique constraints on `users.email`, `users.registration_number`, `orders(order_date, order_number)`, `time_slots(slot_date, start_time, end_time)`, `poll_votes(poll_id, student_id)`, and `transactions.internal_transaction_id`.
- **Sample Data:** `DataInitializer.java` seeds demo data (`student@grabngo.edu`, `admin@grabngo.edu`, 7 dishes, 32 time slots for today, 1 poll) when tables are empty (`app.canteen.seed-demo-data: true`).

---

## I. Environment and Git Audit

- `.gitignore` ignores `.env`, `.env.*`, `backend/.env`, `backend/.env.*`, `backend/target/`, `node_modules/`, `dist/`, while keeping `!.env.example` and `!backend/.env.example`.
- `git check-ignore -v backend/.env` confirmed `backend/.env` is ignored.
- `backend/.env.example` contains placeholders only (`REPLACE_WITH_*`).
- No backend secrets (`JWT_SECRET`, `DB_PASSWORD`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`) appear in `frontend/src/` or `application.yml`.
- **Git Status:** Repository has not yet made an initial commit (`?? .gitignore`, `?? README.md`, `?? backend/`, `?? frontend/`).

---

## J. Test Results

| Check | Command | Result | Details |
| :--- | :--- | :--- | :--- |
| **Backend Integration Tests** | `mvn -f backend\pom.xml test` | **PASSED** | `Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` (`StudentModuleIntegrationTest` on H2 MySQL mode) |
| **Frontend Production Build** | `cd frontend; npm run build` | **PASSED** | Built `dist/` in `5.95s` (`1613 modules transformed`, 0 errors) |
| **Live API & Proxy Checks** | `Invoke-RestMethod` / `Invoke-WebRequest` | **PASSED** | Invalid login `401`, unauth `/api/student/dashboard` `403`, valid login `200`, dashboard/menu(7)/slots(32)/polls(1) `200`, Vite proxy `5173/api/student/menu` `200` |
| **Frontend Lint / Unit Tests** | N/A | **NOT TESTED** | No lint or test script defined in `frontend/package.json` |
| **Live Razorpay Checkout & Webhook** | N/A | **NOT TESTED** | Webhook secret is a placeholder; no live transaction executed per audit rules |

---

## K. Bugs and Issues

| ID | Severity | File & Location | Issue | Why It Matters | Verification / Reproduce | Recommended Fix | Blocks Demo / Deploy? |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **ISS-01** | **HIGH** | `backend/src/main/java/com/grabngo/security/SecurityConfig.java` (lines 47–49) | `.anyRequest().permitAll()` and `.requestMatchers("/h2-console/**").permitAll()` | Any future endpoint (e.g., `/api/admin/**`) is public by default if not explicitly matched | Inspect `SecurityConfig.java` | Change `.anyRequest().permitAll()` to `.anyRequest().authenticated()`, restrict `/h2-console/**` to `dev` profile, and add role checks | No for demo; **Yes for public deployment** |
| **ISS-02** | **HIGH** | `backend/.env` | `RAZORPAY_WEBHOOK_SECRET` is `REPLACE_WITH_RAZORPAY_WEBHOOK_SECRET` | `POST /api/payments/webhook` will reject live Razorpay webhooks | Inspect `backend/.env` | Configure webhook in Razorpay Dashboard and set secret in `backend/.env` | No for demo; **Yes for real payments** |
| **ISS-03** | **MEDIUM** | `backend/src/main/resources/application.yml` (line 32) | `app.canteen.seed-demo-data` defaults to `true` | Demo student/admin accounts with known passwords could be seeded if DB starts empty | Inspect `DataInitializer.java` | Set `SEED_DEMO_DATA=false` in production | No for demo; **Yes for public deployment** |
| **ISS-04** | **LOW** | `backend/pom.xml` | `spring-boot-starter-test` (`android-json`) conflicts with `com.razorpay` (`org.json:json`) | Logs `Found multiple occurrences of org.json.JSONObject` warning during tests | Run `mvn test` | Exclude `com.vaadin.external.google:android-json` from `spring-boot-starter-test` | No |
| **ISS-05** | **LOW** | `frontend/package.json` | No `lint` or automated frontend `test` scripts | Regressions in React components are only caught by manual testing or `vite build` | Inspect `frontend/package.json` | Add ESLint + Vitest/React Testing Library | No |
| **ISS-06** | **INFO** | `backend/src/main/java/com/grabngo/service/StudentService.java` | Lazy `Order.items` / `Poll.options` loaded inside `@Transactional` | Minor N+1 queries when fetching orders or polls | Inspect `Order.java`, `Poll.java` | Use `@EntityGraph` or `JOIN FETCH` when adding order history list | No |

---

## L. Missing Features

1. **Admin Module (Other Developer):** Admin dashboard UI and `/api/admin/**` endpoints for dish CRUD, availability toggling, 15-minute slot generation/management, marking orders `DELIVERED`, transaction history, and poll management.
2. **Student Account Extensions (Other Developer):** Student profile editing UI/API and full Order History page/endpoint (`GET /api/student/orders`).
3. **Live Razorpay Webhook Secret:** Pending Razorpay Dashboard configuration.

---

## M. Deployment Readiness

- **Local Demonstration:** **READY** (both servers running, MySQL connected, demo data seeded, all student flows working).
- **Hackathon Evaluation:** **READY** (student module complete; Razorpay Test Mode order creation & backend signature verification implemented).
- **Public Deployment:** **NOT READY** (must fix `ISS-01` `.anyRequest().authenticated()` + role-based security, `ISS-03` disable demo seeding, and add HTTPS/production secrets).
- **Real Payment Processing:** **NOT READY** (requires Live Mode Razorpay keys + `ISS-02` `RAZORPAY_WEBHOOK_SECRET`).

---

## N. Prioritized Fix Plan

1. **Must fix immediately:** None for local student-module demo.
2. **Should fix before demonstration:** Integrate Admin endpoints (especially marking orders `DELIVERED`) and Student Order History from the other team modules.
3. **Should fix before public deployment:**
   - Lock down `SecurityConfig.java` (`.anyRequest().authenticated()`, role-based `/api/admin/**`, disable `/h2-console/**` in prod).
   - Configure `RAZORPAY_WEBHOOK_SECRET` from Razorpay Dashboard.
   - Set `SEED_DEMO_DATA=false` and production `CORS_ALLOWED_ORIGINS` / `JWT_SECRET`.
4. **Optional improvements:** Exclude `android-json` in `pom.xml`, add `JOIN FETCH` for order/poll queries, and add ESLint + Vitest to `frontend/`.

---

## O. Final Verdict

**READY WITH MINOR FIXES**

The **Student Module** (Dashboard, Menu, Filters, Voting, Cart, 15-minute Time Slots, Atomic `DDMM0001` Order IDs, Razorpay Test Mode integration, and MySQL persistence) is verified working, tested (`5/5` backend tests passing, `vite build` passing, live APIs & Vite proxy verified), and cleanly structured. Full system deployment awaits the remaining Admin/Profile/Order-History modules, `SecurityConfig` tightening (`anyRequest().authenticated()`), and configuring `RAZORPAY_WEBHOOK_SECRET`.
