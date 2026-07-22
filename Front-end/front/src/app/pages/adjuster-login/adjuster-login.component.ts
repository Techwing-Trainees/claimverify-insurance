import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { ClaimService } from '../../services/claim.service';

@Component({
  selector: 'app-adjuster-login',
  templateUrl: './adjuster-login.component.html',
  styleUrls: ['./adjuster-login.component.css']
})
export class AdjusterLoginComponent implements OnInit {
  loginForm!: FormGroup;
  showPassword = false;
  isLoading = false;
  errorMessage: string | null = null;
  successMessage: string | null = null;

  constructor(
    private fb: FormBuilder,
    private claimService: ClaimService,
    private router: Router,
    private route: ActivatedRoute
  ) {}

  ngOnInit() {
    const prefillEmail = this.route.snapshot.queryParams['registeredEmail'] || '';
    if (prefillEmail) {
      this.successMessage = 'Adjuster account registered successfully! Please enter your password to log in.';
    }

    this.loginForm = this.fb.group({
      emailOrId: [prefillEmail, [Validators.required]],
      password: ['', [Validators.required]],
      trustedWorkstation: [false]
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

    const { emailOrId, password } = this.loginForm.value;
    this.claimService.adjusterLogin(emailOrId, password).subscribe({
      next: (user) => {
        this.isLoading = false;
        this.router.navigate(['/adjuster/dashboard']);
      },
      error: (err) => {
        this.isLoading = false;
        this.errorMessage = err?.error?.message || 'Invalid Email, Employee ID, or Password. Please check your credentials.';
      }
    });
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }
}
