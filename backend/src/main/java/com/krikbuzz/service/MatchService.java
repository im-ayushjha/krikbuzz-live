
package com.krikbuzz.service;

import com.krikbuzz.dto.MatchResponse;
import com.krikbuzz.entity.Match;
import com.krikbuzz.exception.ResourceNotFoundException;
import com.krikbuzz.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MatchService {

    private final MatchRepository matchRepository;

    // Get all matches
    public List<MatchResponse> getAllMatches() {
        return matchRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get match by ID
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
                match.getTeam1(),
                match.getTeam2(),
                match.getVenue(),
                match.getMatchStatus(),
                match.getTotalOvers(),
                match.getCurrentInnings(),
                match.getTossWinner(),
                match.getTossDecision(),
                match.getScheduledAt(),
                match.getStartedAt(),
                match.getCompletedAt()
        );
    }
}
