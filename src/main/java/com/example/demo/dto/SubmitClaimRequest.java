package com.example.demo.dto;

import com.example.demo.entity.SubmittedDocument;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SubmitClaimRequest {
    private String policyNumber;

    @NotBlank(message = "Incident date is required")
    private String incidentDate;

    @NotBlank(message = "Incident location is required")
    private String incidentLocation;

    @NotBlank(message = "Insurance provider is required")
    private String insuranceProvider;

    @NotBlank(message = "Incident statement is required")
    private String statement;

    private String damageImageUrl;
    private String damageImagePublicId;
    private String policeStatementUrl;
    private String policeStatementPublicId;

    private List<SubmittedDocument> files = new ArrayList<>();

    public SubmitClaimRequest() {
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public void setPolicyNumber(String policyNumber) {
        this.policyNumber = policyNumber;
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

    public String getInsuranceProvider() {
        return insuranceProvider;
    }

    public void setInsuranceProvider(String insuranceProvider) {
        this.insuranceProvider = insuranceProvider;
    }

    public String getStatement() {
        return statement;
    }

    public void setStatement(String statement) {
        this.statement = statement;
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

    public List<SubmittedDocument> getFiles() {
        return files;
    }

    public void setFiles(List<SubmittedDocument> files) {
        this.files = files;
    }
}
