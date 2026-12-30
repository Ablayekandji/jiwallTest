package com.example.jiwalltest.problem.entities;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "problems",
        indexes = {
                @Index(name = "idx_problems_project_id", columnList = "project_id"),
                @Index(name = "idx_problems_status", columnList = "status")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Problem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    // Nullable tant que le lot n'est pas connu ou confirmé.
    @Column(name = "lot_id")
    private Long lotId;

    private String room;

    @Enumerated(EnumType.STRING)
    @Column(name = "problem_nature")
    private ProblemNature problemNature;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProblemStatus status;

    // Organisations externes concernées par le problème ; Jiwall n'y figure jamais.
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "problem_concerned_organizations",
            joinColumns = @JoinColumn(name = "problem_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_problem_concerned_organization",
                    columnNames = {"problem_id", "organization_id"}
            )
    )
    @Column(name = "organization_id", nullable = false)
    private Set<Long> concernedOrganizationIds = new HashSet<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by_id")
    private Long resolvedById;
}
