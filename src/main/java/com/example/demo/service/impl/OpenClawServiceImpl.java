package com.example.demo.service.impl;

import com.example.demo.service.OpenClawService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OpenClawServiceImpl implements OpenClawService {

    private static final Logger logger = LoggerFactory.getLogger(OpenClawServiceImpl.class);

    private final RestClient restClient;

    @Value("${openclaw.service.url:http://localhost:8080/api/openclaw/workflow}")
    private String openClawUrl;

    @Value("${openclaw.risk-threshold.low:35}")
    private int lowThreshold;

    @Value("${openclaw.risk-threshold.high:70}")
    private int highThreshold;

    @Override
    public Map<String, Object> evaluateWorkflow(
            String claimId,
            int riskScore,
            String riskLevel,
            String aiAnalysis,
            List<String> discrepancies) {

        Map<String, Object> payload = new HashMap<>();
        payload.put("claimId", claimId);
        payload.put("riskScore", riskScore);
        payload.put("riskLevel", riskLevel);
        payload.put("aiAnalysis", aiAnalysis);
        payload.put("discrepancies", discrepancies != null ? discrepancies : Collections.emptyList());

        // Try HTTP call to external OpenClaw workflow service if non-local endpoint is configured
        if (openClawUrl != null && !openClawUrl.contains("localhost:8080/api/openclaw")) {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> response = restClient.post()
                        .uri(openClawUrl)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .body(Map.class);

                if (response != null && response.containsKey("decision")) {
                    logger.info("Successfully received workflow decision from external OpenClaw service for claim {}", claimId);
                    return response;
                }
            } catch (Exception e) {
                logger.warn("External OpenClaw service unreachable ({}), defaulting to embedded OpenClaw engine: {}", openClawUrl, e.getMessage());
            }
        }

        // Embedded OpenClaw Decision Engine Fallback Logic
        return executeEmbeddedOpenClawEngine(claimId, riskScore, riskLevel, discrepancies);
    }

    @Override
    public String advanceSimulatedPayout(String currentPayoutStatus) {
        if (currentPayoutStatus == null || currentPayoutStatus.equalsIgnoreCase("None") || currentPayoutStatus.equalsIgnoreCase("Pending")) {
            return "AI_APPROVED";
        } else if (currentPayoutStatus.equalsIgnoreCase("AI_APPROVED")) {
            return "PAYMENT_PENDING";
        } else if (currentPayoutStatus.equalsIgnoreCase("PAYMENT_PENDING")) {
            return "PAID (simulated)";
        }
        return "PAID (simulated)";
    }

    private Map<String, Object> executeEmbeddedOpenClawEngine(
            String claimId,
            int riskScore,
            String riskLevel,
            List<String> discrepancies) {

        Map<String, Object> result = new HashMap<>();
        String decision;
        String recommendation;
        String draftNotification;
        String simulatedPayoutStatus;

        if (riskScore < lowThreshold) {
            decision = "APPROVE";
            simulatedPayoutStatus = "AI_APPROVED";
            recommendation = String.format(
                "OpenClaw Approval Recommendation: LOW RISK (Score: %d). Claim complies with policy guidelines. Fast-track automated approval recommended.",
                riskScore
            );
            draftNotification = String.format(
                "Dear Policyholder, your claim %s has been evaluated and approved by our automated AI verification process. Settlement processing initiated.",
                claimId
            );
        } else if (riskScore < highThreshold) {
            decision = "MANUAL_REVIEW";
            simulatedPayoutStatus = "PENDING";
            recommendation = String.format(
                "OpenClaw Workflow Recommendation: MODERATE RISK (Score: %d). Manual inspection by claim adjuster recommended. Identified concerns: %s",
                riskScore,
                (discrepancies != null && !discrepancies.isEmpty()) ? String.join("; ", discrepancies) : "Minor metadata variance"
            );
            draftNotification = String.format(
                "Dear Policyholder, your claim %s has been received and assigned to an insurance adjuster for standard verification.",
                claimId
            );
        } else {
            decision = "REJECT";
            simulatedPayoutStatus = "NONE";
            recommendation = String.format(
                "OpenClaw Workflow Recommendation: HIGH RISK (Score: %d). Potential discrepancies detected (%s). Flagged for Special Investigation Unit (SIU) audit.",
                riskScore,
                (discrepancies != null && !discrepancies.isEmpty()) ? String.join("; ", discrepancies) : "Statement inconsistency"
            );
            draftNotification = String.format(
                "Dear Policyholder, claim %s requires additional documentation before processing can continue. An adjuster will reach out shortly.",
                claimId
            );
        }

        result.put("decision", decision);
        result.put("recommendation", recommendation);
        result.put("draftNotification", draftNotification);
        result.put("simulatedPayoutStatus", simulatedPayoutStatus);
        result.put("engine", "Embedded OpenClaw Engine v1.0");
        return result;
    }
}
