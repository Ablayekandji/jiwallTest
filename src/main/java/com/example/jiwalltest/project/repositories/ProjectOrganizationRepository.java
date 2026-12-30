package com.example.jiwalltest.project.repositories;

import com.example.jiwalltest.project.entities.ProjectOrganization;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectOrganizationRepository extends JpaRepository<ProjectOrganization, Long> {

    List<ProjectOrganization> findByProjectId(Long projectId);

    boolean existsByProjectIdAndOrganizationId(Long projectId, Long organizationId);
}
