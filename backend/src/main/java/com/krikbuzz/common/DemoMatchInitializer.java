
package com.krikbuzz.common;

import com.krikbuzz.entity.Innings;
import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.MatchStatus;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.MatchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class DemoMatchInitializer implements CommandLineRunner {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;

    @Override
    @Transactional
    public void run(String... args) {

        Match match = matchRepository.findById("demo")
                .orElseGet(() -> matchRepository.save(
                        Match.builder()
                                .id("demo")
                                .team1("India")
                                .team2("Australia")
                                .venue("Demo Cricket Stadium")
                                .matchStatus(MatchStatus.LIVE)
                                .totalOvers(20)
                                .currentInnings(1)
                                .scheduledAt(LocalDateTime.now())
                                .startedAt(LocalDateTime.now())
                                .createdAt(LocalDateTime.now())
                                .build()
                ));

        if (inningsRepository
                .findByMatch_IdAndInningsNumber("demo", 1)
                .isEmpty()) {

            Innings innings = Innings.builder()
                    .match(match)
                    .inningsNumber(1)
                    .battingTeam(match.getTeam1())
                    .bowlingTeam(match.getTeam2())
                    .runs(0)
                    .wickets(0)
                    .legalBalls(0)
                    .completed(false)
                    .createdAt(LocalDateTime.now())
                    .build();

            inningsRepository.save(innings);
        }
    }
}
