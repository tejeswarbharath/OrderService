package com.practical.orderapplication.outbox;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxClaimService {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public OutboxClaimService(
            NamedParameterJdbcTemplate jdbcTemplate) {

        this.jdbcTemplate = jdbcTemplate;
    }

    // STEP 1: Claim pending events safely.
    @Transactional
    public List<ClaimedOutboxEvent> claimBatch(
            int batchSize,
            int leaseSeconds) {

        UUID lockToken = UUID.randomUUID();

        String sql = """
            WITH candidates AS (

                SELECT id

                FROM outbox_events

                WHERE
                    (
                        status = 'PENDING'
                        AND next_attempt_at <= CURRENT_TIMESTAMP
                    )
                    OR
                    (
                        status = 'IN_PROGRESS'
                        AND locked_until < CURRENT_TIMESTAMP
                    )

                ORDER BY created_at

                FOR UPDATE SKIP LOCKED

                LIMIT :batchSize
            )

            UPDATE outbox_events e

            SET
                status = 'IN_PROGRESS',
                attempts = e.attempts + 1,
                locked_until =
                    CURRENT_TIMESTAMP +
                    (:leaseSeconds * INTERVAL '1 second'),
                locked_by = :lockToken,
                updated_at = CURRENT_TIMESTAMP

            FROM candidates c

            WHERE e.id = c.id

            RETURNING
                e.id,
                e.aggregate_id,
                e.event_payload,
                e.attempts,
                e.locked_by
            """;

        MapSqlParameterSource parameters =
                new MapSqlParameterSource()
                        .addValue("batchSize", batchSize)
                        .addValue("leaseSeconds", leaseSeconds)
                        .addValue("lockToken", lockToken);

        return jdbcTemplate.query(
                sql,
                parameters,
                (rs, rowNum) -> new ClaimedOutboxEvent(
                        rs.getObject("id", UUID.class),
                        rs.getString("aggregate_id"),
                        rs.getString("event_payload"),
                        rs.getInt("attempts"),
                        rs.getObject("locked_by", UUID.class)
                )
        );
    }

    // STEP 2: Mark event as successfully published.
    @Transactional
    public void markPublished(ClaimedOutboxEvent event) {

        String sql = """
            UPDATE outbox_events

            SET
                status = 'PUBLISHED',
                published_at = CURRENT_TIMESTAMP,
                updated_at = CURRENT_TIMESTAMP,
                locked_until = NULL,
                locked_by = NULL,
                last_error = NULL

            WHERE
                id = :id
                AND status = 'IN_PROGRESS'
                AND locked_by = :lockToken
            """;

        MapSqlParameterSource parameters =
                new MapSqlParameterSource()
                        .addValue("id", event.id())
                        .addValue("lockToken", event.lockToken());

        int updated = jdbcTemplate.update(sql, parameters);

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not mark Outbox event as published: "
                            + event.id()
            );
        }
    }

    // STEP 3: Schedule failed publication for retry.
    @Transactional
    public void markForRetry(
            ClaimedOutboxEvent event,
            Exception exception,
            int maxAttempts) {

        boolean exhausted = event.attempts() >= maxAttempts;

        String status = exhausted ? "FAILED" : "PENDING";

        // Exponential backoff: 1, 2, 4, 8... up to 256 seconds.
        long delaySeconds = Math.min(
                300L,
                1L << Math.min(event.attempts() - 1, 8)
        );

        String errorMessage = exception.toString();

        if (errorMessage.length() > 4000) {
            errorMessage = errorMessage.substring(0, 4000);
        }

        String sql = """
            UPDATE outbox_events

            SET
                status = :status,

                next_attempt_at =
                    CURRENT_TIMESTAMP +
                    (:delaySeconds * INTERVAL '1 second'),

                last_error = :lastError,

                locked_until = NULL,

                locked_by = NULL,

                updated_at = CURRENT_TIMESTAMP

            WHERE
                id = :id
                AND status = 'IN_PROGRESS'
                AND locked_by = :lockToken
            """;

        MapSqlParameterSource parameters =
                new MapSqlParameterSource()
                        .addValue("status", status)
                        .addValue("delaySeconds", delaySeconds)
                        .addValue("lastError", errorMessage)
                        .addValue("id", event.id())
                        .addValue("lockToken", event.lockToken());

        int updated = jdbcTemplate.update(sql, parameters);

        if (updated != 1) {
            throw new IllegalStateException(
                    "Could not update Outbox retry state: "
                            + event.id()
            );
        }
    }
}
