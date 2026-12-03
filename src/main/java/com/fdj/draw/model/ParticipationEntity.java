package com.fdj.draw.model;

import io.quarkus.mongodb.panache.common.MongoEntity;
import org.bson.codecs.pojo.annotations.BsonId;
import java.time.Instant;

/**
 * MongoDB document storing individual draw participations.
 * Uses participationId directly as MongoDB _id to enforce O(1) idempotency.
 */
@MongoEntity(collection = "participations")
public class ParticipationEntity {

    @BsonId
    public String participationId;
    public String playerId;
    public String drawId;
    public Instant participationDate;
    public boolean winner;

    public static ParticipationEntity fromEvent(ParticipationEvent event) {
        ParticipationEntity entity = new ParticipationEntity();
        entity.participationId = event.participationId();
        entity.playerId = event.playerId();
        entity.drawId = event.drawId();
        entity.participationDate = event.participationDate();
        entity.winner = event.winner();
        return entity;
    }
}
