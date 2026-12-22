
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

    private String batterName;

    private String bowlerName;

    @Column(nullable = false)
    private Integer batterRuns;

    @Column(nullable = false)
    private Integer extras;

    @Column(nullable = false)
    private Integer totalRuns;

    @Column(nullable = false)
    private Boolean legalDelivery;

    @Column(nullable = false)
    private Boolean wicket;

    private String wicketType;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
