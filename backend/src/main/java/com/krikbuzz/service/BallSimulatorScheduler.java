
package com.krikbuzz.service;

import com.krikbuzz.websocket.BallWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class BallSimulatorScheduler {

    private final BallSimulatorService ballSimulatorService;
    private final DemoMatchManagerService demoMatchManagerService;
    private final BallWebSocketHandler ballWebSocketHandler;

    @Scheduled(initialDelay = 10000, fixedDelay = 3000)
    public void simulateBall() {

        try {
            // Get the current active demo match.
            String matchId = demoMatchManagerService
                    .getOrCreateActiveDemoMatch()
                    .getId();

            // Simulate the next delivery.
            var result = ballSimulatorService.simulateNextBall(matchId);

            if (result.isPresent()) {

                var ball = result.get();

                // Broadcast the newly generated ball to connected users.
                ballWebSocketHandler.broadcast(ball);

                log.info("Ball simulated and broadcast successfully for match: {}", matchId);

            } else {
                log.info("No ball generated for match: {}", matchId);
            }

        } catch (Exception exception) {
            log.error(
                    "Error while simulating the next ball",
                    exception
            );
        }
    }
}
