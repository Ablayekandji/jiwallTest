package com.example.jiwalltest.project.repositories;

import com.example.jiwalltest.project.entities.Lot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LotRepository extends JpaRepository<Lot, Long> {

    List<Lot> findByCode(String code);
}
