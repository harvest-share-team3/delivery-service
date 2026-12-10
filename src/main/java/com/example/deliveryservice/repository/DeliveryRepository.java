
package com.example.deliveryservice.repository;

import com.example.deliveryservice.event.DeliveryRequested;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;

@Repository
public class DeliveryRepository {

    private final JdbcClient jdbc;

    public DeliveryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }


    @Transactional
    public boolean saveIfNew(DeliveryRequested event) {
        int insertedEvent = jdbc.sql("""
            INSERT INTO processed_event (event_id)
            VALUES (:eventId)
            ON CONFLICT DO NOTHING
            """)
                .param("eventId", event.eventId())
                .update();

        if (insertedEvent == 0) {
            return false;
        }


        int insertedDelivery = jdbc.sql("""
        INSERT INTO delivery
            (offer_id, restaurant_id, shelter_id,
             title, quantity, category, status, created_at)
        VALUES
            (:offerId, :restaurantId, :shelterId,
             :title, :quantity, :category, 'PENDING', :createdAt)
        ON CONFLICT (offer_id) DO NOTHING
        """)
                .param("offerId", event.offerId())
                .param("restaurantId", event.restaurantId())
                .param("shelterId", event.shelterId())
                .param("title", event.title())
                .param("quantity", event.quantity())
                .param("category", event.category())
                .param("createdAt",
                        java.sql.Timestamp.from(event.createdAt()))
                .update();


        return insertedDelivery == 1;
    }


    public boolean assignDriver(long deliveryId, String driverId) {
        int updated = jdbc.sql("""
            UPDATE delivery
            SET driver_id = :driverId,
                status = 'ASSIGNED',
                assigned_at = NOW()
            WHERE id = :deliveryId
              AND status = 'PENDING'
            """)
                .param("driverId", driverId)
                .param("deliveryId", deliveryId)
                .update();

        return updated == 1;
    }

    public long findDeliveryIdByOfferId(long offerId) {
        return jdbc.sql("""
            SELECT id
            FROM delivery
            WHERE offer_id = :offerId
            """)
                .param("offerId", offerId)
                .query(Long.class)
                .optional()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No delivery found for offer " + offerId));
    }

    public boolean completeDelivery(long deliveryId, String shelterId) {
        int updated = jdbc.sql("""
            UPDATE delivery
            SET status = 'DELIVERED',
                completed_at = NOW()
            WHERE id = :deliveryId
              AND shelter_id = :shelterId
              AND status = 'ASSIGNED'
            """)
                .param("deliveryId", deliveryId)
                .param("shelterId", shelterId)
                .update();

        return updated == 1;
    }

    public record DeliveryDetails(
            long id,
            String shelterId,
            String status
    ) {
    }

    public java.util.Optional<DeliveryDetails> findById(long deliveryId) {
        return jdbc.sql("""
            SELECT id, shelter_id, status
            FROM delivery
            WHERE id = :deliveryId
            """)
                .param("deliveryId", deliveryId)
                .query((rs, rowNum) -> new DeliveryDetails(
                        rs.getLong("id"),
                        rs.getString("shelter_id"),
                        rs.getString("status")
                ))
                .optional();
    }

    public record CompletedDelivery(
            Long donationId,
            String title,
            int quantity,
            String category,
            String shelter,
            Instant completedAt
    ) {
    }


    public List<CompletedDelivery> findCompletedDeliveries(
            String restaurantId,
            Instant start,
            Instant end) {

        return jdbc.sql("""
            SELECT offer_id, title, quantity,
                   category, shelter_id, completed_at
            FROM delivery
            WHERE restaurant_id = :restaurantId
              AND status = 'DELIVERED'
              AND completed_at >= :start
              AND completed_at < :end
            ORDER BY completed_at DESC
            """)
                .param("restaurantId", restaurantId)
                .param("start", java.sql.Timestamp.from(start))
                .param("end", java.sql.Timestamp.from(end))
                .query((rs, rowNum) -> new CompletedDelivery(
                        rs.getLong("offer_id"),
                        rs.getString("title"),
                        rs.getInt("quantity"),
                        rs.getString("category"),
                        rs.getString("shelter_id"),
                        rs.getTimestamp("completed_at").toInstant()
                ))
                .list();
    }

}
