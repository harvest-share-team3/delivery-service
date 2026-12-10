ALTER TABLE delivery
    ADD COLUMN title VARCHAR(255),
    ADD COLUMN quantity INTEGER,
    ADD COLUMN category VARCHAR(50);

ALTER TABLE delivery
    ADD CONSTRAINT delivery_quantity_positive
        CHECK (quantity > 0);
