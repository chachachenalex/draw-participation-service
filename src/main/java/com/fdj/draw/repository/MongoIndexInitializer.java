package com.fdj.draw.repository;

import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.quarkus.arc.profile.UnlessBuildProfile;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Creates MongoDB compound and partial indexes on startup in dev and prod profiles.
 */
@ApplicationScoped
@UnlessBuildProfile("test")
public class MongoIndexInitializer {

    @Inject
    ParticipationRepository participationRepository;

    void onStart(@Observes StartupEvent ev) {
        participationRepository.mongoCollection().createIndex(
                Indexes.compoundIndex(Indexes.ascending("playerId"), Indexes.descending("participationDate")),
                new IndexOptions().name("idx_player_date")
        );

        participationRepository.mongoCollection().createIndex(
                Indexes.compoundIndex(Indexes.ascending("drawId"), Indexes.descending("participationDate")),
                new IndexOptions()
                        .name("idx_draw_winners_partial")
                        .partialFilterExpression(Filters.eq("winner", true))
        );
    }
}
