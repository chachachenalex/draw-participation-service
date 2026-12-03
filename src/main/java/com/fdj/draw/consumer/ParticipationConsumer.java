package com.fdj.draw.consumer;

import com.fdj.draw.model.ParticipationEntity;
import com.fdj.draw.model.ParticipationEvent;
import com.fdj.draw.repository.DrawStatsRepository;
import com.fdj.draw.repository.ParticipationRepository;
import io.smallrye.common.annotation.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.reactive.messaging.Incoming;
import org.jboss.logging.Logger;

/**
 * Consumes participation events from Kafka under At-Least-Once delivery semantics.
 * Annotated with @Blocking to offload synchronous MongoDB I/O onto Quarkus worker threads.
 */
@ApplicationScoped
public class ParticipationConsumer {

    private static final Logger LOG = Logger.getLogger(ParticipationConsumer.class);

    @Inject
    ParticipationRepository participationRepository;

    @Inject
    DrawStatsRepository drawStatsRepository;

    @Incoming("participations-in")
    @Blocking
    public void consume(ParticipationEvent event) {
        validate(event);

        ParticipationEntity entity = ParticipationEntity.fromEvent(event);
        boolean isNew = participationRepository.insertIfAbsent(entity);

        if (isNew) {
            drawStatsRepository.incrementStats(event.drawId(), event.winner());
        } else {
            LOG.debugf("Duplicate participation event ignored idempotently: %s", event.participationId());
        }
    }

    private void validate(ParticipationEvent event) {
        if (event == null
                || isBlank(event.participationId())
                || isBlank(event.playerId())
                || isBlank(event.drawId())
                || event.participationDate() == null) {
            throw new IllegalArgumentException("Invalid participation event payload: missing mandatory fields");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
