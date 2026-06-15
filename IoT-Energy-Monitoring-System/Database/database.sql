CREATE TABLE measurements (
    id SERIAL PRIMARY KEY,
    current_value DOUBLE PRECISION,
    power_value DOUBLE PRECISION,
    energy_kwh DOUBLE PRECISION,
    status VARCHAR(30),
    relay_state VARCHAR(10),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE settings (
    id SERIAL PRIMARY KEY,
    threshold DOUBLE PRECISION,
    price_per_kwh DOUBLE PRECISION,
    notifications_enabled BOOLEAN
);

INSERT INTO settings (threshold, price_per_kwh, notifications_enabled)
VALUES (0.65, 0.14986, true);
