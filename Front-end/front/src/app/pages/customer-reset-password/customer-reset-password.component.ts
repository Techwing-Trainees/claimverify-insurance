import { Component, OnInit, OnDestroy } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ClaimService } from '../../services/claim.service';

@Component({
  selector: 'app-customer-reset-password',
  templateUrl: './customer-reset-password.component.html',
  styleUrls: ['./customer-reset-password.component.css']
})
export class CustomerResetPasswordComponent implements OnInit, OnDestroy {
  resetForm!: FormGroup;
  isResetSuccess = false;
  isLoading = false;
  countdown = 8;
  countdownInterval: any;

  // Validation checklist states
  hasMinLength = false;
  hasNumber = false;
  hasSpecial = false;
  hasUppercase = false;

  constructor(
    private fb: FormBuilder,
    private router: Router,
    private claimService: ClaimService
  ) {}

  ngOnInit() {
    this.resetForm = this.fb.group({
      newPassword: ['', [Validators.required]],
      confirmPassword: ['', [Validators.required]]
    }, { validator: this.passwordMatchValidator });

    // Watch password changes to check validation rules in real-time
    this.resetForm.get('newPassword')?.valueChanges.subscribe(val => {
      this.checkPasswordRules(val || '');
    });
  }

  ngOnDestroy() {
    if (this.countdownInterval) {
      clearInterval(this.countdownInterval);
    }
  }

  passwordMatchValidator(g: FormGroup) {
    const password = g.get('newPassword')?.value;
    const confirmPassword = g.get('confirmPassword')?.value;
    return password === confirmPassword ? null : { mismatch: true };
  }

  checkPasswordRules(pass: string) {
    this.hasMinLength = pass.length >= 8;
    this.hasNumber = /\d/.test(pass);
    this.hasSpecial = /[!@#$%^&*(),.?":{}|<>]/.test(pass);
    this.hasUppercase = /[A-Z]/.test(pass);
  }

  // Helper check for overall rules
  allRulesPassed(): boolean {
    return this.hasMinLength && this.hasNumber && this.hasSpecial && this.hasUppercase;
  }

  onSubmit() {
    if (this.resetForm.invalid || !this.allRulesPassed()) return;

    this.isLoading = true;
    const email = this.claimService.resetEmail || '';
    const newPassword = this.resetForm.value.newPassword;

    this.claimService.resetPassword(email, newPassword).subscribe({
      next: () => {
        this.isLoading = false;
        this.isResetSuccess = true;
        
        // Start redirect countdown
        this.countdown = 8;
        this.countdownInterval = setInterval(() => {
          this.countdown--;
          if (this.countdown <= 0) {
            clearInterval(this.countdownInterval);
            this.router.navigate(['/login']);
          }
        }, 1000);
      },
      error: () => {
        this.isLoading = false;
      }
    });
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }
}
