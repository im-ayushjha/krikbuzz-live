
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

    @Scheduled(fixedDelay = 3000)
    public void simulateBall() {

        ballSimulatorService.simulateNextBall("demo");

        log.info("Automatic ball simulation executed for match: demo");
    }
}
