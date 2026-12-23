
package com.krikbuzz.repository;

import com.krikbuzz.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    // Get all players of a team in batting order
    List<Player> findByTeam_IdOrderByBattingOrderAsc(Long teamId);

    // Get all eligible bowlers of a team in bowling priority order
    List<Player> findByTeam_IdAndBowlingPriorityGreaterThanOrderByBowlingPriorityAsc(
            Long teamId,
            Integer bowlingPriority
    );

    // Find a player by name and team
    Optional<Player> findByNameAndTeam_Id(String name, Long teamId);
}
