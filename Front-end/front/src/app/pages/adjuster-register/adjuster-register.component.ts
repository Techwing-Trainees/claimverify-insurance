import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ClaimService } from '../../services/claim.service';

@Component({
  selector: 'app-adjuster-register',
  templateUrl: './adjuster-register.component.html',
  styleUrls: ['./adjuster-register.component.css']
})
export class AdjusterRegisterComponent implements OnInit {
  registerForm!: FormGroup;
  isLoading = false;
  errorMessage: string | null = null;
  successMessage: string | null = null;
  showPassword = false;
  showConfirmPassword = false;

  constructor(
    private fb: FormBuilder,
    private router: Router,
    private claimService: ClaimService
  ) {}

  ngOnInit() {
    this.registerForm = this.fb.group({
      fullName: ['', [Validators.required]],
      email: ['', [Validators.required, Validators.email]],
      employeeId: ['', [Validators.required]],
      licenseNumber: [''],
      password: ['', [Validators.required, Validators.minLength(6)]],
      confirmPassword: ['', [Validators.required]],
      department: ['Senior Adjuster', [Validators.required]],
      reason: ['']
    }, { validator: this.passwordMatchValidator });
  }

  passwordMatchValidator(g: FormGroup) {
    const password = g.get('password')?.value;
    const confirmPassword = g.get('confirmPassword')?.value;
    return password === confirmPassword ? null : { mismatch: true };
  }

  toggleShowPassword() {
    this.showPassword = !this.showPassword;
  }

  toggleShowConfirmPassword() {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  generateEmployeeId() {
    const randomCode = Math.floor(1000 + Math.random() * 9000);
    this.registerForm.patchValue({ employeeId: `AT-${randomCode}` });
  }

  onSubmit() {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      return;
    }

    this.isLoading = true;
    this.errorMessage = null;
    this.successMessage = null;
    const { fullName, email, employeeId, password, department } = this.registerForm.value;

    this.claimService.adjusterRegister(fullName, email, employeeId, password, department).subscribe({
      next: () => {
        this.isLoading = false;
        this.successMessage = 'Adjuster Account registered successfully! Redirecting to login portal...';
        setTimeout(() => {
          this.router.navigate(['/adjuster/login'], { queryParams: { registeredEmail: email } });
        }, 1500);
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err?.error?.message || 'Registration failed. Email or Employee ID may already be in use.';
      }
    });
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }
}
