package com.example.demo.controller;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterAdjusterRequest;
import com.example.demo.dto.RegisterCustomerRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class AuthControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testCustomerRegisterAndLogin() throws Exception {
        RegisterCustomerRequest registerRequest = new RegisterCustomerRequest();
        registerRequest.setName("John Doe");
        registerRequest.setEmail("johndoe@example.com");
        registerRequest.setPassword("password123");
        registerRequest.setPolicyNumber("POL-100200");

        mockMvc.perform(post("/api/auth/customer/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("johndoe@example.com"))
                .andExpect(jsonPath("$.name").value("John Doe"));

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("johndoe@example.com");
        loginRequest.setPassword("password123");

        mockMvc.perform(post("/api/auth/customer/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("johndoe@example.com"));
    }

    @Test
    public void testAdjusterRegisterAndLogin() throws Exception {
        RegisterAdjusterRequest registerRequest = new RegisterAdjusterRequest();
        registerRequest.setName("Sarah Jenkins");
        registerRequest.setEmail("sarah.jenkins@claimverify.com");
        registerRequest.setEmployeeId("EMP-7788");
        registerRequest.setPassword("adjusterPass123");
        registerRequest.setRole("Senior Adjuster");

        mockMvc.perform(post("/api/auth/adjuster/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value("EMP-7788"))
                .andExpect(jsonPath("$.email").value("sarah.jenkins@claimverify.com"));

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail("EMP-7788");
        loginRequest.setPassword("adjusterPass123");

        mockMvc.perform(post("/api/auth/adjuster/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value("EMP-7788"));
    }
}
