
package com.krikbuzz.service;

import com.krikbuzz.dto.ball.BallFeedResponse;
import com.krikbuzz.dto.ball.BallResponse;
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

    // Get all balls of a match after a given sequence
    @Transactional(readOnly = true)
    public BallFeedResponse getBalls(String matchId, Long since) {

        if (!matchRepository.existsById(matchId)) {
            throw new ResourceNotFoundException(
                    "Match not found with id: " + matchId
            );
        }

        List<BallResponse> balls = ballRepository
                .findByMatch_IdAndSeqGreaterThanOrderBySeqAsc(matchId, since)
                .stream()
                .map(ball -> new BallResponse(
                        ball.getId(),
                        ball.getMatch().getId(),
                        ball.getSeq(),
                        ball.getInnings(),
                        ball.getOverNumber(),
                        ball.getBatterName(),
                        ball.getBowlerName(),
                        ball.getBatterRuns(),
                        ball.getExtras(),
                        ball.getTotalRuns(),
                        ball.getLegalDelivery(),
                        ball.getWicket(),
                        ball.getWicketType(),
                        ball.getCreatedAt()
                ))
                .toList();

        return new BallFeedResponse(balls);
    }
}
