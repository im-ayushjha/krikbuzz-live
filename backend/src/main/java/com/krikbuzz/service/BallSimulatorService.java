
package com.krikbuzz.service;

import com.krikbuzz.dto.ball.BallResponse;
import com.krikbuzz.entity.Ball;
import com.krikbuzz.entity.ExtraType;
import com.krikbuzz.entity.Innings;
import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.BallRepository;
import com.krikbuzz.repository.InningsRepository;
import com.krikbuzz.repository.MatchRepository;
import com.krikbuzz.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class BallSimulatorService {

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;

    @Transactional
    public Optional<BallResponse> simulateNextBall(String matchId) {

        Match match = matchRepository.findById(matchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Match not found: " + matchId));

        Innings innings = inningsRepository
                .findByMatch_IdAndInningsNumber(
                        matchId,
                        match.getCurrentInnings()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException("Current innings not found"));

        int maximumLegalBalls = match.getTotalOvers() * 6;

        // Stop if the innings has already finished.
        if (Boolean.TRUE.equals(innings.getCompleted())) {
            return Optional.empty();
        }

        // Check whether the innings has reached its limit.
        if (innings.getLegalBalls() >= maximumLegalBalls
                || innings.getWickets() >= 10) {

            innings.setCompleted(true);
            inningsRepository.save(innings);

            return Optional.empty();
        }

        // Generate the next sequence number for this match.
        long nextSeq = ballRepository
                .findTopByMatch_IdOrderBySeqDesc(matchId)
                .map(ball -> ball.getSeq() + 1)
                .orElse(1L);

        // Determine the over before this delivery.
        int overNumber = (innings.getLegalBalls() / 6) + 1;

        // Generate a simulated delivery.
        DeliveryOutcome outcome = generateDelivery();

        if (innings.getStriker() == null
                || innings.getNonStriker() == null
                || innings.getCurrentBowler() == null) {

            throw new IllegalStateException(
                    "Striker, non-striker or current bowler is missing."
            );
        }

        Ball ball = Ball.builder()
                .match(match)
                .seq(nextSeq)
                .innings(innings.getInningsNumber())
                .overNumber(overNumber)
                .striker(innings.getStriker())
                .nonStriker(innings.getNonStriker())
                .bowler(innings.getCurrentBowler())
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
                .wicket(outcome.wicket())
                .wicketType(outcome.wicketType())
                .createdAt(LocalDateTime.now())
                .build();

        // Save the delivery.
        Ball savedBall = ballRepository.save(ball);

        // Update the innings score.
        innings.setRuns(
                innings.getRuns() + savedBall.getTotalRuns()
        );

        if (Boolean.TRUE.equals(savedBall.getWicket())) {
            innings.setWickets(innings.getWickets() + 1);
        }

        if (Boolean.TRUE.equals(savedBall.getLegalDelivery())) {
            innings.setLegalBalls(innings.getLegalBalls() + 1);
        }

        // Check whether this delivery completed the innings.
        if (innings.getLegalBalls() >= maximumLegalBalls
                || innings.getWickets() >= 10) {
            innings.setCompleted(true);
        }

        inningsRepository.save(innings);

        return Optional.of(toResponse(savedBall));
    }



    private DeliveryOutcome generateDelivery() {

        int chance = ThreadLocalRandom.current().nextInt(100);

        // 1. Wide delivery
        if (chance < 5) {

            int additionalRuns =
                    ThreadLocalRandom.current().nextInt(0, 4);

            int totalWideRuns = 1 + additionalRuns;

            return new DeliveryOutcome(
                    0,
                    totalWideRuns,
                    0,
                    0,
                    0,
                    0,
                    ExtraType.WIDE,
                    false,
                    false,
                    null
            );
        }

        // 2. No-ball delivery
        if (chance < 10) {

            int outcome = ThreadLocalRandom.current().nextInt(100);

            // Batter scores runs off the bat.
            if (outcome < 70) {

                int batterRuns = generateBatterRuns();

                return new DeliveryOutcome(
                        batterRuns,
                        0,
                        1,
                        0,
                        0,
                        0,
                        ExtraType.NO_BALL,
                        false,
                        false,
                        null
                );
            }

            // Ball misses the bat and hits the body.
            int legByeRuns =
                    ThreadLocalRandom.current().nextInt(1, 4);

            return new DeliveryOutcome(
                    0,
                    0,
                    1,
                    0,
                    legByeRuns,
                    0,
                    ExtraType.NO_BALL,
                    false,
                    false,
                    null
            );
        }

        // 3. Wicket on a normal legal delivery.
        if (chance < 15) {

            return new DeliveryOutcome(
                    0, 0, 0, 0, 0, 0,
                    ExtraType.NONE,
                    true,
                    true,
                    "BOWLED"
            );
        }

        // 4. Bye
        if (chance < 19) {

            int byeRuns =
                    ThreadLocalRandom.current().nextInt(1, 4);

            return new DeliveryOutcome(
                    0, 0, 0, byeRuns, 0, 0,
                    ExtraType.BYE,
                    true,
                    false,
                    null
            );
        }

        // 5. Leg bye
        if (chance < 23) {

            int legByeRuns =
                    ThreadLocalRandom.current().nextInt(1, 4);

            return new DeliveryOutcome(
                    0, 0, 0, 0, legByeRuns, 0,
                    ExtraType.LEG_BYE,
                    true,
                    false,
                    null
            );
        }

        // 6. Normal delivery
        int batterRuns = generateBatterRuns();

        return new DeliveryOutcome(
                batterRuns,
                0, 0, 0, 0, 0,
                ExtraType.NONE,
                true,
                false,
                null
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
            String wicketType
    ) {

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
    }

}
