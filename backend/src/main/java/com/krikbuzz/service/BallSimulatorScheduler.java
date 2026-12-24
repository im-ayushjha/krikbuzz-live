
package com.krikbuzz.service;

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
                log.info(
                        "Ball simulated successfully for match: {}",
                        matchId
                );
            } else {
                log.info(
                        "No ball generated for match: {}",
                        matchId
                );
            }

        } catch (Exception exception) {
            log.error(
                    "Error while simulating the next ball",
                    exception
            );
        }
    }
}
