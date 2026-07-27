package com.example.demo.controller;

import com.example.demo.entity.Claim;
import com.example.demo.repository.ClaimRepository;
import com.example.demo.service.ClaimService;
import com.example.demo.service.OpenClawService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/openclaw")
@RequiredArgsConstructor
public class OpenClawController {

    private final OpenClawService openClawService;

    private final ClaimService claimService;

    private final ClaimRepository claimRepository;

    /**
     * Standalone OpenClaw workflow evaluation endpoint.
     */
    @PostMapping("/workflow")
    public ResponseEntity<?> evaluateWorkflow(@RequestBody Map<String, Object> request) {
        String claimId = (String) request.getOrDefault("claimId", "CV-TEST");
        int riskScore = request.containsKey("riskScore") ? ((Number) request.get("riskScore")).intValue() : 20;
        String riskLevel = (String) request.getOrDefault("riskLevel", "Low");
        String aiAnalysis = (String) request.getOrDefault("aiAnalysis", "No analysis provided.");
        
        @SuppressWarnings("unchecked")
        List<String> discrepancies = (List<String>) request.get("discrepancies");

        Map<String, Object> decision = openClawService.evaluateWorkflow(
                claimId, riskScore, riskLevel, aiAnalysis, discrepancies
        );

        return ResponseEntity.ok(decision);
    }

    /**
     * Endpoint to advance simulated payout state for a claim and persist to database.
     */
    @PostMapping("/simulate-payout/{claimId}")
    public ResponseEntity<?> simulatePayout(@PathVariable String claimId) {
        Optional<Claim> claimOpt = claimService.getClaimById(claimId);
        if (claimOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Claim claim = claimOpt.get();
        String currentStatus = claim.getPayoutStatus();
        String nextStatus = openClawService.advanceSimulatedPayout(currentStatus);
        claim.setPayoutStatus(nextStatus);

        if ("AI_APPROVED".equalsIgnoreCase(nextStatus)) {
            claim.setStatus("Approved");
        } else if ("PAID (simulated)".equalsIgnoreCase(nextStatus)) {
            claim.setStatus("Payout Scheduled");
        }

        claimRepository.save(claim);

        return ResponseEntity.ok(Map.of(
                "claimId", claimId,
                "previousPayoutStatus", currentStatus != null ? currentStatus : "None",
                "newPayoutStatus", nextStatus,
                "status", claim.getStatus()
        ));
    }
}
