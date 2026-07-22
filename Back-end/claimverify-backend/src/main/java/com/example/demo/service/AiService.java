package com.example.demo.service;

import com.example.demo.dto.GenAiPipelineResultDto;

import java.util.List;
import java.util.Map;

public interface AiService {
    /**
     * Analyzes an accident statement using Gemini AI.
     * 
     * @param statement Insured accident statement text
     * @return AI analysis summary text
     */
    String analyzeStatement(String statement);

    /**
     * Performs structured audit analysis on a claim using accident context.
     * 
     * @param statement Insured statement
     * @param insuranceProvider Insurance Provider
     * @param incidentLocation Incident Location
     * @param incidentDate Incident Date
     * @return Map containing riskScore, riskLevel, discrepancies, analysis, and recommendation
     */
    Map<String, Object> analyzeClaimDetailed(String statement, String insuranceProvider, String incidentLocation, String incidentDate);

    /**
     * Analyzes a claim by evaluating accident statement and uploaded text files/documents against customer policy rules.
     * 
     * @param statement Insured statement
     * @param policyRules Custom policy rules (or null to use default policy rules)
     * @param documentText Text content from uploaded files (e.g. police reports, statements, estimates)
     * @param insuranceProvider Insurance Provider
     * @param incidentLocation Incident Location
     * @param incidentDate Incident Date
     * @param coverage Policy Coverage
     * @param deductible Policy Deductible
     * @return Map containing riskScore, riskLevel, discrepancies, policyCompliance, analysis, and recommendation
     */
    Map<String, Object> analyzeClaimWithPolicyRules(
            String statement,
            String policyRules,
            String documentText,
            String insuranceProvider,
            String incidentLocation,
            String incidentDate,
            String coverage,
            String deductible
    );

    /**
     * Executes the full 3-Stage Gen-AI Pipeline via the Python FastAPI microservice (Gen-AI-service-main).
     */
    GenAiPipelineResultDto runGenAiPipeline(
            String policyholderName,
            String policyId,
            String email,
            String statement,
            String incidentDate,
            String incidentLocation,
            String damageDescription,
            double estimatedDamage,
            String policeReportNumber,
            List<String> witnesses,
            List<String> documentFilenames
    );

    /**
     * Checks the health and configuration of the Gen-AI Python microservice.
     */
    Map<String, Object> checkGenAiServiceHealth();
}
