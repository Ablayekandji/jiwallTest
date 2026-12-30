package com.example.jiwalltest.project.repositories;

import com.example.jiwalltest.project.entities.Project;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {
}
