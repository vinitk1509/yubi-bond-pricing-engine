CREATE TABLE bonds (
    bond_id                 VARCHAR(64) PRIMARY KEY,
    issuer                  VARCHAR(128) NOT NULL,
    currency                VARCHAR(3) NOT NULL,
    face_value              NUMERIC(20, 6) NOT NULL CHECK (face_value > 0),
    coupon_rate             NUMERIC(12, 8) NOT NULL CHECK (coupon_rate >= 0 AND coupon_rate <= 1),
    issue_date              DATE NOT NULL,
    maturity_date           DATE NOT NULL CHECK (maturity_date > issue_date),
    coupon_frequency        VARCHAR(24) NOT NULL,
    redemption_value        NUMERIC(20, 6) NOT NULL CHECK (redemption_value > 0),
    day_count_convention    VARCHAR(24) NOT NULL,
    business_day_convention VARCHAR(24) NOT NULL,
    holiday_calendar_name   VARCHAR(64) NOT NULL,
    holiday_dates           TEXT NOT NULL DEFAULT '',
    end_of_month            BOOLEAN NOT NULL DEFAULT FALSE,
    stub_type               VARCHAR(24) NOT NULL,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE market_data_snapshots (
    snapshot_id             VARCHAR(64) PRIMARY KEY,
    currency                VARCHAR(3) NOT NULL,
    as_of_date              DATE NOT NULL,
    data_source             VARCHAR(128) NOT NULL,
    version                 INTEGER NOT NULL CHECK (version >= 1),
    synthetic               BOOLEAN NOT NULL DEFAULT TRUE,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_snapshot_currency_date_version UNIQUE (currency, as_of_date, version)
);

CREATE TABLE discount_curve_nodes (
    id                      BIGSERIAL PRIMARY KEY,
    snapshot_id             VARCHAR(64) NOT NULL REFERENCES market_data_snapshots(snapshot_id) ON DELETE CASCADE,
    maturity_date           DATE NOT NULL,
    discount_factor         NUMERIC(20, 10) NOT NULL CHECK (discount_factor > 0),
    CONSTRAINT uq_curve_node_snapshot_date UNIQUE (snapshot_id, maturity_date)
);

CREATE INDEX idx_curve_nodes_snapshot_date ON discount_curve_nodes (snapshot_id, maturity_date);

CREATE TABLE pricing_results (
    pricing_id                  VARCHAR(64) PRIMARY KEY,
    bond_id                     VARCHAR(64) NOT NULL REFERENCES bonds(bond_id),
    snapshot_id                 VARCHAR(64) NOT NULL REFERENCES market_data_snapshots(snapshot_id),
    pricing_date                DATE NOT NULL,
    settlement_date             DATE NOT NULL,
    currency                    VARCHAR(3) NOT NULL,
    dirty_monetary_value        NUMERIC(20, 4) NOT NULL CHECK (dirty_monetary_value >= 0),
    accrued_interest_monetary   NUMERIC(20, 4) NOT NULL CHECK (accrued_interest_monetary >= 0),
    dirty_price_per_100         NUMERIC(20, 6) NOT NULL CHECK (dirty_price_per_100 >= 0),
    accrued_interest_per_100    NUMERIC(20, 6) NOT NULL CHECK (accrued_interest_per_100 >= 0),
    clean_price_per_100         NUMERIC(20, 6) NOT NULL,
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_pricing_results_bond_settlement ON pricing_results (bond_id, settlement_date);

CREATE TABLE pricing_cash_flows (
    id                          BIGSERIAL PRIMARY KEY,
    pricing_id                  VARCHAR(64) NOT NULL REFERENCES pricing_results(pricing_id) ON DELETE CASCADE,
    sequence_number             INTEGER NOT NULL CHECK (sequence_number >= 1),
    cash_flow_type              VARCHAR(32) NOT NULL,
    accrual_start_date          DATE,
    accrual_end_date            DATE,
    payment_date                DATE NOT NULL,
    day_count_fraction          NUMERIC(20, 10),
    amount                      NUMERIC(20, 6) NOT NULL CHECK (amount >= 0),
    relative_discount_factor    NUMERIC(20, 10) NOT NULL CHECK (relative_discount_factor > 0),
    present_value               NUMERIC(20, 4) NOT NULL CHECK (present_value >= 0),
    CONSTRAINT uq_pricing_cash_flow_seq UNIQUE (pricing_id, sequence_number)
);
