
package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;


@Entity
@Table(name = "innings_batters", uniqueConstraints = {
        @UniqueConstraint(
                name = "uk_innings_player",
                columnNames = {"innings_id", "player_id"}
        ),
        @UniqueConstraint(
                name = "uk_innings_batting_position",
                columnNames = {"innings_id", "batting_position"}
        )
})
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

    // Batting statistics
    @Builder.Default
    @Column(name = "runs_scored", nullable = false)
    private Integer runsScored = 0;

    @Builder.Default
    @Column(name = "balls_faced", nullable = false)
    private Integer ballsFaced = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer fours = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer sixes = 0;

    @Builder.Default
    @Column(name = "dot_balls", nullable = false)
    private Integer dotBalls = 0;

    // Batter status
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
