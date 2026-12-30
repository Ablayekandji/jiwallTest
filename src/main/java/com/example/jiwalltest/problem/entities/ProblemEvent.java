package com.example.jiwalltest.problem.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "problem_events",
        indexes = @Index(name = "idx_problem_events_problem_id", columnList = "problem_id")
)
@Getter
@Setter
@NoArgsConstructor
public class ProblemEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "problem_id", nullable = false)
    private Long problemId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private ProblemEventType eventType;

    // Null lorsque l'événement est produit par le système.
    @Column(name = "actor_id")
    private Long actorId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "related_observation_id")
    private Long relatedObservationId;

    @Column(name = "related_organization_id")
    private Long relatedOrganizationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status")
    private ProblemStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status")
    private ProblemStatus newStatus;
}
