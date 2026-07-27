package com.example.demo.controller;

import com.example.demo.dto.GenAiPipelineResultDto;
import com.example.demo.service.AiService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    /**
     * Analyze an accident statement and uploaded text documents against customer policy rules using Gemini AI / Gen-AI Pipeline.
     */
    @PostMapping("/analyze")
    public ResponseEntity<?> analyzeStatement(@RequestBody Map<String, String> request) {
        String statement = request.get("statement");
        if (statement == null || statement.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Accident statement is required for AI analysis."));
        }

        String policyRules = request.get("policyRules");
        String documentText = request.get("documentText");
        String insuranceProvider = request.get("insuranceProvider");
        String incidentLocation = request.get("incidentLocation");
        String incidentDate = request.get("incidentDate");
        String coverage = request.get("coverage");
        String deductible = request.get("deductible");

        Map<String, Object> analysisResult = aiService.analyzeClaimWithPolicyRules(
                statement,
                policyRules,
                documentText,
                insuranceProvider,
                incidentLocation,
                incidentDate,
                coverage,
                deductible
        );

        return ResponseEntity.ok(analysisResult);
    }

    /**
     * Health check endpoint for the Gen-AI Python FastAPI microservice (Gen-AI-service-main).
     */
    @GetMapping("/genai-service/health")
    public ResponseEntity<?> getGenAiServiceHealth() {
        Map<String, Object> health = aiService.checkGenAiServiceHealth();
        return ResponseEntity.ok(health);
    }

    /**
     * Directly invoke the 3-Stage Gen-AI Pipeline service.
     */
    @PostMapping("/genai-service/pipeline")
    public ResponseEntity<?> executeGenAiPipeline(@RequestBody Map<String, Object> request) {
        String policyholderName = (String) request.getOrDefault("policyholderName", "Jane Doe");
        String policyId = (String) request.getOrDefault("policyId", "POL-AUTO-001");
        String email = (String) request.getOrDefault("email", "policyholder@example.com");
        String statement = (String) request.getOrDefault("statement", "Accident statement for evaluation.");
        String incidentDate = (String) request.getOrDefault("incidentDate", "2025-07-15");
        String incidentLocation = (String) request.getOrDefault("incidentLocation", "Main St");
        String damageDescription = (String) request.getOrDefault("damageDescription", "Vehicle damage");
        
        double estimatedDamage = 5000.00;
        if (request.containsKey("estimatedDamage")) {
            Object est = request.get("estimatedDamage");
            if (est instanceof Number) {
                estimatedDamage = ((Number) est).doubleValue();
            }
        }
        
        String policeReportNumber = (String) request.getOrDefault("policeReportNumber", "");

        @SuppressWarnings("unchecked")
        List<String> witnesses = (List<String>) request.getOrDefault("witnesses", List.of());
        @SuppressWarnings("unchecked")
        List<String> documentFilenames = (List<String>) request.getOrDefault("documentFilenames", List.of());

        GenAiPipelineResultDto result = aiService.runGenAiPipeline(
                policyholderName,
                policyId,
                email,
                statement,
                incidentDate,
                incidentLocation,
                damageDescription,
                estimatedDamage,
                policeReportNumber,
                witnesses,
                documentFilenames
        );

        if (result != null) {
            return ResponseEntity.ok(result);
        }

        return ResponseEntity.status(503).body(Map.of(
                "error", "Gen-AI microservice unavailable or offline. Defaulting to fallback embedded logic.",
                "status", "SERVICE_UNAVAILABLE"
        ));
    }
}
