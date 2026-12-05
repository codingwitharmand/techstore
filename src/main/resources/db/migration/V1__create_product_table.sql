-- Product table as it existed before Flyway (created by Hibernate ddl-auto).
-- Databases that already have it are baselined at version 1 and skip this script.
CREATE TABLE IF NOT EXISTS product (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    brand        VARCHAR(255),
    model        VARCHAR(255),
    price        DOUBLE,
    product_type VARCHAR(32),
    year         INT,
    PRIMARY KEY (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;
