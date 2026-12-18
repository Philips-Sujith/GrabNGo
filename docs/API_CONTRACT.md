# GrabNGo Shared API & Database Integration Contract

This document defines the shared schema, status transitions, and REST contracts between the **Admin**, **Student**, and **Payment** modules.

## 1. Shared Database Tables (MySQL)

- `admins` (`admin_unique_id` non-editable, BCrypt `password_hash`)
- `students` (`registration_number` unique, BCrypt `password_hash`)
- `canteen_settings` (opening/closing times, 15-min slot duration, 50 max slot capacity, timezone `Asia/Kolkata`)
- `dishes` (permanent dish catalogue; never wiped on daily reset)
- `daily_menus` + `daily_menu_items` (per-day availability and remaining servings)
- `time_slots` (per-day 15-min slots with optimistic `@Version` + atomic SQL capacity update)
- `daily_order_sequences` (pessimistic lock sequence for unique 8-digit `DDMMXXXX` daily order tokens)
- `orders` + `order_items` (internal primary key `id`, unique customer-facing token `daily_order_id`, and `unit_price_at_order` snapshots so historical analytics never change)
- `payment_transactions` (real persisted payment records with `razorpay_payment_id` and `transaction_reference`)
- `polls`, `poll_options`, `votes` (`uk_vote_poll_student` guarantees one vote per student per poll)

## 2. Key Shared Business Rules

1. **Menu Availability**:
   - `remainingQuantity == 0` transitions `availabilityStatus` to `LOW_QUANTITY` (students **can** still order).
   - Only `FINISHED` or `REMOVED` prevents students from ordering (`orderable = false`).
2. **Slot Capacity**:
   - Use `TimeSlotRepository.incrementEnrolledCountIfAvailable(slotId)` inside a `@Transactional` boundary to atomically enforce `enrolled_count < max_capacity` (50).
3. **Order Token Format (`orderTokenId: "DDMMXXXX"`)**:
   - Customer-facing order tokens always contain **8 digits** in `DDMMXXXX` format, where `DD` is the 2-digit day and `MM` is the 2-digit month in `Asia/Kolkata` at order creation time, and `XXXX` is a zero-padded sequential daily counter starting at `0001` (max `9999` orders/day).
   - Examples: `18120001` (1st order on 18 Dec), `18120002` (2nd order on 18 Dec), `01010001` (1st order on 1 Jan).
   - `orderTokenId` is strictly the customer-facing pickup token — distinct from the internal database primary key `id` and Razorpay `razorpayPaymentId`.
4. **Order Status Sync**:
   - Admin `DELIVERED` -> sets Student `student_status = RECEIVED` and records `delivered_at`.
   - Scheduled backend job (`CanteenScheduledJobs`) marks expired uncollected `CONFIRMED` orders as `NOT_DELIVERED` for both admin and student portals.
   - Admin `CANCELLED` -> sets `student_status = CANCELLED`, releases slot capacity if not expired, and sets order `payment_status = REFUND_PENDING` without falsely altering `PaymentTransaction` status to `REFUNDED`.

## 3. Endpoints

### Authentication
- `POST /api/auth/admin/login` — `{ adminUniqueId, password }` -> JWT (`ROLE_ADMIN`). Student accounts are rejected.
- `POST /api/auth/student/login` — `{ registrationNumber, password }` -> JWT (`ROLE_STUDENT`).

### Shared Public & Student Endpoints
- `GET /api/public/menu?date=YYYY-MM-DD&category=VEG|NON_VEG`
- `GET /api/public/slots?date=YYYY-MM-DD`
- `GET /api/public/polls`
- `GET /api/student/orders` (Student JWT)
- `POST /api/student/orders` (Student JWT)
- `POST /api/student/polls/{id}/vote` (Student JWT)

### Admin Endpoints (`Authorization: Bearer <admin-jwt>`, `ROLE_ADMIN`)
- `GET /api/admin/dashboard/analytics?date=YYYY-MM-DD`
- `GET /api/admin/menu`, `POST /api/admin/menu`, `PUT /api/admin/menu/{id}`, `PATCH /api/admin/menu/{id}/availability`, `DELETE /api/admin/menu/{id}`, `POST /api/admin/menu/reset`
- `GET /api/admin/slots`, `GET /api/admin/slots/{id}/orders`, `GET /api/admin/slots/config`, `PUT /api/admin/slots/config`
- `GET /api/admin/orders`, `GET /api/admin/orders/current`, `GET /api/admin/orders/previous`, `GET /api/admin/orders/upcoming`, `GET /api/admin/orders/search?q=...`, `GET /api/admin/orders/{id}`, `PATCH /api/admin/orders/{id}/deliver`, `PATCH /api/admin/orders/{id}/cancel`
- `GET /api/admin/transactions?search=...&status=...&fromDate=...&toDate=...&page=0&size=20`
- `GET /api/admin/polls`, `POST /api/admin/polls`, `PATCH /api/admin/polls/{id}/publish`, `PATCH /api/admin/polls/{id}/close`, `GET /api/admin/polls/{id}/results`, `PATCH /api/admin/polls/{id}/winner`, `POST /api/admin/polls/{id}/introduce-to-menu`
- `GET /api/admin/profile`, `PUT /api/admin/profile`, `PUT /api/admin/profile/password`
