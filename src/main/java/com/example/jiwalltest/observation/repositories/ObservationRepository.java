package com.example.jiwalltest.observation.repositories;

import com.example.jiwalltest.observation.entities.Observation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservationRepository extends JpaRepository<Observation, Long> {

    Optional<Observation> findByDeduplicationKey(String deduplicationKey);
}
