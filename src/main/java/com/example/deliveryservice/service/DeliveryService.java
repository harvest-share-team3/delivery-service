
package com.example.deliveryservice.service;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import com.example.deliveryservice.repository.DeliveryRepository;
import org.springframework.stereotype.Service;

import com.example.deliveryservice.event.DeliveryRequested;
import org.springframework.transaction.annotation.Transactional;

import com.example.deliveryservice.event.DriverAssigned;
import org.springframework.context.ApplicationEventPublisher;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;

import com.example.deliveryservice.repository.DeliveryRepository.CompletedDelivery;

@Service
public class DeliveryService {

    private static final List<String> TEST_DRIVERS = List.of(
            "045bc400-19f9-43df-9120-6b0559e68b74"
    );

    private final DeliveryRepository repository;
    private final ApplicationEventPublisher events;

    public DeliveryService(DeliveryRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    public String assignRandomDriver(long deliveryId) {
        int index = ThreadLocalRandom.current()
                .nextInt(TEST_DRIVERS.size());

        String driverId = TEST_DRIVERS.get(index);

        if (!repository.assignDriver(deliveryId, driverId)) {
            throw new IllegalStateException(
                    "Unable to assign driver to delivery " + deliveryId);
        }

        return driverId;
    }

    @Transactional
    public String processDeliveryRequest(DeliveryRequested event) {
        boolean created = repository.saveIfNew(event);

        if (!created) {
            return null;
        }

        long deliveryId = repository.findDeliveryIdByOfferId(
                event.offerId()
        );

        String driverId = assignRandomDriver(deliveryId);

        events.publishEvent(new DriverAssigned(
                event.offerId(),
                event.restaurantId(),
                event.shelterId()
        ));

        return driverId;
    }


    public boolean completeDelivery(long deliveryId, String shelterId) {
        if (shelterId == null || shelterId.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid shelter identity");
        }

        var delivery = repository.findById(deliveryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Delivery not found"));

        if (!delivery.shelterId().equals(shelterId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not authorized to complete this delivery");
        }

        if (!delivery.status().equals("ASSIGNED")) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery is not in ASSIGNED status");
        }

        boolean completed = repository.completeDelivery(
                deliveryId, shelterId);

        if (!completed) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Delivery state changed; please retry");
        }

        return true;
    }

    public List<CompletedDelivery> getCompletedDeliveries(
            String restaurantId,
            int year,
            int month) {

        if (restaurantId == null || restaurantId.isBlank()) {
            throw new IllegalArgumentException(
                    "Restaurant ID must not be empty");
        }

        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException(
                    "Year must be between 2000 and 2100");
        }

        if (month < 1 || month > 12) {
            throw new IllegalArgumentException(
                    "Month must be between 1 and 12");
        }

        YearMonth requestedMonth = YearMonth.of(year, month);

        var start = requestedMonth
                .atDay(1)
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);

        var end = requestedMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC);

        return repository.findCompletedDeliveries(
                restaurantId,
                start,
                end);
    }

}
