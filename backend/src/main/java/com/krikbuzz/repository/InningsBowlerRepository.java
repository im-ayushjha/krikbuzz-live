
package com.krikbuzz.repository;

import com.krikbuzz.entity.InningsBowler;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InningsBowlerRepository
        extends JpaRepository<InningsBowler, Long> {

    List<InningsBowler> findByInnings_Id(Long inningsId);

    Optional<InningsBowler> findByInnings_IdAndPlayer_Id(
            Long inningsId,
            Long playerId
    );

    List<InningsBowler> findByInnings_IdOrderByLegalBallsBowledDesc(
            Long inningsId
    );
}
