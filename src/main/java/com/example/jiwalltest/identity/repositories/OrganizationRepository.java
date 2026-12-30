package com.example.jiwalltest.identity.repositories;

import com.example.jiwalltest.identity.entities.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {
}
