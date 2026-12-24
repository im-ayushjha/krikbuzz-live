
package com.krikbuzz.service;

import com.krikbuzz.dto.ball.BallResponse;
import com.krikbuzz.entity.*;
import com.krikbuzz.exception.ResourceNotFoundException;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.InningsBatterRepository;
import com.krikbuzz.repository.InningsBowlerRepository;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.repository.PlayerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class BallSimulatorService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final InningsBatterRepository inningsBatterRepository;
    private final InningsBowlerRepository inningsBowlerRepository;
    private final PlayerRepository playerRepository;
    private final DemoMatchSetupService demoMatchSetupService;

    @Transactional
    public Optional<BallResponse> simulateNextBall(String matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Match not found: " + matchId
                        ));

        if (match.getMatchStatus() == MatchStatus.COMPLETED) {
            return Optional.empty();
        }

        Innings innings = inningsRepository
                .findByMatch_IdAndInningsNumber(
                        matchId,
                        match.getCurrentInnings()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Current innings not found"
                        ));

        int maximumLegalBalls = match.getTotalOvers() * 6;

        int target = 0;

        if (innings.getInningsNumber() == 2) {

            Innings firstInnings = inningsRepository
                    .findByMatch_IdAndInningsNumber(matchId, 1)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "First innings not found"
                            ));

            target = firstInnings.getRuns() + 1;
        }

        // Check whether the current innings has finished.
        if (Boolean.TRUE.equals(innings.getCompleted())
                || innings.getLegalBalls() >= maximumLegalBalls
                || innings.getWickets() >= 10) {

            innings.setCompleted(true);
            inningsRepository.save(innings);

            if (innings.getInningsNumber() == 1) {
                startSecondInnings(match, innings);
            } else {
                completeMatch(match, innings);
            }

            return Optional.empty();
        }

        if (innings.getStriker() == null
                || innings.getNonStriker() == null
                || innings.getCurrentBowler() == null) {

            throw new IllegalStateException(
                    "Striker, non-striker or current bowler is missing."
            );
        }

        long nextSeq = ballRepository
                .findTopByMatch_IdOrderBySeqDesc(matchId)
                .map(ball -> ball.getSeq() + 1)
                .orElse(1L);

        int overNumber = (innings.getLegalBalls() / 6) + 1;

        Player striker = innings.getStriker();
        Player nonStriker = innings.getNonStriker();
        Player bowler = innings.getCurrentBowler();

        DeliveryOutcome outcome = generateDelivery();

        Ball ball = Ball.builder()
                .match(match)
                .seq(nextSeq)
                .innings(innings.getInningsNumber())
                .overNumber(overNumber)
                .striker(striker)
                .nonStriker(nonStriker)
                .bowler(bowler)
                .batterRuns(outcome.batterRuns())
                .wideRuns(outcome.wideRuns())
                .noBallRuns(outcome.noBallRuns())
                .byeRuns(outcome.byeRuns())
                .legByeRuns(outcome.legByeRuns())
                .penaltyRuns(outcome.penaltyRuns())
                .extras(outcome.extras())
                .extraType(outcome.extraType())
                .totalRuns(outcome.totalRuns())
                .legalDelivery(outcome.legalDelivery())
                .completedRuns(outcome.completedRuns())
                .boundaryRuns(outcome.boundaryRuns())
                .boundaryType(outcome.boundaryType())
                .dismissedBatter(
                        outcome.wicket()
                                ? getDismissedPlayer(
                                striker,
                                nonStriker,
                                outcome.dismissalEnd(),
                                outcome.completedRuns()
                        )
                                : null
                )
                .dismissalEnd(outcome.dismissalEnd())
                .wicket(outcome.wicket())
                .wicketType(outcome.wicketType())
                .createdAt(LocalDateTime.now())
                .build();

        // Save the ball before updating statistics.
        Ball savedBall = ballRepository.save(ball);

        // Update innings score.
        innings.setRuns(
                innings.getRuns() + savedBall.getTotalRuns()
        );

        if (Boolean.TRUE.equals(savedBall.getWicket())) {
            innings.setWickets(innings.getWickets() + 1);
        }

        if (Boolean.TRUE.equals(savedBall.getWicket())) {

            Player dismissedPlayer = savedBall.getDismissedBatter();

            if (dismissedPlayer == null) {
                throw new IllegalStateException(
                        "Dismissed batter is missing for wicket."
                );
            }

            InningsBatter dismissedBatter =
                    getInningsBatter(innings, dismissedPlayer);

            dismissedBatter.setStatus(BatterStatus.OUT);
            dismissedBatter.setDismissalType(savedBall.getWicketType());
            dismissedBatter.setDismissedAtBallSeq(savedBall.getSeq());

            inningsBatterRepository.save(dismissedBatter);

            // Completed odd runs mean the batters have changed ends.
            if (savedBall.getCompletedRuns() % 2 != 0) {
                swapStrike(innings);
            }

            if (innings.getWickets() < 10) {

                InningsBatter nextBatter =
                        inningsBatterRepository
                                .findFirstByInnings_IdAndStatusOrderByBattingPositionAsc(
                                        innings.getId(),
                                        BatterStatus.WAITING
                                )
                                .orElseThrow(() ->
                                        new IllegalStateException(
                                                "No waiting batter available."
                                        ));

                nextBatter.setStatus(BatterStatus.NOT_OUT);
                inningsBatterRepository.save(nextBatter);

                if (savedBall.getDismissalEnd()
                        == DismissalEnd.NON_STRIKER_END) {

                    innings.setNonStriker(nextBatter.getPlayer());

                } else {

                    innings.setStriker(nextBatter.getPlayer());
                }
            }

        } else {

            if (savedBall.getCompletedRuns() % 2 != 0) {
                swapStrike(innings);
            }
        }

        if (Boolean.TRUE.equals(savedBall.getLegalDelivery())) {
            innings.setLegalBalls(innings.getLegalBalls() + 1);
        }

        // Update batter statistics.
        updateBatterStatistics(
                innings,
                striker,
                savedBall
        );

        // Update bowler statistics.
        updateBowlerStatistics(
                innings,
                bowler,
                savedBall
        );

        boolean targetReached =
                innings.getInningsNumber() == 2
                        && innings.getRuns() >= target;

        boolean inningsFinished =
                targetReached
                        || innings.getLegalBalls() >= maximumLegalBalls
                        || innings.getWickets() >= 10;

        if (!inningsFinished
                && Boolean.TRUE.equals(savedBall.getLegalDelivery())
                && innings.getLegalBalls() % 6 == 0) {

            // End of over: swap ends and select a new bowler.
            swapStrike(innings);

            Player nextBowler = selectNextBowler(
                    innings,
                    bowler,
                    match.getTotalOvers()
            );

            innings.setCurrentBowler(nextBowler);

            getOrCreateInningsBowler(innings, nextBowler);
        }

        if (inningsFinished) {
            innings.setCompleted(true);
        }

        inningsRepository.save(innings);

        if (inningsFinished && innings.getInningsNumber() == 2) {
            completeMatch(match, innings);
        }

        return Optional.of(toResponse(savedBall));
    }

    private Player getDismissedPlayer(
            Player striker,
            Player nonStriker,
            DismissalEnd dismissalEnd,
            int completedRuns
    ) {

        // Odd completed runs mean the batters have changed ends.
        if (completedRuns % 2 != 0) {

            return dismissalEnd == DismissalEnd.STRIKER_END
                    ? nonStriker
                    : striker;
        }

        return dismissalEnd == DismissalEnd.STRIKER_END
                ? striker
                : nonStriker;
    }

    private void updateBatterStatistics(
            Innings innings,
            Player striker,
            Ball ball
    ) {

        InningsBatter batter = getInningsBatter(innings, striker);

        batter.setRunsScored(
                batter.getRunsScored() + ball.getBatterRuns()
        );

        // A wide is not counted as a ball faced.
        // A no-ball is counted as a ball faced.
        if (!ExtraType.WIDE.equals(ball.getExtraType())) {
            batter.setBallsFaced(batter.getBallsFaced() + 1);
        }

        if (ball.getBatterRuns() == 4) {
            batter.setFours(batter.getFours() + 1);
        }

        if (ball.getBatterRuns() == 6) {
            batter.setSixes(batter.getSixes() + 1);
        }

        if (Boolean.TRUE.equals(ball.getLegalDelivery())
                && ball.getTotalRuns() == 0) {
            batter.setDotBalls(batter.getDotBalls() + 1);
        }

        inningsBatterRepository.save(batter);
    }

    private void updateBowlerStatistics(
            Innings innings,
            Player bowler,
            Ball ball
    ) {

        InningsBowler bowlerStats =
                getOrCreateInningsBowler(innings, bowler);

        if (Boolean.TRUE.equals(ball.getLegalDelivery())) {
            bowlerStats.setLegalBallsBowled(
                    bowlerStats.getLegalBallsBowled() + 1
            );
        }

        // Byes and leg-byes are not charged to the bowler.
        int runsConceded =
                ball.getBatterRuns()
                        + ball.getWideRuns()
                        + ball.getNoBallRuns();

        bowlerStats.setRunsConceded(
                bowlerStats.getRunsConceded() + runsConceded
        );

        // Only bowled wickets are credited to the bowler
        // in our current simulator.
        if (Boolean.TRUE.equals(ball.getWicket())
                && "BOWLED".equals(ball.getWicketType())) {

            bowlerStats.setWicketsTaken(
                    bowlerStats.getWicketsTaken() + 1
            );
        }

        inningsBowlerRepository.save(bowlerStats);
    }

    private InningsBatter getInningsBatter(
            Innings innings,
            Player player
    ) {

        return inningsBatterRepository
                .findByInnings_IdAndPlayer_Id(
                        innings.getId(),
                        player.getId()
                )
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Batter record not found: "
                                        + player.getName()
                        ));
    }

    private InningsBowler getOrCreateInningsBowler(
            Innings innings,
            Player player
    ) {

        return inningsBowlerRepository
                .findByInnings_IdAndPlayer_Id(
                        innings.getId(),
                        player.getId()
                )
                .orElseGet(() ->
                        inningsBowlerRepository.save(
                                InningsBowler.builder()
                                        .innings(innings)
                                        .player(player)
                                        .legalBallsBowled(0)
                                        .runsConceded(0)
                                        .wicketsTaken(0)
                                        .createdAt(LocalDateTime.now())
                                        .build()
                        ));
    }

    private void swapStrike(Innings innings) {

        Player currentStriker = innings.getStriker();

        innings.setStriker(innings.getNonStriker());
        innings.setNonStriker(currentStriker);
    }

    private Player selectNextBowler(
            Innings innings,
            Player previousBowler,
            int totalOvers
    ) {

        List<Player> eligibleBowlers =
                playerRepository
                        .findByTeam_IdAndBowlingPriorityGreaterThanOrderByBowlingPriorityAsc(
                                innings.getBowlingTeam().getId(),
                                0
                        );

        int maximumOversPerBowler = Math.max(1, totalOvers / 5);
        int maximumBallsPerBowler = maximumOversPerBowler * 6;

        return eligibleBowlers.stream()
                .filter(player ->
                        !player.getId().equals(previousBowler.getId())
                )
                .filter(player -> {

                    InningsBowler stats =
                            inningsBowlerRepository
                                    .findByInnings_IdAndPlayer_Id(
                                            innings.getId(),
                                            player.getId()
                                    )
                                    .orElse(null);

                    return stats == null
                            || stats.getLegalBallsBowled()
                            < maximumBallsPerBowler;
                })
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "No eligible bowler available for the next over."
                        ));
    }

    private DeliveryOutcome generateDelivery() {

        int chance = ThreadLocalRandom.current().nextInt(100);

        // Wide: one automatic extra plus possible completed runs.
        if (chance < 5) {

            int completedRuns =
                    ThreadLocalRandom.current().nextInt(0, 4);

            return new DeliveryOutcome(
                    0,
                    1 + completedRuns,
                    0, 0, 0, 0,
                    ExtraType.WIDE,
                    false,
                    false,
                    null,
                    completedRuns
            );
        }

        // No-ball.
        if (chance < 10) {

            int outcome = ThreadLocalRandom.current().nextInt(100);

            if (outcome < 70) {

                int batterRuns = generateBatterRuns();

                return new DeliveryOutcome(
                        batterRuns,
                        0,
                        1,
                        0, 0, 0,
                        ExtraType.NO_BALL,
                        false,
                        false,
                        null,
                        batterRuns
                );
            }

            int legByeRuns =
                    ThreadLocalRandom.current().nextInt(1, 4);

            return new DeliveryOutcome(
                    0, 0, 1, 0, legByeRuns, 0,
                    ExtraType.NO_BALL,
                    false,
                    false,
                    null,
                    legByeRuns
            );
        }

        // Bowled wicket.
        if (chance < 13) {

            return new DeliveryOutcome(
                    0, 0, 0, 0, 0, 0,
                    ExtraType.NONE,
                    true,
                    true,
                    "BOWLED",
                    DismissalEnd.STRIKER_END,
                    0
            );
        }

        // Run-out wicket.
        if (chance < 15) {

            int completedRuns =
                    ThreadLocalRandom.current().nextInt(0, 3);

            DismissalEnd dismissalEnd =
                    ThreadLocalRandom.current().nextBoolean()
                            ? DismissalEnd.STRIKER_END
                            : DismissalEnd.NON_STRIKER_END;

            return new DeliveryOutcome(
                    completedRuns,
                    0, 0, 0, 0, 0,
                    ExtraType.NONE,
                    true,
                    true,
                    "RUN_OUT",
                    dismissalEnd,
                    completedRuns
            );
        }

        // Bye.
        if (chance < 19) {

            int byeRuns =
                    ThreadLocalRandom.current().nextInt(1, 4);

            return new DeliveryOutcome(
                    0, 0, 0, byeRuns, 0, 0,
                    ExtraType.BYE,
                    true,
                    false,
                    null,
                    byeRuns
            );
        }

        // Leg-bye.
        if (chance < 23) {

            int legByeRuns =
                    ThreadLocalRandom.current().nextInt(1, 4);

            return new DeliveryOutcome(
                    0, 0, 0, 0, legByeRuns, 0,
                    ExtraType.LEG_BYE,
                    true,
                    false,
                    null,
                    legByeRuns
            );
        }

        // Normal delivery.
        int batterRuns = generateBatterRuns();

        return new DeliveryOutcome(
                batterRuns,
                0, 0, 0, 0, 0,
                ExtraType.NONE,
                true,
                false,
                null,
                batterRuns
        );
    }

    private int generateBatterRuns() {

        int runChance = ThreadLocalRandom.current().nextInt(100);

        if (runChance < 35) {
            return 0;
        } else if (runChance < 60) {
            return 1;
        } else if (runChance < 70) {
            return 2;
        } else if (runChance < 73) {
            return 3;
        } else if (runChance < 90) {
            return 4;
        } else {
            return 6;
        }
    }

    private BallResponse toResponse(Ball ball) {

        return new BallResponse(
                ball.getId(),
                ball.getMatch().getId(),
                ball.getSeq(),
                ball.getInnings(),
                ball.getOverNumber(),
                ball.getStriker().getName(),
                ball.getBowler().getName(),
                ball.getBatterRuns(),
                ball.getWideRuns(),
                ball.getNoBallRuns(),
                ball.getByeRuns(),
                ball.getLegByeRuns(),
                ball.getPenaltyRuns(),
                ball.getExtras(),
                ball.getExtraType(),
                ball.getTotalRuns(),
                ball.getLegalDelivery(),
                ball.getCompletedRuns(),
                ball.getBoundaryRuns(),
                ball.getBoundaryType(),
                ball.getDismissedBatter() != null
                        ? ball.getDismissedBatter().getName()
                        : null,
                ball.getDismissalEnd(),
                ball.getWicket(),
                ball.getWicketType(),
                ball.getCreatedAt()
        );
    }

    private record DeliveryOutcome(
            int batterRuns,
            int wideRuns,
            int noBallRuns,
            int byeRuns,
            int legByeRuns,
            int penaltyRuns,
            ExtraType extraType,
            boolean legalDelivery,
            boolean wicket,
            String wicketType,
            DismissalEnd dismissalEnd,
            int completedRuns
    ) {

        // Keeps existing delivery constructors compatible.
        public DeliveryOutcome(
                int batterRuns,
                int wideRuns,
                int noBallRuns,
                int byeRuns,
                int legByeRuns,
                int penaltyRuns,
                ExtraType extraType,
                boolean legalDelivery,
                boolean wicket,
                String wicketType,
                int completedRuns
        ) {
            this(
                    batterRuns,
                    wideRuns,
                    noBallRuns,
                    byeRuns,
                    legByeRuns,
                    penaltyRuns,
                    extraType,
                    legalDelivery,
                    wicket,
                    wicketType,
                    wicket ? DismissalEnd.STRIKER_END : null,
                    completedRuns
            );
        }

        public int extras() {
            return wideRuns
                    + noBallRuns
                    + byeRuns
                    + legByeRuns
                    + penaltyRuns;
        }

        public int totalRuns() {
            return batterRuns + extras();
        }

        public int boundaryRuns() {
            return batterRuns == 4 || batterRuns == 6
                    ? batterRuns : 0;
        }

        public BoundaryType boundaryType() {
            if (batterRuns == 4) {
                return BoundaryType.FOUR;
            }

            if (batterRuns == 6) {
                return BoundaryType.SIX;
            }

            return BoundaryType.NONE;
        }
    }


    private void startSecondInnings(Match match, Innings firstInnings) {

        // Prevent creating the second innings more than once.
        Optional<Innings> existingSecondInnings =
                inningsRepository.findByMatch_IdAndInningsNumber(
                        match.getId(),
                        2
                );

        if (existingSecondInnings.isPresent()) {
            match.setCurrentInnings(2);
            matchRepository.save(match);
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // Reverse batting and bowling teams.
        var secondBattingTeam = firstInnings.getBowlingTeam();
        var secondBowlingTeam = firstInnings.getBattingTeam();

        // Create second innings.
        Innings secondInnings = Innings.builder()
                .match(match)
                .inningsNumber(2)
                .battingTeam(secondBattingTeam)
                .bowlingTeam(secondBowlingTeam)
                .runs(0)
                .wickets(0)
                .legalBalls(0)
                .completed(false)
                .createdAt(now)
                .build();

        inningsRepository.save(secondInnings);

        // Initialize players and opening bowler using common setup service.
        demoMatchSetupService.initializeFirstInnings(
                match,
                secondInnings
        );

        // Update match to second innings.
        match.setCurrentInnings(2);
        matchRepository.save(match);
    }

    private void completeMatch(Match match, Innings secondInnings) {

        Innings firstInnings = inningsRepository
                .findByMatch_IdAndInningsNumber(
                        match.getId(),
                        1
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "First innings not found"
                        ));

        int firstScore = firstInnings.getRuns();
        int secondScore = secondInnings.getRuns();

        if (secondScore > firstScore) {

            match.setWinnerTeam(secondInnings.getBattingTeam());

            int wicketsRemaining = 10 - secondInnings.getWickets();

            match.setResultDescription(
                    "won by " + wicketsRemaining + " wickets"
            );

        } else if (firstScore > secondScore) {

            match.setWinnerTeam(firstInnings.getBattingTeam());

            int runDifference = firstScore - secondScore;

            match.setResultDescription(
                    "won by " + runDifference + " runs"
            );

        } else {

            match.setWinnerTeam(null);
            match.setResultDescription("Match tied");
        }

        match.setMatchStatus(MatchStatus.COMPLETED);
        match.setCompletedAt(LocalDateTime.now());

        matchRepository.save(match);
    }
}
