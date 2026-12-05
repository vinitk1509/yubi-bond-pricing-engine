-- Synthetic evaluation market data and sample bond (clearly labeled [SYNTHETIC])
INSERT INTO market_data_snapshots (snapshot_id, currency, as_of_date, data_source, version, synthetic)
VALUES
    ('SYNTH-INR-2025-06-01', 'INR', DATE '2025-06-01', '[SYNTHETIC] Yubi Demo INR Zero Curve', 1, TRUE),
    ('SYNTH-USD-2025-06-01', 'USD', DATE '2025-06-01', '[SYNTHETIC] Yubi Demo USD Zero Curve', 1, TRUE);

INSERT INTO discount_curve_nodes (snapshot_id, maturity_date, discount_factor)
VALUES
    ('SYNTH-INR-2025-06-01', DATE '2025-06-01', 1.0000000000),
    ('SYNTH-INR-2025-06-01', DATE '2025-12-01', 0.9675000000),
    ('SYNTH-INR-2025-06-01', DATE '2026-06-01', 0.9345000000),
    ('SYNTH-INR-2025-06-01', DATE '2027-06-01', 0.8730000000),
    ('SYNTH-INR-2025-06-01', DATE '2028-06-01', 0.8150000000),
    ('SYNTH-INR-2025-06-01', DATE '2030-06-01', 0.7120000000),

    ('SYNTH-USD-2025-06-01', DATE '2025-06-01', 1.0000000000),
    ('SYNTH-USD-2025-06-01', DATE '2026-06-01', 0.9550000000),
    ('SYNTH-USD-2025-06-01', DATE '2028-06-01', 0.8720000000),
    ('SYNTH-USD-2025-06-01', DATE '2030-06-01', 0.7960000000);

INSERT INTO bonds (
    bond_id, issuer, currency, face_value, coupon_rate,
    issue_date, maturity_date, coupon_frequency, redemption_value,
    day_count_convention, business_day_convention, holiday_calendar_name,
    holiday_dates, end_of_month, stub_type
)
VALUES (
    'YUBI-DEMO-INR-2028',
    'Yubi Demo Treasury',
    'INR',
    1000.000000,
    0.07500000,
    DATE '2025-01-15',
    DATE '2028-01-15',
    'SEMI_ANNUAL',
    1000.000000,
    'ACT_365F',
    'MODIFIED_FOLLOWING',
    'WEEKEND_ONLY',
    '',
    FALSE,
    'NONE'
);
