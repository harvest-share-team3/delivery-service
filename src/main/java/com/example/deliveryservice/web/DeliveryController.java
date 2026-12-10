
package com.example.deliveryservice.web;

import com.example.deliveryservice.service.DeliveryService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

import com.example.deliveryservice.repository.DeliveryRepository.CompletedDelivery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;
import com.example.deliveryservice.repository.DeliveryRepository.CompletedDelivery;

@RestController
@RequestMapping("/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;

    public DeliveryController(DeliveryService deliveryService) {
        this.deliveryService = deliveryService;
    }

    @PostMapping("/{deliveryId}/complete")
    public ResponseEntity<CompletionResponse> completeDelivery(
            @PathVariable long deliveryId,
            @AuthenticationPrincipal Jwt jwt) {

        String shelterId = jwt.getSubject();

        deliveryService.completeDelivery(deliveryId, shelterId);

        return ResponseEntity.ok(
                new CompletionResponse(deliveryId, "DELIVERED"));
    }

    public record CompletionResponse(
            long deliveryId,
            String status
    ) {
    }

    @GetMapping("/completed")
    public ResponseEntity<List<CompletedDelivery>> getCompletedDeliveries(
            @RequestParam int year,
            @RequestParam int month,
            @AuthenticationPrincipal Jwt jwt) {

        String restaurantId = jwt.getSubject();

        try {
            List<CompletedDelivery> deliveries =
                    deliveryService.getCompletedDeliveries(
                            restaurantId, year, month);

            return ResponseEntity.ok(deliveries);

        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

}
