package com.example.jiwalltest.observation.entities;

import com.example.jiwalltest.problem.entities.ProblemNature;
import com.example.jiwalltest.problem.entities.ProposedActionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "proposals")
@Getter
@Setter
@NoArgsConstructor
public class Proposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "observation_id", nullable = false, unique = true)
    private Long observationId;

    @Column(nullable = false)
    private String provider;

    private String model;

    @Column(name = "project_code")
    private String projectCode;

    @Column(name = "lot_code")
    private String lotCode;

    private String room;

    @Enumerated(EnumType.STRING)
    @Column(name = "problem_nature")
    private ProblemNature problemNature;

    @Column(name = "described_action", columnDefinition = "TEXT")
    private String describedAction;

    @Enumerated(EnumType.STRING)
    @Column(name = "proposed_action_type")
    private ProposedActionType proposedActionType;

    // Réponse brute du fournisseur d'IA, conservée pour l'audit.
    @Column(name = "raw_response", nullable = false, columnDefinition = "TEXT")
    private String rawResponse;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
}
