
package com.krikbuzz.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "balls",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_match_seq",
                        columnNames = {"match_id", "seq"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @Column(nullable = false)
    private Long seq;

    @Column(nullable = false)
    private Integer innings;

    @Column(nullable = false)
    private Integer overNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "striker_id", nullable = false)
    private Player striker;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "non_striker_id", nullable = false)
    private Player nonStriker;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bowler_id", nullable = false)
    private Player bowler;

    @Column(nullable = false)
    private Integer batterRuns;

    @Builder.Default
    @Column(nullable = false)
    private Integer wideRuns = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer noBallRuns = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer byeRuns = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer legByeRuns = 0;

    @Builder.Default
    @Column(nullable = false)
    private Integer penaltyRuns = 0;

    @Column(nullable = false)
    private Integer extras;

    @Column(nullable = false)
    @Builder.Default
    private Integer completedRuns = 0;

    @Column(nullable = false)
    @Builder.Default
    private Integer boundaryRuns = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BoundaryType boundaryType = BoundaryType.NONE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "dismissed_batter_id")
    private Player dismissedBatter;

    @Enumerated(EnumType.STRING)
    private DismissalEnd dismissalEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExtraType extraType;

    @Column(nullable = false)
    private Integer totalRuns;

    @Column(nullable = false)
    private Boolean legalDelivery;

    @Column(nullable = false)
    private Boolean wicket;

    private String wicketType;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
