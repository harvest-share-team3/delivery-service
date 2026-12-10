package com.example.deliveryservice.event;

public record DriverAssigned(
        long offerId,
        String restaurantId,
        String shelterId
) {
}
