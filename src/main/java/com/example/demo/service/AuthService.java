package com.example.demo.service;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RegisterCustomerRequest;
import com.example.demo.dto.ResetPasswordRequest;
import com.example.demo.dto.RegisterAdjusterRequest;
import com.example.demo.entity.Adjuster;
import com.example.demo.entity.Customer;

public interface AuthService {
    Customer customerLogin(LoginRequest request);
    Customer customerRegister(RegisterCustomerRequest request);
    boolean resetPassword(ResetPasswordRequest request);
    Adjuster adjusterLogin(LoginRequest request);
    Adjuster adjusterRegister(RegisterAdjusterRequest request);
    void seedData();
}
