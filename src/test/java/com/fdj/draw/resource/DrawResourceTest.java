package com.fdj.draw.resource;

import com.fdj.draw.dto.DrawStatsResponse;
import com.fdj.draw.dto.PagedResponse;
import com.fdj.draw.model.DrawStatsEntity;
import com.fdj.draw.model.ParticipationEntity;
import com.fdj.draw.repository.DrawStatsRepository;
import com.fdj.draw.repository.ParticipationRepository;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class DrawResourceTest {

    private ParticipationRepository participationRepository;
    private DrawStatsRepository drawStatsRepository;
    private DrawResource resource;

    @BeforeEach
    void setUp() {
        participationRepository = Mockito.mock(ParticipationRepository.class);
        drawStatsRepository = Mockito.mock(DrawStatsRepository.class);
        resource = new DrawResource();
        resource.participationRepository = participationRepository;
        resource.drawStatsRepository = drawStatsRepository;
    }

    @Test
    void shouldReturn404WhenDrawStatsNotFound() {
        when(drawStatsRepository.findById("unknown-draw")).thenReturn(null);

        Response response = resource.getDrawStats("unknown-draw");

        assertEquals(404, response.getStatus());
    }

    @Test
    void shouldCalculateWinRateAccuratelyWithoutDivisionByZero() {
        DrawStatsEntity zeroStats = new DrawStatsEntity();
        zeroStats.drawId = "draw-empty";
        zeroStats.totalParticipations = 0L;
        zeroStats.totalWinners = 0L;
        zeroStats.lastUpdatedAt = Instant.now();
        when(drawStatsRepository.findById("draw-empty")).thenReturn(zeroStats);

        Response response = resource.getDrawStats("draw-empty");
        DrawStatsResponse body = (DrawStatsResponse) response.getEntity();

        assertEquals(200, response.getStatus());
        assertEquals(0.0, body.winRatePercent());
    }

    @Test
    void shouldComputeTotalPagesCorrectlyForPlayerHistory() {
        when(participationRepository.findByPlayerId("player-1", 0, 10)).thenReturn(List.of());
        when(participationRepository.countByPlayerId("player-1")).thenReturn(25L);

        PagedResponse<ParticipationEntity> page = resource.getPlayerParticipations("player-1", 0, 10);

        assertEquals(25L, page.totalItems());
        assertEquals(3, page.totalPages());
    }
}
