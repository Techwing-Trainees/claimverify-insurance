package com.example.demo.repository;

import com.example.demo.entity.Adjuster;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AdjusterRepository extends JpaRepository<Adjuster, Long> {
    Optional<Adjuster> findByEmail(String email);
    Optional<Adjuster> findByEmployeeId(String employeeId);
    Optional<Adjuster> findByEmployeeIdIgnoreCase(String employeeId);
}
