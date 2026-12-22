
package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Match {

    @Id
    private String id;

    @Column(nullable = false)
    private String team1;

    @Column(nullable = false)
    private String team2;

    private String venue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MatchStatus matchStatus;

    @Column(nullable = false)
    private Integer totalOvers;

    private Integer currentInnings;

    private String tossWinner;

    @Enumerated(EnumType.STRING)
    private TossDecision tossDecision;

    private LocalDateTime scheduledAt;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    private LocalDateTime createdAt;
}
