package com.fdj.draw.dto;

import java.time.Instant;

public record DrawStatsResponse(
        String drawId,
        long totalParticipations,
        long totalWinners,
        double winRatePercent,
        Instant lastUpdatedAt
) {
}
