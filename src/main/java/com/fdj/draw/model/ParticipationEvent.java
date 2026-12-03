package com.fdj.draw.model;

import java.time.Instant;

/**
 * Inbound Kafka event representing a player's participation in a specific draw.
 */
public record ParticipationEvent(
        String participationId,
        String playerId,
        String drawId,
        Instant participationDate,
        boolean winner
) {
}
