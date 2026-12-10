
package com.example.deliveryservice.event;

import java.time.Instant;
import java.util.UUID;

public record DeliveryRequested(
        UUID eventId,
        Long offerId,
        String restaurantId,
        String shelterId,
        String title,
        Integer quantity,
        String category,
        Instant createdAt
) {
}
