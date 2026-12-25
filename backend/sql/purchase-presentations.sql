-- Run once before upgrading the application on an existing MySQL database.
-- Nullable metadata preserves legacy rows. Both wider amounts retain ten integer digits.
ALTER TABLE product_batches MODIFY COLUMN purchase_price DECIMAL(22,12) NOT NULL;
ALTER TABLE purchase_details
    MODIFY COLUMN unit_cost DECIMAL(22,12) NOT NULL,
    ADD COLUMN presentation VARCHAR(16) NULL,
    ADD COLUMN presentation_quantity INT NULL,
    ADD COLUMN units_per_package INT NULL,
    ADD COLUMN presentation_cost DECIMAL(12,2) NULL,
    ADD COLUMN entry_date DATE NULL,
    ADD COLUMN expiration_date DATE NULL;
