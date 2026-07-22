package com.example.demo.repository;

import com.example.demo.entity.Claim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClaimRepository extends JpaRepository<Claim, String> {
    List<Claim> findByPolicyholderEmail(String email);
    List<Claim> findAllByOrderByDateSubmittedDesc();
}
