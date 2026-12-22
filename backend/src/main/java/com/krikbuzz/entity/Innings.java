
package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "innings",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_match_innings",
                        columnNames = {"match_id", "innings_number"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Innings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(name = "innings_number", nullable = false)
    private Integer inningsNumber;

    @Column(nullable = false)
    private String battingTeam;

    @Column(nullable = false)
    private String bowlingTeam;

    @Builder.Default
    @Column(nullable = false)
    private Integer runs = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer wickets = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer legalBalls = 0;

    @Builder.Default
    @Column(nullable = false)
    private Boolean completed = false;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
