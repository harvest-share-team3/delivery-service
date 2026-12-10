
package com.example.deliveryservice.config;

import java.util.function.Consumer;

import com.example.deliveryservice.event.DeliveryRequested;
import com.example.deliveryservice.service.DeliveryService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DeliveryConsumers {

    private static final Logger log =
            LoggerFactory.getLogger(DeliveryConsumers.class);

    @Bean
    Consumer<DeliveryRequested> deliveryRequested(
            DeliveryService deliveryService) {

        return event -> {
            String driverId =
                    deliveryService.processDeliveryRequest(event);

            if (driverId == null) {
                log.info(
                        "Duplicate delivery event {}: ignored",
                        event.eventId()
                );
                return;
            }

            log.info(
                    "Delivery created and driver {} assigned to offer {}",
                    driverId,
                    event.offerId()
            );
        };
    }
}
