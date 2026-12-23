
package com.krikbuzz.dto;

import com.krikbuzz.entity.MatchFormat;
import com.krikbuzz.entity.MatchStatus;
import com.krikbuzz.entity.TossDecision;

import java.time.LocalDateTime;

public record MatchResponse(
        String id,
        String team1,
        String team2,
        String venue,
        MatchFormat matchFormat,
        MatchStatus matchStatus,
        Integer totalOvers,
        Integer currentInnings,
        String tossWinner,
        TossDecision tossDecision,
        LocalDateTime scheduledAt,
        LocalDateTime startedAt,
        LocalDateTime completedAt
) {
}
