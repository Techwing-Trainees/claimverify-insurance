import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ClaimService } from '../../services/claim.service';

@Component({
  selector: 'app-customer-forgot-password',
  templateUrl: './customer-forgot-password.component.html',
  styleUrls: ['./customer-forgot-password.component.css']
})
export class CustomerForgotPasswordComponent implements OnInit {
  forgotForm!: FormGroup;
  isSubmitted = false;
  isLoading = false;

  constructor(
    private fb: FormBuilder,
    private router: Router,
    private claimService: ClaimService
  ) {}

  ngOnInit() {
    this.forgotForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]]
    });
  }

  onSubmit() {
    if (this.forgotForm.invalid) return;

    this.isLoading = true;
    const { email } = this.forgotForm.value;
    
    setTimeout(() => {
      this.claimService.setResetEmail(email);
      this.isLoading = false;
      this.isSubmitted = true;
      
      // Auto redirect to reset screen after 3 seconds for mock simulation ease
      setTimeout(() => {
        this.router.navigate(['/reset-password']);
      }, 3000);
    }, 1000);
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }
}
