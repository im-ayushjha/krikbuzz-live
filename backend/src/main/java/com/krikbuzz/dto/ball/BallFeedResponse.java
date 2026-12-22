
package com.krikbuzz.dto.ball;

import java.util.List;

public record BallFeedResponse(
        List<BallResponse> balls
) {
}
