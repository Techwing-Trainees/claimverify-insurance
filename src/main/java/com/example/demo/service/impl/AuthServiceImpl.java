package com.example.demo.service.impl;

import com.example.demo.dto.*;
import com.example.demo.entity.Adjuster;
import com.example.demo.entity.Customer;
import com.example.demo.repository.AdjusterRepository;
import com.example.demo.repository.CustomerRepository;
import com.example.demo.service.AuthService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Random;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AdjusterRepository adjusterRepository;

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
        if (!found.isPresent()) {
            found = customerRepository.findAll().stream()
                    .filter(c -> c.getEmail() != null && c.getEmail().trim().equalsIgnoreCase(email))
                    .findFirst();
        }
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
        boolean exists = customerRepository.findAll().stream()
                .anyMatch(c -> c.getEmail() != null && c.getEmail().trim().equalsIgnoreCase(email));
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
            policyNum = "SF-" + (100000 + new Random().nextInt(900000)) + "-AZ";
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
        Optional<Customer> customerOpt = customerRepository.findAll().stream()
                .filter(c -> c.getEmail() != null && c.getEmail().trim().equalsIgnoreCase(email))
                .findFirst();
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
        Optional<Adjuster> found = adjusterRepository.findAll().stream()
                .filter(a -> (a.getEmail() != null && a.getEmail().trim().equalsIgnoreCase(identifier)) ||
                             (a.getEmployeeId() != null && a.getEmployeeId().trim().equalsIgnoreCase(identifier)))
                .findFirst();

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

        boolean exists = adjusterRepository.findAll().stream()
                .anyMatch(a -> (a.getEmail() != null && a.getEmail().trim().equalsIgnoreCase(email)) ||
                               (a.getEmployeeId() != null && a.getEmployeeId().trim().equalsIgnoreCase(empId)));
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
