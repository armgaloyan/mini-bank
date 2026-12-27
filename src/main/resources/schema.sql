CREATE TABLE clients (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(128) NOT NULL,
    phone VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL
);


CREATE TABLE accounts (
    id BIGSERIAL PRIMARY KEY,
    client_id BIGINT NOT NULL REFERENCES clients (id),
    account_number VARCHAR(256) NOT NULL UNIQUE,
    currency VARCHAR(16) NOT NULL,
    balance NUMERIC(15, 2) NOT NULL,
    status VARCHAR(16) NOT NULL,
    opened_at TIMESTAMP NOT NULL,
    closed_at TIMESTAMP,
    CONSTRAINT balance_check_constraint CHECK (balance >= 0),
    CONSTRAINT accounts_status_check_constraint CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED'))
);


CREATE TABLE transfers (
    id BIGSERIAL PRIMARY KEY,
    from_account_id BIGINT NOT NULL REFERENCES accounts (id),
    to_account_id BIGINT NOT NULL REFERENCES accounts (id),
    amount NUMERIC(15, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    comment VARCHAR(256),
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT amount_check_constraint CHECK (amount > 0),
    CONSTRAINT transfers_status_check_constraint CHECK (status IN ('CREATED', 'SUCCESS', 'FAILED'))
);