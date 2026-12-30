package com.example.jiwalltest.identity.repositories;

import com.example.jiwalltest.identity.entities.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByPhone(String phone);
}
