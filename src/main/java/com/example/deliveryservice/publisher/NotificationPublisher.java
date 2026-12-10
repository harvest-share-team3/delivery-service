package com.example.deliveryservice.publisher;

import com.example.deliveryservice.event.NotificationRequested;

import org.springframework.cloud.stream.function.StreamBridge;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

import com.example.deliveryservice.event.DriverAssigned;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class NotificationPublisher {

    private final StreamBridge streamBridge;

    public NotificationPublisher(StreamBridge streamBridge) {
        this.streamBridge = streamBridge;
    }

    public void publishDriverAssigned(
            long offerId,
            String restaurantId,
            String shelterId) {

        String trackingLink =
                "http://localhost:9000/delivery/" + offerId;

        publish(
                restaurantId,
                "A driver has been assigned to your donation!\n\n"
                        + "Track your delivery here: " + trackingLink
        );

        publish(
                shelterId,
                "A driver has been assigned to deliver your donation!\n\n"
                        + "Track your delivery here: " + trackingLink
        );
    }

    private void publish(String recipient, String message) {
        var event = new NotificationRequested(
                UUID.randomUUID(),
                recipient,
                "DRIVER_ASSIGNED",
                message,
                Instant.now()
        );

        boolean sent = streamBridge.send(
                "notificationRequested-out-0",
                event
        );

        if (!sent) {
            throw new IllegalStateException(
                    "Failed to publish notification for " + recipient);
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onDriverAssigned(DriverAssigned event) {
        publishDriverAssigned(
                event.offerId(),
                event.restaurantId(),
                event.shelterId()
        );
    }


}
