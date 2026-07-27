package com.example.demo.service.impl;

import com.example.demo.dto.SubmitClaimRequest;
import com.example.demo.dto.UpdateStatusRequest;
import com.example.demo.entity.Claim;
import com.example.demo.entity.SubmittedDocument;
import com.example.demo.entity.TimelineEvent;
import com.example.demo.repository.ClaimRepository;
import com.example.demo.service.ClaimService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ClaimServiceImpl implements ClaimService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ClaimRepository claimRepository;

    private final com.example.demo.service.AiService aiService;

    private final com.example.demo.service.OpenClawService openClawService;



    @PostConstruct
    public void init() {
        seedClaims();
    }

    @Override
    public List<Claim> getAllClaims() {
        return claimRepository.findAll();
    }

    @Override
    public List<Claim> getClaimsByCustomerEmail(String email) {
        return claimRepository.findByPolicyholderEmail(email);
    }

    @Override
    public Optional<Claim> getClaimById(String id) {
        return claimRepository.findById(id);
    }

    @Override
    public Claim submitClaim(SubmitClaimRequest request, String customerEmail, String customerName) {
        String claimId = "CV-" + (99828 + SECURE_RANDOM.nextInt(5000));
        
        DateTimeFormatter customDateFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.US);
        DateTimeFormatter fullTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a", Locale.US);
        
        LocalDateTime now = LocalDateTime.now();
        String currentDateStr = now.format(customDateFormatter);
        String currentFullTimeStr = now.format(fullTimeFormatter);

        // Extract text file names, content, and references
        StringBuilder documentTextBuilder = new StringBuilder();
        if (request.getFiles() != null && !request.getFiles().isEmpty()) {
            for (SubmittedDocument doc : request.getFiles()) {
                documentTextBuilder.append("--- Document File: ").append(doc.getName())
                        .append(" (Size: ").append(doc.getSize()).append(") ---\n");
                if (doc.getContent() != null && !doc.getContent().trim().isEmpty()) {
                    documentTextBuilder.append("EXTRACTED DOCUMENT TEXT CONTENT:\n")
                            .append(doc.getContent()).append("\n\n");
                } else {
                    documentTextBuilder.append("FILE NAME: ").append(doc.getName()).append("\n\n");
                }
            }
        }
        if (request.getPoliceStatementUrl() != null) {
            documentTextBuilder.append("- Police Statement File URL: ").append(request.getPoliceStatementUrl()).append("\n");
        }

        // Invoke Gemini AI policy rules analysis via LangChain4j
        Map<String, Object> aiResult = aiService.analyzeClaimWithPolicyRules(
                request.getStatement(),
                null, // Uses customer policy rules
                documentTextBuilder.toString(),
                request.getInsuranceProvider(),
                request.getIncidentLocation(),
                request.getIncidentDate(),
                "$50,000 / Collision",
                "$500.00"
        );

        int riskScore = (Integer) aiResult.getOrDefault("riskScore", 30);
        String riskLevel = (String) aiResult.getOrDefault("riskLevel", "Low");
        @SuppressWarnings("unchecked")
        List<String> discrepancies = (List<String>) aiResult.getOrDefault("discrepancies", new ArrayList<>());
        String aiAnalysis = (String) aiResult.get("aiAnalysis");

        // Evaluate OpenClaw Workflow Approval Engine
        Map<String, Object> openClawResult = openClawService.evaluateWorkflow(
                claimId, riskScore, riskLevel, aiAnalysis, discrepancies
        );

        String openClawDecision = (String) openClawResult.getOrDefault("decision", "MANUAL_REVIEW");
        String openClawRecommendation = (String) openClawResult.getOrDefault("recommendation", "Manual review recommended.");
        String draftNotification = (String) openClawResult.getOrDefault("draftNotification", "");
        String simulatedPayoutStatus = (String) openClawResult.getOrDefault("simulatedPayoutStatus", "Pending");

        if (aiResult.containsKey("pipelineResult") && aiResult.get("pipelineResult") instanceof com.example.demo.dto.GenAiPipelineResultDto) {
            com.example.demo.dto.GenAiPipelineResultDto dto = (com.example.demo.dto.GenAiPipelineResultDto) aiResult.get("pipelineResult");
            if (dto.getRiskScore() != null) {
                if (dto.getRiskScore().getDecision() != null) {
                    openClawDecision = dto.getRiskScore().getDecision();
                }
                if (dto.getRiskScore().getDecisionReasoning() != null) {
                    openClawRecommendation = dto.getRiskScore().getDecisionReasoning();
                }
                if (dto.getRiskScore().getNotification() != null && dto.getRiskScore().getNotification().getBody() != null
                        && !dto.getRiskScore().getNotification().getBody().isEmpty()) {
                    draftNotification = dto.getRiskScore().getNotification().getBody();
                }
            }
        }

        String status = "Submitted";
        if ("APPROVE".equalsIgnoreCase(openClawDecision) || "APPROVED".equalsIgnoreCase(openClawDecision)) {
            status = "Approved";
        } else if (riskScore >= 70 || "REJECT".equalsIgnoreCase(openClawDecision) || "REJECTED".equalsIgnoreCase(openClawDecision)) {
            status = "Flagged";
        } else if (riskScore >= 35 || "MANUAL_REVIEW".equalsIgnoreCase(openClawDecision)) {
            status = "Under Review";
        }


        List<String> evidencePhotos = request.getFiles().stream()
                .map(SubmittedDocument::getName)
                .filter(name -> name.toLowerCase().matches(".*\\.(jpg|jpeg|png)$"))
                .map(name -> name.replaceAll("\\.[^/.]+$", ""))
                .collect(Collectors.toList());

        Claim claim = new Claim();
        claim.setId(claimId);
        claim.setPolicyNumber(request.getPolicyNumber() != null ? request.getPolicyNumber() : "SF-8829-XJ");
        claim.setType("Auto Insurance");
        claim.setSubtype("Collision Assessment");
        claim.setPolicyholder(customerName);
        claim.setPolicyholderEmail(customerEmail);
        claim.setDateSubmitted(currentDateStr);
        claim.setStatus(status);
        claim.setPayoutStatus(simulatedPayoutStatus);
        claim.setRiskScore(riskScore);
        claim.setRiskLevel(riskLevel);
        claim.setStatement(request.getStatement());
        claim.setAiAnalysis(aiAnalysis);
        claim.setOpenClawDecision(openClawDecision);
        claim.setOpenClawRecommendation(openClawRecommendation);
        claim.setDraftNotification(draftNotification);
        claim.setEvidencePhotos(evidencePhotos);
        claim.setSubmittedDocuments(request.getFiles().isEmpty() ? Arrays.asList(
                new SubmittedDocument("car_damage_front.jpg", "2.4 MB"),
                new SubmittedDocument("police_report.pdf", "1.1 MB")
        ) : request.getFiles());
        claim.setAdjusterName("Sarah Jenkins");
        claim.setEstCompletion(now.plusDays(7).format(customDateFormatter));
        claim.setCoverage("$50,000 / $100k");
        claim.setDeductible("$500.00");
        claim.setPolicyStart("Jan 12, 2023");
        claim.setInsuranceProvider(request.getInsuranceProvider());
        claim.setIncidentDate(request.getIncidentDate());
        claim.setIncidentLocation(request.getIncidentLocation());
        claim.setDamageImageUrl(request.getDamageImageUrl());
        claim.setDamageImagePublicId(request.getDamageImagePublicId());
        claim.setPoliceStatementUrl(request.getPoliceStatementUrl());
        claim.setPoliceStatementPublicId(request.getPoliceStatementPublicId());
        claim.setDiscrepancies(discrepancies);

        List<TimelineEvent> timeline = new ArrayList<>();
        timeline.add(new TimelineEvent(currentFullTimeStr, "Claim Submitted", "Claim successfully uploaded by Policyholder."));
        timeline.add(new TimelineEvent(currentFullTimeStr, "AI Integrity Audit", "Automated assessment completed. Risk rating: " + riskLevel + " (" + riskScore + ")."));
        timeline.add(new TimelineEvent(currentFullTimeStr, "OpenClaw Workflow Audit", "Approval Decision: " + openClawDecision + ". Simulated Payout: " + simulatedPayoutStatus + "."));
        claim.setTimeline(timeline);

        return claimRepository.save(claim);
    }

    @Override
    public Claim updateClaimStatus(String claimId, UpdateStatusRequest request) {
        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isPresent()) {
            Claim claim = claimOpt.get();
            claim.setStatus(request.getStatus());
            if (request.getPayoutStatus() != null) {
                claim.setPayoutStatus(request.getPayoutStatus());
            }
            if (request.getAdjusterName() != null && !request.getAdjusterName().trim().isEmpty()) {
                claim.setAdjusterName(request.getAdjusterName().trim());
            }

            DateTimeFormatter fullTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a", Locale.US);
            String currentFullTimeStr = LocalDateTime.now().format(fullTimeFormatter);

            String desc = request.getNote() != null && !request.getNote().trim().isEmpty() 
                    ? request.getNote() 
                    : "Status updated to " + request.getStatus() + " by Adjuster.";

            List<TimelineEvent> timeline = new ArrayList<>(claim.getTimeline());
            timeline.add(0, new TimelineEvent(currentFullTimeStr, "Status: " + request.getStatus(), desc));
            claim.setTimeline(timeline);

            return claimRepository.save(claim);
        }
        return null;
    }

    @Override
    public Claim addChatMessage(String claimId, com.example.demo.entity.ChatMessage message) {
        Optional<Claim> claimOpt = claimRepository.findById(claimId);
        if (claimOpt.isPresent()) {
            Claim claim = claimOpt.get();
            if (message.getId() == null || message.getId().isEmpty()) {
                message.setId(UUID.randomUUID().toString());
            }
            if (message.getTimestamp() == null || message.getTimestamp().isEmpty()) {
                DateTimeFormatter fullTimeFormatter = DateTimeFormatter.ofPattern("MMM dd, yyyy 'at' hh:mm a", Locale.US);
                message.setTimestamp(LocalDateTime.now().format(fullTimeFormatter));
            }
            List<com.example.demo.entity.ChatMessage> msgs = new ArrayList<>(claim.getMessages());
            msgs.add(message);
            claim.setMessages(msgs);
            return claimRepository.save(claim);
        }
        return null;
    }

    @Override
    public void seedClaims() {
        // No default claims seeded: requires fresh claim submission
    }
}
