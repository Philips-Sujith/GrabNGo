-- Safe non-destructive migration for any pre-existing MySQL database
-- that still contains legacy `GNG-yyyyMMdd-XXXX` values in `orders.daily_order_id`.
-- Fresh databases seeded by DataInitializer already generate 8-digit `DDMMXXXX` tokens.

-- 1. Convert legacy `GNG-yyyyMMdd-XXXX` tokens to `DDMMXXXX` while preserving order PKs and FK references
UPDATE orders
SET daily_order_id = CONCAT(
    SUBSTRING(daily_order_id, 11, 2),
    SUBSTRING(daily_order_id, 9, 2),
    SUBSTRING(daily_order_id, 14, 4)
)
WHERE daily_order_id LIKE 'GNG-%'
  AND CHAR_LENGTH(daily_order_id) = 17;

-- 2. Ensure unique index exists on `orders.daily_order_id`
-- (Already enforced by JPA @Index(name = "idx_order_daily_id", columnList = "daily_order_id", unique = true))
