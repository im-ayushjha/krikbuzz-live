
package com.krikbuzz.controller;

import com.krikbuzz.dto.ball.BallFeedResponse;
import com.krikbuzz.service.BallService;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/api/matches/{matchId}/balls")
@RequiredArgsConstructor
public class BallController {

    private final BallService ballService;

    @GetMapping
    public ResponseEntity<BallFeedResponse> getBalls(
            @PathVariable String matchId,
            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "Sequence number cannot be negative") Long since) {

        return ResponseEntity.ok(
                ballService.getBalls(matchId, since)
        );
    }
}
