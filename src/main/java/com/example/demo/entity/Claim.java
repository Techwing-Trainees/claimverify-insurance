package com.example.demo.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Data;
import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "claims")
public class Claim {

    @Id
    private String id; // e.g. "CV-99824"

    private String policyNumber;
    private String type;
    private String subtype;
    private String policyholder;
    private String policyholderEmail;
    private String dateSubmitted;
    private String status; // e.g. 'Submitted', 'Under Review', 'Flagged', 'Approved', 'Payout Scheduled', 'Denied'
    private String payoutStatus; // e.g. 'Pending', 'Scheduled', 'Completed', 'None'
    private Integer riskScore;
    private String riskLevel; // 'High', 'Medium', 'Low'

    @Lob
    @Column(columnDefinition = "TEXT")
    private String statement;

    private String adjusterName;
    private String estCompletion;
    private String coverage;
    private String deductible;
    private String policyStart;
    private String insuranceProvider;
    private String incidentDate;
    private String incidentLocation;
    private String damageImageUrl;
    private String damageImagePublicId;
    private String policeStatementUrl;
    private String policeStatementPublicId;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String aiAnalysis;

    private String openClawDecision;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String openClawRecommendation;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String draftNotification;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "claim_evidence_photos", joinColumns = @JoinColumn(name = "claim_id"))
    @Column(name = "photo_name")
    @Fetch(FetchMode.SUBSELECT)
    private List<String> evidencePhotos = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "claim_discrepancies", joinColumns = @JoinColumn(name = "claim_id"))
    @Column(name = "discrepancy")
    @Fetch(FetchMode.SUBSELECT)
    private List<String> discrepancies = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "claim_documents", joinColumns = @JoinColumn(name = "claim_id"))
    @Fetch(FetchMode.SUBSELECT)
    private List<SubmittedDocument> submittedDocuments = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "claim_timeline", joinColumns = @JoinColumn(name = "claim_id"))
    @Fetch(FetchMode.SUBSELECT)
    private List<TimelineEvent> timeline = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "claim_messages", joinColumns = @JoinColumn(name = "claim_id"))
    @Fetch(FetchMode.SUBSELECT)
    private List<ChatMessage> messages = new ArrayList<>();

    public Claim() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSubtype() {
        return subtype;
    }

    public void setSubtype(String subtype) {
        this.subtype = subtype;
    }

    public String getPolicyholder() {
        return policyholder;
    }

    public void setPolicyholder(String policyholder) {
        this.policyholder = policyholder;
    }

    public String getPolicyholderEmail() {
        return policyholderEmail;
    }

    public void setPolicyholderEmail(String policyholderEmail) {
        this.policyholderEmail = policyholderEmail;
    }

    public String getDateSubmitted() {
        return dateSubmitted;
    }

    public void setDateSubmitted(String dateSubmitted) {
        this.dateSubmitted = dateSubmitted;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPayoutStatus() {
        return payoutStatus;
    }

    public void setPayoutStatus(String payoutStatus) {
        this.payoutStatus = payoutStatus;
    }

    public Integer getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Integer riskScore) {
        this.riskScore = riskScore;
    }

    public String getRiskLevel() {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel) {
        this.riskLevel = riskLevel;
    }

    public String getStatement() {
        return statement;
    }

    public void setStatement(String statement) {
        this.statement = statement;
    }

    public String getAdjusterName() {
        return adjusterName;
    }

    public void setAdjusterName(String adjusterName) {
        this.adjusterName = adjusterName;
    }

    public String getEstCompletion() {
        return estCompletion;
    }

    public void setEstCompletion(String estCompletion) {
        this.estCompletion = estCompletion;
    }

    public String getCoverage() {
        return coverage;
    }

    public void setCoverage(String coverage) {
        this.coverage = coverage;
    }

    public String getDeductible() {
        return deductible;
    }

    public void setDeductible(String deductible) {
        this.deductible = deductible;
    }

    public String getPolicyStart() {
        return policyStart;
    }

    public void setPolicyStart(String policyStart) {
        this.policyStart = policyStart;
    }

    public String getInsuranceProvider() {
        return insuranceProvider;
    }

    public void setInsuranceProvider(String insuranceProvider) {
        this.insuranceProvider = insuranceProvider;
    }

    public String getIncidentDate() {
        return incidentDate;
    }

    public void setIncidentDate(String incidentDate) {
        this.incidentDate = incidentDate;
    }

    public String getIncidentLocation() {
        return incidentLocation;
    }

    public void setIncidentLocation(String incidentLocation) {
        this.incidentLocation = incidentLocation;
    }

    public String getDamageImageUrl() {
        return damageImageUrl;
    }

    public void setDamageImageUrl(String damageImageUrl) {
        this.damageImageUrl = damageImageUrl;
    }

    public String getDamageImagePublicId() {
        return damageImagePublicId;
    }

    public void setDamageImagePublicId(String damageImagePublicId) {
        this.damageImagePublicId = damageImagePublicId;
    }

    public String getPoliceStatementUrl() {
        return policeStatementUrl;
    }

    public void setPoliceStatementUrl(String policeStatementUrl) {
        this.policeStatementUrl = policeStatementUrl;
    }

    public String getPoliceStatementPublicId() {
        return policeStatementPublicId;
    }

    public void setPoliceStatementPublicId(String policeStatementPublicId) {
        this.policeStatementPublicId = policeStatementPublicId;
    }

    public String getAiAnalysis() {
        return aiAnalysis;
    }

    public void setAiAnalysis(String aiAnalysis) {
        this.aiAnalysis = aiAnalysis;
    }

    public String getOpenClawDecision() {
        return openClawDecision;
    }

    public void setOpenClawDecision(String openClawDecision) {
        this.openClawDecision = openClawDecision;
    }

    public String getOpenClawRecommendation() {
        return openClawRecommendation;
    }

    public void setOpenClawRecommendation(String openClawRecommendation) {
        this.openClawRecommendation = openClawRecommendation;
    }

    public String getDraftNotification() {
        return draftNotification;
    }

    public void setDraftNotification(String draftNotification) {
        this.draftNotification = draftNotification;
    }

    public List<String> getEvidencePhotos() {
        return evidencePhotos;
    }

    public void setEvidencePhotos(List<String> evidencePhotos) {
        this.evidencePhotos = evidencePhotos;
    }

    public List<String> getDiscrepancies() {
        return discrepancies;
    }

    public void setDiscrepancies(List<String> discrepancies) {
        this.discrepancies = discrepancies;
    }

    public List<SubmittedDocument> getSubmittedDocuments() {
        return submittedDocuments;
    }

    public void setSubmittedDocuments(List<SubmittedDocument> submittedDocuments) {
        this.submittedDocuments = submittedDocuments;
    }

    public List<TimelineEvent> getTimeline() {
        return timeline;
    }

    public void setTimeline(List<TimelineEvent> timeline) {
        this.timeline = timeline;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages;
    }
}
