
package com.krikbuzz.service;

import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.entity.Match;
import com.krikbuzz.exception.ResourceNotFoundException;
import com.krikbuzz.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;

    @Transactional(readOnly = true)
    public List<MatchResponse> getAllMatches() {
        return matchRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public MatchResponse getMatchById(String id) {
        Match match = matchRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Match not found with id: " + id));

        return mapToResponse(match);
    }

    private MatchResponse mapToResponse(Match match) {
        return new MatchResponse(
                match.getId(),
                match.getTeam1().getName(),
                match.getTeam2().getName(),
                match.getVenue(),
                match.getMatchFormat(),
                match.getMatchStatus(),
                match.getTotalOvers(),
                match.getCurrentInnings(),
                match.getTossWinner() != null
                        ? match.getTossWinner().getName()
                        : null,
                match.getTossDecision(),
                match.getScheduledAt(),
                match.getStartedAt(),
                match.getCompletedAt()
        );
    }
}
