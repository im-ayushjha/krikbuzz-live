
package com.krikbuzz.common;

import com.krikbuzz.entity.*;
import com.krikbuzz.repository.*;
import com.krikbuzz.service.DemoMatchManagerService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DemoMatchInitializer implements CommandLineRunner {

    private final DemoMatchManagerService demoMatchManagerService;
    private final PlayerRepository playerRepository;
    private final InningsRepository inningsRepository;
    private final InningsBatterRepository inningsBatterRepository;
    private final InningsBowlerRepository inningsBowlerRepository;

    @Override
    @Transactional
    public void run(String... args) {

        // 1. Get existing LIVE match or create a new one
        Match match =
                demoMatchManagerService.getOrCreateActiveDemoMatch();

        // 2. Find the current innings
        Innings innings = inningsRepository
                .findByMatch_IdAndInningsNumber(
                        match.getId(),
                        match.getCurrentInnings()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Current innings not found for match: "
                                + match.getId()
                ));

        // 3. Fetch batting team's players in batting order
        List<Player> batters = playerRepository
                .findByTeam_IdOrderByBattingOrderAsc(
                        innings.getBattingTeam().getId()
                );

        if (batters.size() != 11) {
            throw new IllegalStateException(
                    "Expected 11 batting players, found: "
                            + batters.size()
            );
        }

        // 4. Register all 11 batters if not already registered
        List<InningsBatter> existingBatters =
                inningsBatterRepository
                        .findByInnings_IdOrderByBattingPositionAsc(
                                innings.getId()
                        );

        if (existingBatters.isEmpty()) {

            if (innings.getLegalBalls() > 0
                    || innings.getWickets() > 0) {
                throw new IllegalStateException(
                        "Cannot initialize batting lineup for an "
                                + "innings that has already started."
                );
            }

            for (int i = 0; i < batters.size(); i++) {

                Player player = batters.get(i);

                BatterStatus status = i < 2
                        ? BatterStatus.NOT_OUT
                        : BatterStatus.WAITING;

                InningsBatter inningsBatter =
                        InningsBatter.builder()
                                .innings(innings)
                                .player(player)
                                .battingPosition(player.getBattingOrder())
                                .status(status)
                                .createdAt(LocalDateTime.now())
                                .build();

                inningsBatterRepository.save(inningsBatter);
            }

        } else if (existingBatters.size() != 11) {

            throw new IllegalStateException(
                    "Expected 11 innings batters, found: "
                            + existingBatters.size()
            );
        }

        // 5. Set opening batters if not already selected
        if (innings.getStriker() == null
                || innings.getNonStriker() == null) {

            if (innings.getLegalBalls() > 0
                    || innings.getWickets() > 0) {
                throw new IllegalStateException(
                        "Current batters are missing from an "
                                + "innings that has already started."
                );
            }

            List<InningsBatter> openingBatters =
                    inningsBatterRepository
                            .findByInnings_IdAndStatusOrderByBattingPositionAsc(
                                    innings.getId(),
                                    BatterStatus.NOT_OUT
                            );

            if (openingBatters.size() < 2) {
                throw new IllegalStateException(
                        "Two opening batters are required."
                );
            }

            if (innings.getStriker() == null) {
                innings.setStriker(
                        openingBatters.get(0).getPlayer()
                );
            }

            if (innings.getNonStriker() == null) {
                innings.setNonStriker(
                        openingBatters.get(1).getPlayer()
                );
            }
        }

        // 6. Select the first eligible bowler if not already selected
        if (innings.getCurrentBowler() == null) {

            if (innings.getLegalBalls() > 0) {
                throw new IllegalStateException(
                        "Current bowler is missing from an "
                                + "innings that has already started."
                );
            }

            List<Player> eligibleBowlers = playerRepository
                    .findByTeam_IdAndBowlingPriorityGreaterThanOrderByBowlingPriorityAsc(
                            innings.getBowlingTeam().getId(),
                            0
                    );

            if (eligibleBowlers.isEmpty()) {
                throw new IllegalStateException(
                        "No eligible bowlers found."
                );
            }

            innings.setCurrentBowler(eligibleBowlers.get(0));
        }

        // 7. Create the initial bowling record if missing
        Player currentBowler = innings.getCurrentBowler();

        boolean bowlerRecordExists =
                inningsBowlerRepository
                        .findByInnings_IdAndPlayer_Id(
                                innings.getId(),
                                currentBowler.getId()
                        )
                        .isPresent();

        if (!bowlerRecordExists) {

            InningsBowler inningsBowler =
                    InningsBowler.builder()
                            .innings(innings)
                            .player(currentBowler)
                            .legalBallsBowled(0)
                            .runsConceded(0)
                            .wicketsTaken(0)
                            .createdAt(LocalDateTime.now())
                            .build();

            inningsBowlerRepository.save(inningsBowler);
        }

        // 8. Save current innings state
        inningsRepository.save(innings);

        System.out.println(
                "Demo match initialized successfully: "
                        + match.getId()
        );
    }
}
