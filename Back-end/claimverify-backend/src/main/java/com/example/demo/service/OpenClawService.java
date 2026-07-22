package com.example.demo.service;

import java.util.List;
import java.util.Map;

public interface OpenClawService {
    /**
     * Evaluates claim risk assessment and returns workflow decision, recommendation, and draft notification.
     * 
     * @param claimId Claim ID
     * @param riskScore Risk score (0-100)
     * @param riskLevel Risk level ("Low", "Medium", "High")
     * @param aiAnalysis AI statement analysis report
     * @param discrepancies Detected discrepancies list
     * @return Map containing decision, recommendation, draftNotification, and simulatedPayoutStatus
     */
    Map<String, Object> evaluateWorkflow(String claimId, int riskScore, String riskLevel, String aiAnalysis, List<String> discrepancies);

    /**
     * Advances simulated payout state (PENDING -> AI_APPROVED -> PAYMENT_PENDING -> PAID (simulated)).
     * 
     * @param currentPayoutStatus Current payout status string
     * @return Next simulated payout status
     */
    String advanceSimulatedPayout(String currentPayoutStatus);
}
