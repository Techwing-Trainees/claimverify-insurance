package com.example.demo.service.impl;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterCustomerRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.RegisterAdjusterRequest;
import com.example.demo.entity.Adjuster;
import com.example.demo.entity.Customer;
import com.example.demo.repository.AdjusterRepository;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.service.AuthService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CustomerRepository customerRepository;

    private final AdjusterRepository adjusterRepository;

    @PostConstruct
    public void init() {
        seedData();
    }

    @Override
    public Customer customerLogin(LoginRequest request) {
        if (request == null || request.getEmail() == null || request.getPassword() == null) {
            return null;
        }
        String email = request.getEmail().trim().toLowerCase();
        Optional<Customer> found = customerRepository.findByEmail(email);
        if (found.isPresent() && found.get().getPassword().equals(request.getPassword())) {
            return found.get();
        }
        return null;
    }

    @Override
    public Customer customerRegister(RegisterCustomerRequest request) {
        if (request == null || request.getEmail() == null || request.getName() == null) {
            return null;
        }
        String email = request.getEmail().trim().toLowerCase();
        boolean exists = customerRepository.findByEmail(email).isPresent();
        if (exists) {
            return null;
        }
        Customer customer = new Customer();
        customer.setName(request.getName().trim());
        customer.setEmail(email);
        customer.setPassword(request.getPassword());
        customer.setProvider("State Farm");
        
        String policyNum = request.getPolicyNumber();
        if (policyNum == null || policyNum.trim().isEmpty()) {
            policyNum = "SF-" + (100000 + SECURE_RANDOM.nextInt(900000)) + "-AZ";
        } else {
            policyNum = policyNum.trim();
        }
        customer.setPolicyNumber(policyNum);

        return customerRepository.save(customer);
    }

    @Override
    public boolean resetPassword(ResetPasswordRequest request) {
        if (request == null || request.getEmail() == null || request.getNewPassword() == null) {
            return false;
        }
        String email = request.getEmail().trim().toLowerCase();
        Optional<Customer> customerOpt = customerRepository.findByEmail(email);
        if (customerOpt.isPresent()) {
            Customer customer = customerOpt.get();
            customer.setPassword(request.getNewPassword());
            customerRepository.save(customer);
            return true;
        }
        return false;
    }

    @Override
    public Adjuster adjusterLogin(LoginRequest request) {
        if (request == null || request.getEmail() == null || request.getPassword() == null) {
            return null;
        }
        String identifier = request.getEmail().trim().toLowerCase();
        Optional<Adjuster> found = adjusterRepository.findByEmail(identifier);
        if (!found.isPresent()) {
            found = adjusterRepository.findByEmployeeIdIgnoreCase(identifier);
        }

        if (found.isPresent() && found.get().getPassword().equals(request.getPassword())) {
            return found.get();
        }
        return null;
    }

    @Override
    public Adjuster adjusterRegister(RegisterAdjusterRequest request) {
        if (request == null || request.getEmail() == null || request.getEmployeeId() == null) {
            return null;
        }
        String email = request.getEmail().trim().toLowerCase();
        String empId = request.getEmployeeId().trim();

        boolean exists = adjusterRepository.findByEmail(email).isPresent() || adjusterRepository.findByEmployeeIdIgnoreCase(empId).isPresent();
        if (exists) {
            return null;
        }
        Adjuster adjuster = new Adjuster();
        adjuster.setName(request.getName().trim());
        adjuster.setEmail(email);
        adjuster.setEmployeeId(empId);
        adjuster.setPassword(request.getPassword());
        
        String role = request.getRole();
        if (role == null || role.trim().isEmpty()) {
            role = "Claim Specialist";
        }
        adjuster.setRole(role);

        return adjusterRepository.save(adjuster);
    }

    @Override
    public void seedData() {
        // No default seed data: requires fresh registration and login
    }
}
