CREATE TABLE IF NOT EXISTS clients (
    id VARCHAR(64) PRIMARY KEY,
    client_type VARCHAR(16) NOT NULL
        CHECK (client_type IN ('PRIVATE', 'CORPORATE')),
    full_name VARCHAR(255) NOT NULL,
    phone VARCHAR(32) NOT NULL,
    company_name VARCHAR(255),
    labor_discount_percent NUMERIC(5, 2)
        CHECK (labor_discount_percent BETWEEN 0 AND 100),
    parts_discount_percent NUMERIC(5, 2)
        CHECK (parts_discount_percent BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS cars (
    vin VARCHAR(64) PRIMARY KEY,
    brand VARCHAR(100),
    model VARCHAR(100),
    year INT NOT NULL,
    owner_id VARCHAR(64) NOT NULL REFERENCES clients(id)
);

CREATE TABLE IF NOT EXISTS mechanics (
    id VARCHAR(64) PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    specialization VARCHAR(32) NOT NULL
        CHECK (specialization IN ('ENGINE', 'BRAKES', 'SUSPENSION', 'DIAGNOSTICS', 'GENERAL')),
    busy BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS repair_orders (
    id VARCHAR(64) PRIMARY KEY,
    car_vin VARCHAR(64) NOT NULL REFERENCES cars(vin),
    mechanic_id VARCHAR(64) REFERENCES mechanics(id),
    status VARCHAR(32) NOT NULL
        CHECK (status IN ('CREATED', 'DIAGNOSED', 'APPROVED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED')),
    priority VARCHAR(32) NOT NULL
        CHECK (priority IN ('NORMAL', 'URGENT')),
    final_price NUMERIC(12, 2),
    completed_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS service_tasks (
    id VARCHAR(64) PRIMARY KEY,
    order_id VARCHAR(64) NOT NULL REFERENCES repair_orders(id) ON DELETE CASCADE,
    position INT NOT NULL,
    description VARCHAR(255) NOT NULL,
    parts_cost NUMERIC(12, 2) NOT NULL CHECK (parts_cost >= 0),
    labor_cost NUMERIC(12, 2) NOT NULL CHECK (labor_cost >= 0),
    required_specialization VARCHAR(32) NOT NULL
        CHECK (required_specialization IN ('ENGINE', 'BRAKES', 'SUSPENSION', 'DIAGNOSTICS', 'GENERAL')),
    status VARCHAR(32) NOT NULL
        CHECK (status IN ('PENDING', 'COMPLETED')),
    UNIQUE (order_id, position)
);

CREATE TABLE IF NOT EXISTS order_events (
    order_id VARCHAR(64) NOT NULL REFERENCES repair_orders(id) ON DELETE CASCADE,
    position INT NOT NULL,
    occurred_at TIMESTAMP NOT NULL,
    type VARCHAR(32) NOT NULL,
    description VARCHAR(500) NOT NULL,
    PRIMARY KEY (order_id, position)
);

CREATE INDEX IF NOT EXISTS idx_repair_orders_status ON repair_orders(status);
CREATE INDEX IF NOT EXISTS idx_repair_orders_car_vin ON repair_orders(car_vin);
CREATE INDEX IF NOT EXISTS idx_repair_orders_mechanic_id ON repair_orders(mechanic_id);
CREATE INDEX IF NOT EXISTS idx_service_tasks_order_id ON service_tasks(order_id);
