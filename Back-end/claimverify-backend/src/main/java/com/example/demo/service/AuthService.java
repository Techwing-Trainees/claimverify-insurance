package com.example.demo.service;

import com.example.demo.dto.*;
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
