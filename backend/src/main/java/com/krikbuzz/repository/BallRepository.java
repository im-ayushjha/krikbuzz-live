
package com.krikbuzz.repository;

import com.krikbuzz.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BallRepository extends JpaRepository<Ball, Long> {

    // Fetch all deliveries of a match in sequence order
    List<Ball> findByMatch_IdOrderBySeqAsc(String matchId);

    // Fetch missed deliveries after the last received sequence
    List<Ball> findByMatch_IdAndSeqGreaterThanOrderBySeqAsc(
            String matchId,
            Long since
    );

    // Find the latest delivery of a match
    Optional<Ball> findTopByMatch_IdOrderBySeqDesc(String matchId);

    long countByMatch_IdAndInningsAndLegalDeliveryTrue(
            String matchId,
            Integer innings
    );

}
