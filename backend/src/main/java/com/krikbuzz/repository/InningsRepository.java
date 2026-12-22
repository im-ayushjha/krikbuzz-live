
package com.krikbuzz.repository;

import com.krikbuzz.entity.Innings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InningsRepository extends JpaRepository<Innings, Long> {

    Optional<Innings> findByMatch_IdAndInningsNumber(
            String matchId,
            Integer inningsNumber
    );
}
