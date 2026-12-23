
package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "innings_bowlers",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_innings_bowler",
                        columnNames = {"innings_id", "player_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InningsBowler {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Builder.Default
    @Column(nullable = false)
    private Integer legalBallsBowled = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer runsConceded = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer wicketsTaken = 0;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
