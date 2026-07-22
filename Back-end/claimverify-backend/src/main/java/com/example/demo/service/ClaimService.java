package com.example.demo.service;

import com.example.demo.dto.SubmitClaimRequest;
import com.example.demo.dto.UpdateStatusRequest;
import com.example.demo.entity.Claim;

import java.util.List;
import java.util.Optional;

public interface ClaimService {
    List<Claim> getAllClaims();
    List<Claim> getClaimsByCustomerEmail(String email);
    Optional<Claim> getClaimById(String id);
    Claim submitClaim(SubmitClaimRequest request, String customerEmail, String customerName);
    Claim updateClaimStatus(String claimId, UpdateStatusRequest request);
    Claim addChatMessage(String claimId, com.example.demo.entity.ChatMessage message);
    void seedClaims();
}
