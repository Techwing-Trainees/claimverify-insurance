import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

import { LandingComponent } from './pages/landing/landing.component';
import { CustomerLoginComponent } from './pages/customer-login/customer-login.component';
import { CustomerRegisterComponent } from './pages/customer-register/customer-register.component';
import { CustomerForgotPasswordComponent } from './pages/customer-forgot-password/customer-forgot-password.component';
import { CustomerResetPasswordComponent } from './pages/customer-reset-password/customer-reset-password.component';
import { CustomerDashboardComponent } from './pages/customer-dashboard/customer-dashboard.component';
import { SubmitClaimComponent } from './pages/submit-claim/submit-claim.component';
import { AdjusterLoginComponent } from './pages/adjuster-login/adjuster-login.component';
import { AdjusterRegisterComponent } from './pages/adjuster-register/adjuster-register.component';
import { AdjusterDashboardComponent } from './pages/adjuster-dashboard/adjuster-dashboard.component';
import { AdjusterClaimDetailComponent } from './pages/adjuster-claim-detail/adjuster-claim-detail.component';

const routes: Routes = [
  { path: '', component: LandingComponent },
  { path: 'login', component: CustomerLoginComponent },
  { path: 'register', component: CustomerRegisterComponent },
  { path: 'forgot-password', component: CustomerForgotPasswordComponent },
  { path: 'reset-password', component: CustomerResetPasswordComponent },
  { path: 'dashboard', component: CustomerDashboardComponent },
  { path: 'submit-claim', component: SubmitClaimComponent },
  { path: 'adjuster/login', component: AdjusterLoginComponent },
  { path: 'adjuster/register', component: AdjusterRegisterComponent },
  { path: 'adjuster/dashboard', component: AdjusterDashboardComponent },
  { path: 'adjuster/claim/:id', component: AdjusterClaimDetailComponent },
  { path: '**', redirectTo: '' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }
