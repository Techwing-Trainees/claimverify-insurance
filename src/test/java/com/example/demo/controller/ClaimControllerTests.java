package com.example.demo.controller;

import com.example.demo.dto.SubmitClaimRequest;
import com.example.demo.dto.UpdateStatusRequest;
import com.example.demo.entity.ChatMessage;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class ClaimControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testSubmitAndQueryClaim() throws Exception {
        SubmitClaimRequest submitRequest = new SubmitClaimRequest();
        submitRequest.setPolicyNumber("SF-9911-TX");
        submitRequest.setInsuranceProvider("State Farm");
        submitRequest.setIncidentDate("2025-06-10");
        submitRequest.setIncidentLocation("Dallas, TX");
        submitRequest.setStatement("Vehicle was struck while legally parked near shopping mall.");
        submitRequest.setFiles(Collections.emptyList());

        MvcResult result = mockMvc.perform(post("/api/claims")
                .header("X-Customer-Email", "texas.customer@example.com")
                .header("X-Customer-Name", "Texas Customer")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(submitRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.policyholderEmail").value("texas.customer@example.com"))
                .andExpect(jsonPath("$.status").exists())
                .andReturn();

        String responseStr = result.getResponse().getContentAsString();
        String claimId = objectMapper.readTree(responseStr).get("id").asText();

        mockMvc.perform(get("/api/claims/" + claimId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(claimId));

        UpdateStatusRequest updateStatusRequest = new UpdateStatusRequest();
        updateStatusRequest.setStatus("Under Review");
        updateStatusRequest.setNote("Adjuster assigned for evidence audit.");
        updateStatusRequest.setAdjusterName("Sarah Jenkins");

        mockMvc.perform(put("/api/claims/" + claimId + "/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateStatusRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Under Review"))
                .andExpect(jsonPath("$.adjusterName").value("Sarah Jenkins"));

        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setSender("customer");
        chatMessage.setSenderName("Texas Customer");
        chatMessage.setText("Can you confirm if my police report was received?");

        mockMvc.perform(post("/api/claims/" + claimId + "/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(chatMessage)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages").isArray());
    }
}
