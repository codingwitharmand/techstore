-- Money as DECIMAL instead of floating point, NOT NULL constraints, audit timestamps and an index for the type filter.
ALTER TABLE product
    MODIFY brand        VARCHAR(255)   NOT NULL,
    MODIFY model        VARCHAR(255)   NOT NULL,
    MODIFY price        DECIMAL(12, 2) NOT NULL,
    MODIFY product_type VARCHAR(32)    NOT NULL,
    MODIFY year         INT            NOT NULL,
    ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    ADD COLUMN updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6);

CREATE INDEX idx_product_type ON product (product_type);
