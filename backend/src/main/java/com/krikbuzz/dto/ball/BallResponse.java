
package com.krikbuzz.dto.ball;

import com.krikbuzz.entity.BoundaryType;
import com.krikbuzz.entity.DismissalEnd;
import com.krikbuzz.entity.ExtraType;

import java.time.LocalDateTime;

public record BallResponse(
        Long id,
        String matchId,
        Long seq,
        Integer innings,
        Integer overNumber,
        String batterName,
        String bowlerName,
        Integer batterRuns,
        Integer wideRuns,
        Integer noBallRuns,
        Integer byeRuns,
        Integer legByeRuns,
        Integer penaltyRuns,
        Integer extras,
        ExtraType extraType,
        Integer totalRuns,
        Boolean legalDelivery,
        Integer completedRuns,
        Integer boundaryRuns,
        BoundaryType boundaryType,
        String dismissedBatter,
        DismissalEnd dismissalEnd,
        Boolean wicket,
        String wicketType,
        LocalDateTime createdAt
) {
}
