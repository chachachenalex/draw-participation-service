package com.fdj.draw.model;

import io.quarkus.mongodb.panache.common.MongoEntity;
import org.bson.codecs.pojo.annotations.BsonId;
import java.time.Instant;

/**
 * Pre-aggregated read model (lightweight CQRS) providing O(1) statistics per draw.
 */
@MongoEntity(collection = "draw_stats")
public class DrawStatsEntity {

    @BsonId
    public String drawId;
    public long totalParticipations;
    public long totalWinners;
    public Instant lastUpdatedAt;
}
