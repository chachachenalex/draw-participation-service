package com.fdj.draw.consumer;

import com.fdj.draw.model.ParticipationEntity;
import com.fdj.draw.model.ParticipationEvent;
import com.fdj.draw.repository.DrawStatsRepository;
import com.fdj.draw.repository.ParticipationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

class ParticipationConsumerTest {

    private ParticipationRepository participationRepository;
    private DrawStatsRepository drawStatsRepository;
    private ParticipationConsumer consumer;

    @BeforeEach
    void setUp() {
        participationRepository = Mockito.mock(ParticipationRepository.class);
        drawStatsRepository = Mockito.mock(DrawStatsRepository.class);
        consumer = new ParticipationConsumer();
        consumer.participationRepository = participationRepository;
        consumer.drawStatsRepository = drawStatsRepository;
    }

    @Test
    void shouldPersistAndIncrementStatsWhenNewEventArrives() {
        ParticipationEvent event = new ParticipationEvent("p-1", "u-1", "d-1", Instant.now(), true);
        when(participationRepository.insertIfAbsent(any(ParticipationEntity.class))).thenReturn(true);

        consumer.consume(event);

        verify(participationRepository, times(1)).insertIfAbsent(any(ParticipationEntity.class));
        verify(drawStatsRepository, times(1)).incrementStats("d-1", true);
    }

    @Test
    void shouldSkipStatsIncrementWhenDuplicateEventArrives() {
        ParticipationEvent duplicateEvent = new ParticipationEvent("p-1", "u-1", "d-1", Instant.now(), true);
        when(participationRepository.insertIfAbsent(any(ParticipationEntity.class))).thenReturn(false);

        consumer.consume(duplicateEvent);

        verify(participationRepository, times(1)).insertIfAbsent(any(ParticipationEntity.class));
        verify(drawStatsRepository, never()).incrementStats(any(), anyBoolean());
    }

    @Test
    void shouldRejectMalformedEventForDeadLetterRouting() {
        ParticipationEvent invalidEvent = new ParticipationEvent("", "u-1", "d-1", Instant.now(), false);

        assertThrows(IllegalArgumentException.class, () -> consumer.consume(invalidEvent));
        verifyNoInteractions(participationRepository, drawStatsRepository);
    }
}
