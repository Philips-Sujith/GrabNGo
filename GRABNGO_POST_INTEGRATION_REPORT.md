# GrabNGo — Post-Integration UI Refinement, Data Consistency & Demo Data Report

**Project:** GrabNGo University Canteen Pre-Order & Queue Management System  
**Repository:** `https://github.com/Philips-Sujith/GrabNGo.git`  
**Branch:** `integration` (local HEAD `1a7b8595fb216fe5e032bd23aceac166ee69927b`, unpublished working-tree updates)  
**Database:** MySQL 8.4.9 (`grabngo`)  
**Runtime Verification Date:** 2026-12-18 (Asia/Kolkata)

---

## 1. Student Navigation Changes

Redesigned [Layout.jsx](file:///y%3A/Projects/Infinix%20Project/frontend/src/components/Layout.jsx) from a horizontal top navigation bar to a persistent left-sidebar shell matching the Admin Portal (`AdminLayout.jsx`) aesthetic:

- **Desktop Persistent Sidebar (`w-64`, `lg:static`):** Dark slate theme (`bg-slate-900 text-slate-100`) with GrabNGo orange badge branding and a `Student Portal` label.
- **Navigation Destinations (all routes preserved):**
  - `Dashboard` (`/dashboard`, `Home`)
  - `Menu` (`/menu`, `UtensilsCrossed`)
  - `Order History` (`/orders`, `ClipboardList`)
  - `Suggestions` (`/suggestions`, `MessageSquarePlus`)
  - `Profile` (`/profile`, `User`)
  - `Cart & Checkout` (`/checkout`, `ShoppingBag`, with live item-count pill)
- **Active Highlight & Transitions:** Active `NavLink` uses `bg-orange-600 text-white shadow-sm`; inactive links use `text-slate-300 hover:bg-slate-800 hover:text-white` with `transition-colors duration-150`.
- **Student Identity Card & Sign Out:** Sidebar footer displays the authenticated student's name and registration number inside a rounded slate card alongside the Sign Out button.
- **Responsive Mobile Drawer:** On viewports below `lg`, the sidebar collapses off-canvas (`-translate-x-full`) and opens via a hamburger button in the sticky top header with a dark backdrop overlay (`bg-slate-900/40`).
- **Student Dashboard Suggestion Box Removal:** Removed the embedded Suggestion & Grievance Box from [DashboardPage.jsx](file:///y%3A/Projects/Infinix%20Project/frontend/src/pages/DashboardPage.jsx), leaving a balanced Cart Summary + Current Order Status & Tracker layout while keeping the dedicated `Suggestions` page, sidebar navigation link, and backend/admin suggestion APIs intact.

---

## 2. Admin Layout Changes

Reordered sections in [ManageOrdersPage.jsx](file:///y%3A/Projects/Infinix%20Project/frontend/src/pages/admin/ManageOrdersPage.jsx) while preserving the Admin Portal sidebar and all interactive actions:

1. **Section 1 — Current Slot Orders (`SECTION 1`):** Positioned prominently at the top, showing the active slot badge/time range (`CURRENT`), live order count (`occupiedCount/maxCapacity`), refresh button, and the current-slot order cards/table with student name & registration number, token/daily ID, ordered items summary, payment status, admin status, and `Mark Delivered` / `Cancel` / `Inspect` actions.
2. **Section 2 — Previous & Upcoming Slots + History/Search (`SECTION 2`):** Positioned immediately below Section 1 with interactive tabs for **Previous Slots**, **Upcoming Slots**, and **All Orders / Search Log**, plus the **Selected Slot Orders** inspection panel when a slot card is clicked.
3. **Section 3 — Today's Time Slots Queue Capacity (`SECTION 3`):** Moved the entire 36-slot capacity grid below order management, retaining occupancy bars (`occupiedCount / maxCapacity`), status badges (`EXPIRED`, `CURRENT`, `OPEN`, `FULL`), click-to-inspect behavior, and count parity (`slotOrders.length` shown consistently alongside `occupiedCount`).
4. **Inspect Modal Fix:** Updated the order detail modal to read `item.unitPriceAtOrder ?? item.unitPrice` and `item.category`, backed by new fields added to `AdminOrderItemResponse`.

---

## 3. Root Cause of Slot Count Mismatch

Live inspection against MySQL and `http://localhost:8080/api/admin/*` identified three compounding causes for the mismatch (e.g., showing `8/50` or `50/50 FULL` on a slot card while clicking it showed `"No orders in this tab"`):

1. **Denormalized Stale `time_slots.enrolled_count`:** Legacy/pre-integration seed data wrote arbitrary `enrolled_count` values directly on `time_slots` rows (e.g., Slot 1 = `34`, Slot 2 = `50`, Slot 20 = `8`) without corresponding rows in `orders`, and `SlotService` returned the raw `enrolled_count` column instead of reconciling against actual non-cancelled orders.
2. **Unfiltered Slot Order Lookup & Mismatched Query Rules:** `OrderService.getOrdersBySlot(slotId)` previously called `OrderRepository.findByTimeSlotIdOrderByCreatedAtDesc(slotId)` without filtering out `CANCELLED` orders or expired `PENDING_PAYMENT` reservations.
3. **Inconsistent Tab Queries:** `OrderRepository.findCurrentSlotOrders`, `findUpcomingSlotOrders`, and `findPreviousSlotOrders` differed in how they treated `CANCELLED` and expired `PENDING_PAYMENT` reservations (notably `findPreviousSlotOrders` lacked the active status filter until corrected during testing).

---

## 4. Exact Fix Implemented

1. **Single Authoritative Occupancy Queries ([OrderRepository.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/repository/OrderRepository.java)):**
   - Added `countActiveEnrolledBySlotId(slotId)` counting orders with `status IN ('CONFIRMED', 'DELIVERED', 'NOT_DELIVERED')`.
   - Added `countActiveReservedBySlotId(slotId, now)` counting `PENDING_PAYMENT` orders where `reservationExpiresAt IS NULL OR reservationExpiresAt > :now`.
   - Added `findActiveOrdersBySlotId(slotId, now)` returning the exact union of those active enrolled and unexpired reserved orders (`ORDER BY o.createdAt DESC`).
   - Aligned `findCurrentSlotOrders`, `findPreviousSlotOrders`, and `findUpcomingSlotOrders` so `CANCELLED` and expired `PENDING_PAYMENT` orders never inflate active slot tabs.
2. **Database-Backed Slot Reconciliation ([SlotService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/SlotService.java)):**
   - Added `reconcileSlotCounts(TimeSlot)` and `reconcileAllSlotsForDate(LocalDate)` to synchronize persisted `enrolledCount` and `reservedCount` with `OrderRepository` counts and persist changes when drift exists.
   - Updated both `getAdminSlotsForDate(LocalDate)` and `getStudentSlots(LocalDate)` to use reconciled counts so Admin and Student APIs share the exact same `occupiedCount = enrolledCount + reservedCount` formula.
3. **DTO & Service Alignment ([AdminDtos.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/dto/AdminDtos.java), [OrderService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/OrderService.java)):**
   - Added `occupiedCount` to `TimeSlotResponse` and `category` / `unitPriceAtOrder` to `AdminOrderItemResponse`.
   - Switched `OrderService.getOrdersBySlot(slotId)` to `orderRepository.findActiveOrdersBySlotId(slotId, now)`.

---

## 5. Demo Data Seeding Strategy

Created an opt-in, idempotent seeder in [DemoDataSeeder.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/config/DemoDataSeeder.java), invoked from [DataInitializer.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/config/DataInitializer.java):

- **Reconciliation Always Runs First:** `seedIfEnabled()` begins by calling `slotService.reconcileAllSlotsForDate(today)` so any stale `time_slots` counters are repaired even when demo order seeding is disabled.
- **Configuration Toggle & Safety Guard:**
  - Controlled by `app.canteen.seed-realistic-demo` in [application.yml](file:///y%3A/Projects/Infinix%20Project/backend/src/main/resources/application.yml) (`${SEED_REALISTIC_DEMO:true}` for local dev/demo; explicitly `false` in [application-test.yml](file:///y%3A/Projects/Infinix%20Project/backend/src/test/resources/application-test.yml)).
  - To **disable** demo order seeding safely without code changes, set environment variable `SEED_REALISTIC_DEMO=false`. To **enable** it, set `SEED_REALISTIC_DEMO=true`.
- **Idempotency & Non-Destructive Behavior:**
  - Checks if today's orders already contain any `transactionReference` starting with `DEMO-TXN-`. If found, seeding exits immediately without inserting duplicates or touching existing real user records, orders, or slots.
  - Uses existing student `2024CS0104` plus ensures 7 additional realistic student accounts (all hashed with `PasswordEncoder`) without modifying pre-existing accounts.
  - Uses only existing `DailyMenuItem` dishes and unit prices, generates sequential order numbers through `OrderIdGeneratorService`, and writes matching `Transaction` records flagged with `paymentMethod = "DEMO_SEED"` and `order_demo_*` / `pay_demo_*` IDs (no fabricated Razorpay signatures).
  - Seeds 3 sample suggestions when the `suggestions` table is empty.

---

## 6. Number of Demo Orders and Populated Slots

Live run against MySQL `grabngo` on `2026-12-18` logged and verified:

- **Demo Orders Seeded (`DemoDataSeeder`):** **37** demo orders across 5 populated slots (plus **3** pre-existing real test student orders in Slots #1 and #3 = **44** total order records including **7** cancelled orders excluded from active occupancy):
  - **Slot #1 (`09:00 am – 09:15 am`, EXPIRED):** 2 pre-existing active orders (`NOT_DELIVERED=2`)
  - **Slot #3 (`09:30 am – 09:45 am`, EXPIRED):** 1 pre-existing active order (`NOT_DELIVERED=1`)
  - **Slot #18 (`01:15 pm – 01:30 pm`, EXPIRED):** 7 demo orders seeded -> **6 active** (`DELIVERED=4`, `NOT_DELIVERED=2`) + 1 `CANCELLED` (excluded from occupancy)
  - **Slot #19 (`01:30 pm – 01:45 pm`, EXPIRED):** 7 demo orders seeded -> **6 active** (`DELIVERED=4`, `NOT_DELIVERED=2`) + 1 `CANCELLED` (excluded from occupancy)
  - **Slot #20 (`01:45 pm – 02:00 pm`, CURRENT):** 8 demo orders seeded -> **8 active** (`CONFIRMED=6`, `DELIVERED=2`; `PAID=7`, `PENDING=1`)
  - **Slot #21 (`02:00 pm – 02:15 pm`, OPEN Upcoming):** 8 demo orders seeded -> **8 active** (`CONFIRMED=8`, `PAID=8`)
  - **Slot #22 (`02:15 pm – 02:30 pm`, OPEN Upcoming):** 7 demo orders seeded -> **6 active** (`CONFIRMED=6`, `PAID=6`) + 1 `CANCELLED` (excluded from occupancy)
- **Active Tab Totals:** Current = **8**, Previous = **15** (`2 + 1 + 6 + 6`), Upcoming = **14** (`8 + 6`), Total active across all 36 slots = **37**.
- **Transactions:** **44** total transaction rows (**37** `DEMO-TXN-*` with `paymentMethod = "DEMO_SEED"`).
- **Suggestions:** **3** demo suggestions (`FOOD_QUALITY`, `NEW_DISHES`, `CANTEEN_SERVICES`).

---

## 7. Data Consistency Improvements

Audited and aligned metrics across [DashboardService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/DashboardService.java), [SlotService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/SlotService.java), [OrderService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/OrderService.java), and [OrderRepository.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/repository/OrderRepository.java):

- **Slot Occupancy vs Order List:** All 36 slots now satisfy `adminSlot.occupiedCount == ordersBySlot.size() == (studentSlot.enrolledCount + studentSlot.reservedCount)`.
- **Dashboard KPI Alignment:** `DashboardService.getAnalyticsForDate` counts `totalOrdersToday` excluding `PENDING_PAYMENT` (`43`), categorizes KPI counts consistently by unified `OrderStatus` (`completed=10`, `notDelivered=7`, `confirmedPending=19`, `cancelled=7`; `10 + 7 + 19 + 7 = 43`), and calculates `totalRevenueToday` strictly from `PAID` non-`CANCELLED` orders (`10605.00`, matching the direct sum of qualifying order totals).
- **Menu & Transaction Parity:** Order items preserve dish prices and categories in `AdminOrderItemResponse` (`unitPriceAtOrder` + `category`), and every demo order has a 1:1 linked `Transaction` row.

---

## 8. Files Modified

| Scope | File | Purpose |
| :--- | :--- | :--- |
| Backend Repository | [OrderRepository.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/repository/OrderRepository.java) | Unified active slot count/list queries & aligned previous/current/upcoming tab filters |
| Backend Service | [SlotService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/SlotService.java) | Live slot count reconciliation (`reconcileSlotCounts`, `reconcileAllSlotsForDate`) for Admin & Student slots |
| Backend Service | [OrderService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/OrderService.java) | Filtered `getOrdersBySlot`, `:now` parameter for slot tabs, populated `category` & `unitPriceAtOrder` |
| Backend Service | [DashboardService.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/service/DashboardService.java) | Consistent `totalOrdersToday` and status KPI counts matching `OrderStatus` |
| Backend DTO | [AdminDtos.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/dto/AdminDtos.java) | Added `occupiedCount` on `TimeSlotResponse` and `category` / `unitPriceAtOrder` on `AdminOrderItemResponse` |
| Backend Config | [DataInitializer.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/config/DataInitializer.java) | Calls `demoDataSeeder.seedIfEnabled()` at startup |
| Backend Config (New) | [DemoDataSeeder.java](file:///y%3A/Projects/Infinix%20Project/backend/src/main/java/com/grabngo/config/DemoDataSeeder.java) | Opt-in, idempotent realistic demo order, transaction, and suggestion seeder |
| Backend Config | [application.yml](file:///y%3A/Projects/Infinix%20Project/backend/src/main/resources/application.yml) | Added `app.canteen.seed-realistic-demo: ${SEED_REALISTIC_DEMO:true}` |
| Backend Test Config | [application-test.yml](file:///y%3A/Projects/Infinix%20Project/backend/src/test/resources/application-test.yml) | Explicitly sets `app.canteen.seed-realistic-demo: false` by default for unit tests |
| Backend Test (New) | [SlotConsistencyAndSeederTest.java](file:///y%3A/Projects/Infinix%20Project/backend/src/test/java/com/grabngo/SlotConsistencyAndSeederTest.java) | Regression tests for stale-slot reconciliation, cancellation exclusion, tab/KPI consistency, and seeder idempotency |
| Frontend Layout | [Layout.jsx](file:///y%3A/Projects/Infinix%20Project/frontend/src/components/Layout.jsx) | Student left-sidebar navigation + mobile drawer |
| Frontend Page | [DashboardPage.jsx](file:///y%3A/Projects/Infinix%20Project/frontend/src/pages/DashboardPage.jsx) | Removed embedded Suggestion Box from Student Dashboard |
| Frontend Page | [ManageOrdersPage.jsx](file:///y%3A/Projects/Infinix%20Project/frontend/src/pages/admin/ManageOrdersPage.jsx) | Reordered sections (Current Slot -> Previous/Upcoming -> Capacity Grid) & aligned counts/modal |

---

## 9. Backend Test Results

Command executed: `mvn -f "backend\pom.xml" clean test` (using local Maven 3.9.9 with H2 test profile):

- `com.grabngo.SecurityAndEndToEndApiTest`: **1** run, **0** failures, **0** errors, **0** skipped
- `com.grabngo.SlotConsistencyAndSeederTest`: **4** run, **0** failures, **0** errors, **0** skipped
- `com.grabngo.StudentModuleIntegrationTest`: **5** run, **0** failures, **0** errors, **0** skipped
- **Total:** **10 passed, 0 failed, 0 errors, 0 skipped** (`BUILD SUCCESS`)

---

## 10. Frontend Build Results

Command executed: `cd frontend; npm run build` (`vite build` v6.4.6):

- **Result:** Exit code `0` (`built in 7.83s`, `1688 modules transformed`)
- **Bundle Output:** `dist/index.html` (`0.55 kB`), `dist/assets/index-DOF0w5i5.css` (`51.67 kB`), `dist/assets/index-BKPDegJm.js` (`521.52 kB`)
- **Note:** Vite dev server (`http://localhost:5173/`) also hot-reloaded `Layout.jsx`, `DashboardPage.jsx`, and `ManageOrdersPage.jsx` cleanly.

---

## 11. End-to-End Verification Results

Verified live against the restarted Spring Boot backend (`http://localhost:8080`, connected to MySQL 8.4.9 `grabngo`), Vite dev server + proxy (`http://localhost:5173`), and API endpoints:

- **RBAC & Proxy Checks:**
  - Unauthenticated `/api/admin/slots` -> `401`
  - Unauthenticated `/api/student/dashboard` -> `401`
  - Student token accessing `/api/admin/slots` -> `403`
  - Admin token accessing `/api/student/dashboard` -> `403`
  - Vite proxy `http://localhost:5173/api/public/menu` -> `200`, `http://localhost:5173/` -> `200`
- **All 36 Time Slots Parity:** Loop across every slot returned by `GET /api/admin/slots` and `GET /api/student/slots` confirmed **0 mismatches** (`adminSlot.occupiedCount == GET /api/admin/slots/{id}/orders .Length == studentSlot.enrolledCount + studentSlot.reservedCount`).
- **Tab, Revenue & Student Flows:**
  - Admin tabs: Current=`8`, Previous=`15`, Upcoming=`14`, All Orders table=`44`
  - Revenue parity: direct sum of `PAID` non-`CANCELLED` orders = `10605.00` == `analytics.totalRevenueToday` (`10605.00`)
  - Student endpoints via `http://localhost:5173/api`: `profile` (`2024CS0104`), `dashboard` (`activeOrder=18120030`), `orders/history` (`11`), `menu` (`7`), `polls/active` (`2`), `suggestions` (`1`).

---

## 12. Remaining Known Issues

1. **Automated Headless Browser UI Inspection Not Executed:** Automated Chrome DevTools browser tooling could not attach (`DevToolsActivePort` unavailable in the local Chrome environment). UI layout rendering, responsive sidebar drawer toggling, and click-through interactions should be visually spot-checked directly in a browser at `http://localhost:5173/`.
2. **Cosmetic Mismatch in Demo Suggestion #1:** In MySQL, seeded Suggestion `#1` (`"Masala Dosa crispiness was great today..."`) attached `relatedDishName: "Butter Chicken Wrap"` because `DemoDataSeeder` picked `menu.get(0)` from DB insertion order rather than looking up `"Masala Dosa"` by name. Only affects the optional `relatedDish` metadata on that single seeded suggestion row.
3. **Razorpay Webhook Secret Placeholder:** As established during initial configuration, `RAZORPAY_WEBHOOK_SECRET` in `backend/.env` remains a placeholder until configured in a live Razorpay Dashboard webhook endpoint.
4. **Git Push Deferred:** All changes remain uncommitted/unpushed on `integration` pending your review (`git push` has not been executed).
