package com.example.demo.controller;

import com.example.demo.dto.SubmitClaimRequest;
import com.example.demo.dto.UpdateStatusRequest;
import com.example.demo.entity.Claim;
import com.example.demo.service.ClaimService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/claims")
@CrossOrigin(origins = "http://localhost:4200", allowCredentials = "true")
@RequiredArgsConstructor
public class ClaimController {

    private static final Logger logger = LoggerFactory.getLogger(ClaimController.class);

    private final ClaimService claimService;

    @GetMapping
    public ResponseEntity<List<Claim>> getAllClaims() {
        return ResponseEntity.ok(claimService.getAllClaims());
    }

    @GetMapping("/customer")
    public ResponseEntity<List<Claim>> getClaimsByCustomerEmail(@RequestParam String email) {
        return ResponseEntity.ok(claimService.getClaimsByCustomerEmail(email));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getClaimById(@PathVariable String id) {
        Optional<Claim> claimOpt = claimService.getClaimById(id);
        if (claimOpt.isPresent()) {
            return ResponseEntity.ok(claimOpt.get());
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Claim not found"));
    }

    @PostMapping
    public ResponseEntity<?> submitClaim(
            @Valid @RequestBody SubmitClaimRequest request,
            BindingResult bindingResult,
            @RequestHeader(value = "X-Customer-Email", required = false) String customerEmail,
            @RequestHeader(value = "X-Customer-Name", required = false) String customerName) {
            
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        Claim claim = claimService.submitClaim(request, customerEmail, customerName);
        logger.info("[CLAIM API] Claim Submitted & Persisted in DB: {} | Policyholder: {}", claim.getId(), claim.getPolicyholder());
        return ResponseEntity.status(HttpStatus.CREATED).body(claim);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<?> updateClaimStatus(
            @PathVariable String id,
            @Valid @RequestBody UpdateStatusRequest request,
            BindingResult bindingResult) {
            
        if (bindingResult.hasErrors()) {
            return getErrorResponse(bindingResult);
        }
        Claim updatedClaim = claimService.updateClaimStatus(id, request);
        if (updatedClaim != null) {
            logger.info("[CLAIM API] Claim Status Updated in DB: {} | New Status: {}", id, request.getStatus());
            return ResponseEntity.ok(updatedClaim);
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Claim not found"));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<?> addChatMessage(
            @PathVariable String id,
            @RequestBody com.example.demo.entity.ChatMessage message) {
        if (message.getText() == null || message.getText().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Message text is required"));
        }
        Claim updatedClaim = claimService.addChatMessage(id, message);
        if (updatedClaim != null) {
            return ResponseEntity.ok(updatedClaim);
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Claim not found"));
    }

    private ResponseEntity<?> getErrorResponse(BindingResult bindingResult) {
        Map<String, String> errors = new HashMap<>();
        bindingResult.getFieldErrors().forEach(err -> errors.put(err.getField(), err.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }
}
