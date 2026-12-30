package com.example.jiwalltest.observation.entities;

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
        name = "observations",
        indexes = {
                @Index(name = "idx_observations_author_id", columnList = "author_id"),
                @Index(name = "idx_observations_problem_id", columnList = "problem_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Observation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Texte brut fourni par l'auteur : il n'est jamais modifié.
    @Column(name = "raw_text", nullable = false, columnDefinition = "TEXT")
    private String rawText;

    @Column(name = "author_id", nullable = false)
    private Long authorId;

    @Column(name = "observed_at", nullable = false)
    private Instant observedAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status", nullable = false)
    private ObservationStatus processingStatus = ObservationStatus.RECEIVED;

    // Problème auquel l'observation est rattachée (null si l'analyse IA a échoué).
    @Column(name = "problem_id")
    private Long problemId;

    // Question de clarification générée par la logique déterministe.
    @Column(name = "clarification_question", columnDefinition = "TEXT")
    private String clarificationQuestion;

    // Problème possiblement lié, sans lien confirmé ; exposé seulement si l'utilisateur peut le lire.
    @Column(name = "possibly_related_problem_id")
    private Long possiblyRelatedProblemId;

    // Empreinte permettant d'ignorer une observation envoyée deux fois (bonus).
    @Column(name = "deduplication_key", unique = true)
    private String deduplicationKey;
}
