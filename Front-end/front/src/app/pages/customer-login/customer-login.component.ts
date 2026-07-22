import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ClaimService } from '../../services/claim.service';

@Component({
  selector: 'app-customer-login',
  templateUrl: './customer-login.component.html',
  styleUrls: ['./customer-login.component.css']
})
export class CustomerLoginComponent implements OnInit {
  loginForm!: FormGroup;
  showPassword = false;
  errorMessage: string | null = null;
  successMessage: string | null = null;
  isLoading = false;

  constructor(
    private fb: FormBuilder,
    private claimService: ClaimService,
    private router: Router,
    private route: ActivatedRoute
  ) { }

  ngOnInit() {
    const prefillEmail = this.route.snapshot.queryParams['registeredEmail'] || '';
    if (prefillEmail) {
      this.successMessage = 'Account registered successfully! Please enter your password to log in.';
    }

    this.loginForm = this.fb.group({
      email: [prefillEmail, [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
      rememberMe: [true]
    });
  }

  togglePassword() {
    this.showPassword = !this.showPassword;
  }

  onSubmit() {
    if (this.loginForm.invalid) return;

    this.isLoading = true;
    this.errorMessage = null;
    this.successMessage = null;

    const { email, password } = this.loginForm.value;
    this.claimService.customerLogin(email, password).subscribe({
      next: (user) => {
        this.isLoading = false;
        this.router.navigate(['/dashboard']);
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err?.error?.message || 'Invalid email or password. Please check your credentials or register a new account.';
      }
    });
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }
}
