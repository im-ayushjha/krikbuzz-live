
package com.krikbuzz.service;

import com.krikbuzz.entity.*;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.TeamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class DemoMatchManagerService {

    private final MatchRepository matchRepository;
    private final TeamRepository teamRepository;
    private final InningsRepository inningsRepository;
    private final DemoMatchSetupService demoMatchSetupService;

    @Transactional
    public Match getOrCreateActiveDemoMatch() {

        // 1. Check whether a live match already exists
        return matchRepository
                .findFirstByMatchStatusOrderByCreatedAtDesc(
                        MatchStatus.LIVE
                )
                .orElseGet(this::createNewDemoMatch);
    }

    private Match createNewDemoMatch() {

        LocalDateTime now = LocalDateTime.now();

        // 2. Fetch teams
        Team india = teamRepository.findByShortName("IND")
                .orElseThrow(() ->
                        new IllegalStateException("India team not found"));

        Team australia = teamRepository.findByShortName("AUS")
                .orElseThrow(() ->
                        new IllegalStateException("Australia team not found"));

        // 3. Generate unique match ID
        List<Match> previousDemoMatches =
                matchRepository.findByIdStartingWith("demo-");

        long nextNumber = previousDemoMatches.stream()
                .map(Match::getId)
                .map(id -> id.substring("demo-".length()))
                .filter(number -> number.matches("\\d+"))
                .mapToLong(Long::parseLong)
                .max()
                .orElse(0L) + 1;

        String matchId = String.format("demo-%03d", nextNumber);

        // 4. Generate toss result
        boolean indiaWinsToss =
                ThreadLocalRandom.current().nextBoolean();

        Team tossWinner = indiaWinsToss ? india : australia;

        TossDecision tossDecision =
                ThreadLocalRandom.current().nextBoolean()
                        ? TossDecision.BAT
                        : TossDecision.BOWL;

        Team battingTeam = tossDecision == TossDecision.BAT
                ? tossWinner
                : (tossWinner.equals(india) ? australia : india);

        Team bowlingTeam = battingTeam.equals(india)
                ? australia
                : india;

        // 5. Create new match
        Match match = Match.builder()
                .id(matchId)
                .team1(india)
                .team2(australia)
                .venue("Demo Cricket Stadium")
                .matchFormat(MatchFormat.T20)
                .matchStatus(MatchStatus.LIVE)
                .totalOvers(20)
                .currentInnings(1)
                .tossWinner(tossWinner)
                .tossDecision(tossDecision)
                .scheduledAt(now)
                .startedAt(now)
                .createdAt(now)
                .build();

        matchRepository.save(match);

        // 6. Create first innings based on toss result
        Innings innings = Innings.builder()
                .match(match)
                .inningsNumber(1)
                .battingTeam(battingTeam)
                .bowlingTeam(bowlingTeam)
                .runs(0)
                .wickets(0)
                .legalBalls(0)
                .completed(false)
                .createdAt(now)
                .build();

        inningsRepository.save(innings);

        // Initialize opening batters and bowler.
        demoMatchSetupService.initializeFirstInnings(match, innings);

        return match;
    }
}
