package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class GenAiPipelineResultDto {

    @JsonProperty("claim_id")
    private String claimId;

    @JsonProperty("status")
    private String status;

    @JsonProperty("current_stage")
    private String currentStage;

    @JsonProperty("document_processing")
    private DocumentProcessingDto documentProcessing;

    @JsonProperty("liability_assessment")
    private LiabilityAssessmentDto liabilityAssessment;

    @JsonProperty("risk_score")
    private RiskScoreDto riskScore;

    @JsonProperty("total_processing_time")
    private double totalProcessingTime;

    @JsonProperty("error_message")
    private String errorMessage;

    @JsonProperty("created_at")
    private String createdAt;

    @JsonProperty("completed_at")
    private String completedAt;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DocumentProcessingDto {
        @JsonProperty("extracted_data")
        private Map<String, Object> extractedData = new HashMap<>();

        @JsonProperty("policy_compliance")
        private Map<String, Object> policyCompliance = new HashMap<>();

        @JsonProperty("processing_notes")
        private List<String> processingNotes = new ArrayList<>();

        @JsonProperty("confidence_score")
        private double confidenceScore;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class LiabilityAssessmentDto {
        @JsonProperty("liability_percentage")
        private double liabilityPercentage;

        @JsonProperty("liability_party")
        private String liabilityParty;

        @JsonProperty("discrepancies")
        private List<String> discrepancies = new ArrayList<>();

        @JsonProperty("fraud_indicators")
        private List<Map<String, Object>> fraudIndicators = new ArrayList<>();

        @JsonProperty("overall_fraud_score")
        private double overallFraudScore;

        @JsonProperty("policy_limitation_issues")
        private List<String> policyLimitationIssues = new ArrayList<>();

        @JsonProperty("assessment_reasoning")
        private String assessmentReasoning;

        @JsonProperty("confidence_score")
        private double confidenceScore;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RiskScoreDto {
        @JsonProperty("risk_score")
        private int riskScore;

        @JsonProperty("decision")
        private String decision;

        @JsonProperty("decision_reasoning")
        private String decisionReasoning;

        @JsonProperty("risk_factors")
        private List<String> riskFactors = new ArrayList<>();

        @JsonProperty("payout")
        private PayoutDto payout = new PayoutDto();

        @JsonProperty("notification")
        private NotificationDto notification = new NotificationDto();

        @JsonProperty("processing_time_seconds")
        private double processingTimeSeconds;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PayoutDto {
        @JsonProperty("recommended_amount")
        private double recommendedAmount;

        @JsonProperty("deductible_applied")
        private double deductibleApplied;

        @JsonProperty("coverage_type")
        private String coverageType;

        @JsonProperty("breakdown")
        private Map<String, Double> breakdown = new HashMap<>();

        @JsonProperty("notes")
        private String notes;
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class NotificationDto {
        @JsonProperty("subject")
        private String subject;

        @JsonProperty("body")
        private String body;

        @JsonProperty("recipient_name")
        private String recipientName;

        @JsonProperty("recipient_email")
        private String recipientEmail;

        @JsonProperty("notification_type")
        private String notificationType;
    }
}
