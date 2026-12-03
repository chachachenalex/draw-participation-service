package com.fdj.draw.repository;

import com.fdj.draw.model.DrawStatsEntity;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.UpdateOptions;
import com.mongodb.client.model.Updates;
import io.quarkus.mongodb.panache.PanacheMongoRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;

@ApplicationScoped
public class DrawStatsRepository implements PanacheMongoRepositoryBase<DrawStatsEntity, String> {

    /**
     * Atomically increments draw counters using MongoDB $inc + upsert.
     * Only invoked when a new (non-duplicate) participation is persisted.
     */
    public void incrementStats(String drawId, boolean isWinner) {
        mongoCollection().updateOne(
                Filters.eq("_id", drawId),
                Updates.combine(
                        Updates.inc("totalParticipations", 1L),
                        Updates.inc("totalWinners", isWinner ? 1L : 0L),
                        Updates.set("lastUpdatedAt", Instant.now())
                ),
                new UpdateOptions().upsert(true)
        );
    }
}
