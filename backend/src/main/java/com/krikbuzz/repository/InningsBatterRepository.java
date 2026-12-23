
package com.krikbuzz.repository;

import com.krikbuzz.entity.BatterStatus;
import com.krikbuzz.entity.InningsBatter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InningsBatterRepository
        extends JpaRepository<InningsBatter, Long> {

    List<InningsBatter> findByInnings_IdOrderByBattingPositionAsc(
            Long inningsId
    );

    List<InningsBatter> findByInnings_IdAndStatusOrderByBattingPositionAsc(
            Long inningsId,
            BatterStatus status
    );

    Optional<InningsBatter> findByInnings_IdAndPlayer_Id(
            Long inningsId,
            Long playerId
    );

    Optional<InningsBatter> findFirstByInnings_IdAndStatusOrderByBattingPositionAsc(
            Long inningsId,
            BatterStatus status
    );
}
