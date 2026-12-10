
CREATE TABLE delivery (
    id BIGSERIAL PRIMARY KEY,
    offer_id BIGINT NOT NULL UNIQUE,

    restaurant_id VARCHAR(255) NOT NULL,
    shelter_id VARCHAR(255) NOT NULL,
    driver_id VARCHAR(255),

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
      CHECK (status IN (
                        'PENDING',
                        'ASSIGNED',
                        'PICKED_UP',
                        'DELIVERED'
          )),

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    assigned_at TIMESTAMPTZ,
    picked_up_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ
);

CREATE INDEX idx_delivery_restaurant_completed
    ON delivery (restaurant_id, completed_at)
    WHERE status = 'DELIVERED';
