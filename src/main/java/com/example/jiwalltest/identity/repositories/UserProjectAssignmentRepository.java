package com.example.jiwalltest.identity.repositories;

import com.example.jiwalltest.identity.entities.UserProjectAssignment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProjectAssignmentRepository extends JpaRepository<UserProjectAssignment, Long> {

    List<UserProjectAssignment> findByUserId(Long userId);
}
