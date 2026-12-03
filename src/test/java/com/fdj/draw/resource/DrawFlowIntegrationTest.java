package com.fdj.draw.resource;

import com.fdj.draw.model.DrawStatsEntity;
import com.fdj.draw.model.ParticipationEntity;
import com.fdj.draw.model.ParticipationEvent;
import com.fdj.draw.repository.DrawStatsRepository;
import com.fdj.draw.repository.ParticipationRepository;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.smallrye.reactive.messaging.memory.InMemoryConnector;
import io.smallrye.reactive.messaging.memory.InMemorySource;
import jakarta.enterprise.inject.Any;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@QuarkusTest
class DrawFlowIntegrationTest {

    @Inject
    @Any
    InMemoryConnector connector;

    @InjectMock
    ParticipationRepository participationRepository;

    @InjectMock
    DrawStatsRepository drawStatsRepository;

    @Test
    void shouldRouteInMemoryStreamToRepositoryAndExposeStatsEndpoint() {
        InMemorySource<ParticipationEvent> source = connector.source("participations-in");
        Instant now = Instant.parse("2026-12-01T14:00:00Z");

        when(participationRepository.insertIfAbsent(any(ParticipationEntity.class)))
                .thenReturn(true)
                .thenReturn(false);

        ParticipationEvent event = new ParticipationEvent("part-100", "player-7", "draw-2026", now, true);
        source.send(event);
        source.send(event);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                verify(drawStatsRepository, times(1)).incrementStats("draw-2026", true)
        );

        DrawStatsEntity mockStats = new DrawStatsEntity();
        mockStats.drawId = "draw-2026";
        mockStats.totalParticipations = 100L;
        mockStats.totalWinners = 5L;
        mockStats.lastUpdatedAt = now;
        when(drawStatsRepository.findById("draw-2026")).thenReturn(mockStats);

        RestAssured.given()
                .when().get("/api/v1/draws/draw-2026/stats")
                .then()
                .statusCode(200)
                .body("drawId", equalTo("draw-2026"))
                .body("totalParticipations", equalTo(100))
                .body("winRatePercent", equalTo(5.0f));

        when(participationRepository.findWinnersByDrawId("draw-2026", 0, 20))
                .thenReturn(List.of(ParticipationEntity.fromEvent(event)));
        when(participationRepository.countWinnersByDrawId("draw-2026")).thenReturn(1L);

        RestAssured.given()
                .when().get("/api/v1/draws/draw-2026/winners")
                .then()
                .statusCode(200)
                .body("totalItems", equalTo(1));
    }
}
