
package com.krikbuzz.common;

import com.krikbuzz.entity.Match;
import com.krikbuzz.service.DemoMatchManagerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DemoMatchInitializer implements CommandLineRunner {

    private final DemoMatchManagerService demoMatchManagerService;

    @Override
    public void run(String... args) {

        Match match =
                demoMatchManagerService.getOrCreateActiveDemoMatch();

        log.info("Demo match initialized successfully: {}", match.getId());
    }
}
