package com.example.jiwalltest.observation.repositories;

import com.example.jiwalltest.observation.entities.Proposal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProposalRepository extends JpaRepository<Proposal, Long> {

    Optional<Proposal> findByObservationId(Long observationId);
}
