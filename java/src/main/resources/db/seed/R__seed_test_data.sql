-- Local test data. Loaded only with the `local` profile (see application-local.yaml), never in tests or production.
-- Repeatable migration: Flyway re-runs it whenever this file changes.
-- Idempotent: fixed ids + ON CONFLICT DO NOTHING, so restarts neither duplicate rows nor reset updated balances.
-- To start over with fresh balances: `docker compose down`.

-- Each plan type around the edges of its interest rules.
INSERT INTO time_deposits (id, plan_type, days, balance)
VALUES (1, 'basic',   30,  10000.00),  -- no interest yet (first 30 days)
       (2, 'basic',   31,  10000.00),  -- 1% / 12
       (3, 'student', 365, 5000.00),   -- 3% / 12
       (4, 'student', 366, 5000.00),   -- no interest after one year
       (5, 'premium', 45,  20000.00),  -- no interest yet (starts after 45 days)
       (6, 'premium', 46,  20000.00)   -- 5% / 12
ON CONFLICT (id) DO NOTHING;

INSERT INTO withdrawals (id, time_deposit_id, amount, date)
VALUES (1, 2, 100.00, '2026-10-01'),
       (2, 3, 50.00,  '2026-09-15'),
       (3, 6, 500.00, '2026-09-20'),
       (4, 6, 250.00, '2026-10-20')
ON CONFLICT (id) DO NOTHING;

-- Explicit ids don't advance the identity sequences; move them past the seeded ids
-- so rows inserted later without an id don't collide.
SELECT setval(pg_get_serial_sequence('time_deposits', 'id'), (SELECT MAX(id) FROM time_deposits));
SELECT setval(pg_get_serial_sequence('withdrawals', 'id'), (SELECT MAX(id) FROM withdrawals));
