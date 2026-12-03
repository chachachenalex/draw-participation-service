package com.fdj.draw.repository;

import com.fdj.draw.model.ParticipationEntity;
import com.mongodb.MongoWriteException;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.quarkus.mongodb.panache.PanacheMongoRepositoryBase;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.List;

@ApplicationScoped
public class ParticipationRepository implements PanacheMongoRepositoryBase<ParticipationEntity, String> {

    /**
     * Inserts a participation idempotently.
     *
     * @return true if inserted for the first time; false if duplicate event was already processed.
     */
    public boolean insertIfAbsent(ParticipationEntity entity) {
        try {
            persist(entity);
            return true;
        } catch (MongoWriteException ex) {
            if (ex.getError().getCode() == 11000) {
                return false;
            }
            throw ex;
        }
    }

    public List<ParticipationEntity> findByPlayerId(String playerId, int page, int size) {
        return find("playerId", Sort.descending("participationDate"), playerId)
                .page(Page.of(page, size))
                .list();
    }

    public long countByPlayerId(String playerId) {
        return count("playerId", playerId);
    }

    public List<ParticipationEntity> findWinnersByDrawId(String drawId, int page, int size) {
        return find("drawId = ?1 and winner = true", Sort.descending("participationDate"), drawId)
                .page(Page.of(page, size))
                .list();
    }

    public long countWinnersByDrawId(String drawId) {
        return count("drawId = ?1 and winner = true", drawId);
    }
}
