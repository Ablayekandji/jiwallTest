package com.example.jiwalltest.observation.repositories;

import com.example.jiwalltest.observation.entities.Observation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservationRepository extends JpaRepository<Observation, Long> {
}
