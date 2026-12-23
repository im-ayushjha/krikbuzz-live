
package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "innings_batters",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_innings_player",
                        columnNames = {"innings_id", "player_id"}
                ),
                @UniqueConstraint(
                        name = "uk_innings_batting_position",
                        columnNames = {"innings_id", "batting_position"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InningsBatter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(name = "batting_position", nullable = false)
    private Integer battingPosition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private BatterStatus status = BatterStatus.WAITING;

    @Column(name = "dismissal_type", length = 30)
    private String dismissalType;

    @Column(name = "dismissed_at_ball_seq")
    private Long dismissedAtBallSeq;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
