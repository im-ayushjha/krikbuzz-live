
package com.krikbuzz.repository;

import com.krikbuzz.entity.Match;
import com.krikbuzz.entity.MatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

public interface MatchRepository extends JpaRepository<Match, String> {
    Optional<Match> findFirstByMatchStatusOrderByCreatedAtDesc(
            MatchStatus matchStatus
    );

    List<Match> findByIdStartingWith(String prefix);
}
