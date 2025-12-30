-- 공연
INSERT INTO `show` (title, vip_price, r_price, s_price, a_price)
VALUES
    ('레미제라블', 150000, 120000, 90000, 60000),
    ('오페라의 유령', 170000, 140000, 110000, 80000);

-- 회차
INSERT INTO schedule (show_date, show_time, early_bird, show_id)
VALUES
    ('2026-12-25', '10:00:00', true, 1),
    ('2026-12-25', '14:00:00', false, 1),
    ('2026-12-25', '19:00:00', false, 1),

    ('2026-12-25', '11:00:00', true, 2),
    ('2026-12-25', '17:00:00', false, 2);

-- 좌석
INSERT INTO seat (row_no, col_no, grade, type)
WITH RECURSIVE
    seat_rows AS (
        SELECT 1 AS row_no
        UNION ALL
        SELECT row_no + 1 FROM seat_rows WHERE row_no < 20
    ),
    seat_cols AS (
        SELECT 1 AS col_no
        UNION ALL
        SELECT col_no + 1 FROM seat_cols WHERE col_no < 20
    )
SELECT
    sr.row_no,
    sc.col_no,
    CASE
        WHEN sr.row_no BETWEEN 1 AND 3 THEN 'VIP'
        WHEN sr.row_no BETWEEN 4 AND 8 THEN 'R'
        WHEN sr.row_no BETWEEN 9 AND 14 THEN 'S'
        ELSE 'A'
        END AS grade,
    CASE
        WHEN sc.col_no IN (19, 20) THEN 'COUPLE'
        ELSE 'NORMAL'
        END AS type
FROM seat_rows sr
         CROSS JOIN seat_cols sc;

-- 좌석 배정
INSERT INTO seat_assignment (
    status,
    user_id,
    hold_group_size,
    hold_expired_at,
    seat_id,
    schedule_id
)
SELECT
    'AVAILABLE'            AS status,
    0                      AS user_id,
    1                      AS hold_group_size,
    '2099-12-31 23:59:59'  AS hold_expired_at,
    s.id                   AS seat_id,
    sc.id                  AS schedule_id
FROM seat s
         CROSS JOIN schedule sc;