package com.example.jiwalltest.problem.repositories;

import com.example.jiwalltest.problem.entities.ProblemEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProblemEventRepository extends JpaRepository<ProblemEvent, Long> {

    List<ProblemEvent> findByProblemIdOrderByIdAsc(Long problemId);
}
