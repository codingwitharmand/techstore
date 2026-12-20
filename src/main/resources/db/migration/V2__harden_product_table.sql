-- Money as NUMERIC instead of floating point, NOT NULL constraints, audit timestamps and an index for the type filter.
ALTER TABLE product
    ALTER COLUMN brand        SET NOT NULL,
    ALTER COLUMN model        SET NOT NULL,
    ALTER COLUMN price        TYPE NUMERIC(12, 2),
    ALTER COLUMN price        SET NOT NULL,
    ALTER COLUMN product_type SET NOT NULL,
    ALTER COLUMN year         SET NOT NULL,
    ADD COLUMN created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN updated_at TIMESTAMP(6) WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX idx_product_type ON product (product_type);
