package com.example.demo.controller;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterCustomerRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.RegisterAdjusterRequest;
import com.example.demo.entity.Adjuster;
import com.example.demo.entity.Customer;
import com.example.demo.service.AuthService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
@RequiredArgsConstructor
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    @PostMapping("/customer/login")
    public ResponseEntity<?> customerLogin(@Valid @RequestBody LoginRequest request, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        Customer customer = authService.customerLogin(request);
        if (customer != null) {
            logger.info("[AUTH API] Customer Login successful for email: {}", customer.getEmail());
            return ResponseEntity.ok(customer);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid email or password"));
    }

    @PostMapping("/customer/register")
    public ResponseEntity<?> customerRegister(@Valid @RequestBody RegisterCustomerRequest request, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        Customer customer = authService.customerRegister(request);
        if (customer != null) {
            logger.info("[AUTH API] Customer Registered & Persisted in DB: {} | ID: {}", customer.getEmail(), customer.getId());
            return ResponseEntity.ok(customer);
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "Registration failed. Email may already be in use."));
    }

    @PostMapping("/customer/reset-password")
    public ResponseEntity<?> resetPassword(@Valid @RequestBody ResetPasswordRequest request, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        boolean success = authService.resetPassword(request);
        if (success) {
            return ResponseEntity.ok(Map.of("message", "Password reset successfully."));
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Email not found."));
    }

    @PostMapping("/adjuster/login")
    public ResponseEntity<?> adjusterLogin(@Valid @RequestBody LoginRequest request, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        Adjuster adjuster = authService.adjusterLogin(request);
        if (adjuster != null) {
            logger.info("[AUTH API] Adjuster Login successful for email: {}", adjuster.getEmail());
            return ResponseEntity.ok(adjuster);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Invalid email, employee ID or password"));
    }

    @PostMapping("/adjuster/register")
    public ResponseEntity<?> adjusterRegister(@Valid @RequestBody RegisterAdjusterRequest request, BindingResult bindingResult) {
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        Adjuster adjuster = authService.adjusterRegister(request);
        if (adjuster != null) {
            logger.info("[AUTH API] Adjuster Registered & Persisted in DB: {} | Employee ID: {}", adjuster.getEmail(), adjuster.getEmployeeId());
            return ResponseEntity.ok(adjuster);
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", "Registration failed. Email or Employee ID may already be in use."));
    }

    private ResponseEntity<?> getErrorResponse(BindingResult bindingResult) {
        Map<String, String> errors = new HashMap<>();
        bindingResult.getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }
}
