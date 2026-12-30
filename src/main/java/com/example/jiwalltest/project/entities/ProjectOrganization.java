package com.example.jiwalltest.project.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "project_organizations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_project_organization",
                columnNames = {"project_id", "organization_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class ProjectOrganization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "project_id", nullable = false)
    private Long projectId;

    // Organisation externe autorisée à intervenir sur le projet.
    @Column(name = "organization_id", nullable = false)
    private Long organizationId;
}
