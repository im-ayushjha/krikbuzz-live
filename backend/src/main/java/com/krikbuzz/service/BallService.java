
package com.krikbuzz.service;

import com.krikbuzz.dto.ball.BallFeedResponse;
import com.krikbuzz.dto.ball.BallResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.exception.ResourceNotFoundException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BallService {

    private final BallRepository ballRepository;
    private final MatchRepository matchRepository;

    @Transactional(readOnly = true)
    public BallFeedResponse getBalls(String matchId, Long since) {

        // Check whether the match exists.
        if (!matchRepository.existsById(matchId)) {
            throw new ResourceNotFoundException(
                    "Match not found with id: " + matchId
            );
        }

        // Fetch all deliveries after the requested sequence.
        List<BallResponse> balls = ballRepository
                .findByMatch_IdAndSeqGreaterThanOrderBySeqAsc(
                        matchId,
                        since
                )
                .stream()
                .map(this::toResponse)
                .toList();

        return new BallFeedResponse(balls);
    }

    // Convert Ball entity into BallResponse DTO.
    private BallResponse toResponse(Ball ball) {

        return new BallResponse(
                ball.getId(),
                ball.getMatch().getId(),
                ball.getSeq(),
                ball.getInnings(),
                ball.getOverNumber(),

                ball.getStriker().getName(),
                ball.getBowler().getName(),

                ball.getBatterRuns(),
                ball.getWideRuns(),
                ball.getNoBallRuns(),
                ball.getByeRuns(),
                ball.getLegByeRuns(),
                ball.getPenaltyRuns(),

                ball.getExtras(),
                ball.getExtraType(),
                ball.getTotalRuns(),
                ball.getLegalDelivery(),

                ball.getCompletedRuns(),
                ball.getBoundaryRuns(),
                ball.getBoundaryType(),

                ball.getDismissedBatter() != null
                        ? ball.getDismissedBatter().getName()
                        : null,

                ball.getDismissalEnd(),
                ball.getWicket(),
                ball.getWicketType(),
                ball.getCreatedAt()
        );
    }
}
