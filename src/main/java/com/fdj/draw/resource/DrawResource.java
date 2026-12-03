package com.fdj.draw.resource;

import com.fdj.draw.dto.DrawStatsResponse;
import com.fdj.draw.dto.PagedResponse;
import com.fdj.draw.model.DrawStatsEntity;
import com.fdj.draw.model.ParticipationEntity;
import com.fdj.draw.repository.DrawStatsRepository;
import com.fdj.draw.repository.ParticipationRepository;
import jakarta.inject.Inject;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;

@Path("/api/v1")
@Produces(MediaType.APPLICATION_JSON)
public class DrawResource {

    @Inject
    ParticipationRepository participationRepository;

    @Inject
    DrawStatsRepository drawStatsRepository;

    @GET
    @Path("/players/{playerId}/participations")
    public PagedResponse<ParticipationEntity> getPlayerParticipations(
            @PathParam("playerId") String playerId,
            @QueryParam("page") @DefaultValue("0") @Min(0) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {

        List<ParticipationEntity> items = participationRepository.findByPlayerId(playerId, page, size);
        long total = participationRepository.countByPlayerId(playerId);
        int totalPages = (int) Math.ceil((double) total / size);
        return new PagedResponse<>(items, page, size, total, totalPages);
    }

    @GET
    @Path("/draws/{drawId}/winners")
    public PagedResponse<ParticipationEntity> getDrawWinners(
            @PathParam("drawId") String drawId,
            @QueryParam("page") @DefaultValue("0") @Min(0) int page,
            @QueryParam("size") @DefaultValue("20") @Min(1) @Max(100) int size) {

        List<ParticipationEntity> items = participationRepository.findWinnersByDrawId(drawId, page, size);
        long total = participationRepository.countWinnersByDrawId(drawId);
        int totalPages = (int) Math.ceil((double) total / size);
        return new PagedResponse<>(items, page, size, total, totalPages);
    }

    @GET
    @Path("/draws/{drawId}/stats")
    public Response getDrawStats(@PathParam("drawId") String drawId) {
        DrawStatsEntity stats = drawStatsRepository.findById(drawId);
        if (stats == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity("{\"error\":\"Draw statistics not found for drawId: " + drawId + "\"}")
                    .build();
        }
        double winRate = stats.totalParticipations == 0
                ? 0.0
                : Math.round((stats.totalWinners * 10000.0) / stats.totalParticipations) / 100.0;

        return Response.ok(new DrawStatsResponse(
                stats.drawId,
                stats.totalParticipations,
                stats.totalWinners,
                winRate,
                stats.lastUpdatedAt
        )).build();
    }
}
