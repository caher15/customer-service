DROP DATABASE IF EXISTS sellers_customers;

CREATE DATABASE sellers_customers
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;      

USE sellers_customers;


CREATE TABLE customer (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(150) NOT NULL,
    phone       VARCHAR(10)  NOT NULL,                  -- PhoneNumber value object: always 10 digits
    status      VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),

    CONSTRAINT pk_customer        PRIMARY KEY (id),
    CONSTRAINT uk_customer_phone  UNIQUE (phone),       -- source of the 409 Conflict
    CONSTRAINT chk_customer_name  CHECK (CHAR_LENGTH(TRIM(name)) > 0),
    CONSTRAINT chk_customer_phone CHECK (phone REGEXP '^[0-9]{10}$'),
    CONSTRAINT chk_customer_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE = InnoDB;

CREATE INDEX idx_customer_status ON customer (status);


CREATE TABLE customer_visit_day (
    customer_id BIGINT     NOT NULL,
    visit_day   VARCHAR(3) NOT NULL,

    CONSTRAINT pk_customer_visit_day PRIMARY KEY (customer_id, visit_day),
    CONSTRAINT fk_visit_day_customer FOREIGN KEY (customer_id)
        REFERENCES customer (id)
        ON DELETE CASCADE,                      
    CONSTRAINT chk_visit_day CHECK (visit_day IN ('MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT'))  
) ENGINE = InnoDB;


CREATE TABLE visit (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    customer_id BIGINT        NOT NULL,
    visit_date  DATE          NOT NULL,
    outcome     VARCHAR(10)   NOT NULL,
    amount      DECIMAL(10,2) NOT NULL DEFAULT 0.00,

    CONSTRAINT pk_visit          PRIMARY KEY (id),
    CONSTRAINT fk_visit_customer FOREIGN KEY (customer_id)
        REFERENCES customer (id),                      
    CONSTRAINT chk_visit_outcome CHECK (outcome IN ('SALE', 'NO_SALE')),
    CONSTRAINT chk_visit_amount  CHECK (amount >= 0),
    CONSTRAINT chk_visit_no_sale_amount CHECK (outcome = 'SALE' OR amount = 0)
) ENGINE = InnoDB;

-- order by date
CREATE INDEX idx_visit_customer_date ON visit (customer_id, visit_date);

