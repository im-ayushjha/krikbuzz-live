
package com.krikbuzz.dto.ball;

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
        Integer extras,
        Integer totalRuns,
        Boolean legalDelivery,
        Boolean wicket,
        String wicketType,
        LocalDateTime createdAt
) {
}
