
package com.krikbuzz.service;

import com.krikbuzz.entity.*;
import com.krikbuzz.repository.InningsBatterRepository;
import com.krikbuzz.repository.InningsBowlerRepository;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DemoMatchSetupService {

    private final PlayerRepository playerRepository;
    private final InningsRepository inningsRepository;
    private final InningsBatterRepository inningsBatterRepository;
    private final InningsBowlerRepository inningsBowlerRepository;

    @Transactional
    public void initializeFirstInnings(Match match, Innings innings) {

        LocalDateTime now = LocalDateTime.now();

        // Load the batting team's players in batting order.
        List<Player> batters =
                playerRepository.findByTeam_IdOrderByBattingOrderAsc(
                        innings.getBattingTeam().getId()
                );

        if (batters.size() != 11) {
            throw new IllegalStateException(
                    "Expected 11 players, found: " + batters.size()
            );
        }

        // Create batting records for all 11 players.
        for (int i = 0; i < batters.size(); i++) {

            Player player = batters.get(i);

            InningsBatter batter = InningsBatter.builder()
                    .innings(innings)
                    .player(player)
                    .battingPosition(player.getBattingOrder())
                    .status(i < 2
                            ? BatterStatus.NOT_OUT
                            : BatterStatus.WAITING)
                    .createdAt(now)
                    .build();

            inningsBatterRepository.save(batter);
        }

        // Set opening batters.
        innings.setStriker(batters.get(0));
        innings.setNonStriker(batters.get(1));

        // Find the opening bowler.
        List<Player> eligibleBowlers =
                playerRepository
                        .findByTeam_IdAndBowlingPriorityGreaterThanOrderByBowlingPriorityAsc(
                                innings.getBowlingTeam().getId(),
                                0
                        );

        if (eligibleBowlers.isEmpty()) {
            throw new IllegalStateException(
                    "No eligible opening bowler found."
            );
        }

        Player openingBowler = eligibleBowlers.get(0);

        innings.setCurrentBowler(openingBowler);

        // Create opening bowler statistics.
        InningsBowler bowlerStats = InningsBowler.builder()
                .innings(innings)
                .player(openingBowler)
                .legalBallsBowled(0)
                .runsConceded(0)
                .wicketsTaken(0)
                .createdAt(now)
                .build();

        inningsBowlerRepository.save(bowlerStats);

        inningsRepository.save(innings);
    }
}
