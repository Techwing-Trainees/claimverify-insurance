package com.example.demo.controller;

import com.example.demo.entity.Claim;
import com.example.demo.repository.ClaimRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class OpenClawControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ClaimRepository claimRepository;

    @Test
    public void testOpenClawWorkflowEvaluation() throws Exception {
        Map<String, Object> req = new HashMap<>();
        req.put("claimId", "CV-TEST-101");
        req.put("riskScore", 15);
        req.put("riskLevel", "Low");
        req.put("aiAnalysis", "Clean statement with consistent documentation.");

        mockMvc.perform(post("/api/openclaw/workflow")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("APPROVE"))
                .andExpect(jsonPath("$.simulatedPayoutStatus").value("AI_APPROVED"));
    }

    @Test
    public void testSimulatePayoutPersistence() throws Exception {
        Claim claim = new Claim();
        claim.setId("CV-TEST-PAYOUT");
        claim.setStatus("Submitted");
        claim.setPayoutStatus("None");
        claimRepository.save(claim);

        mockMvc.perform(post("/api/openclaw/simulate-payout/CV-TEST-PAYOUT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newPayoutStatus").value("AI_APPROVED"))
                .andExpect(jsonPath("$.status").value("Approved"));

        mockMvc.perform(post("/api/openclaw/simulate-payout/CV-TEST-PAYOUT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.newPayoutStatus").value("PAYMENT_PENDING"));
    }
}
