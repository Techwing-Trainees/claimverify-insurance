import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { HttpClientModule } from '@angular/common/http';

import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';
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

@NgModule({
  declarations: [
    AppComponent,
    LandingComponent,
    CustomerLoginComponent,
    CustomerRegisterComponent,
    CustomerForgotPasswordComponent,
    CustomerResetPasswordComponent,
    CustomerDashboardComponent,
    SubmitClaimComponent,
    AdjusterLoginComponent,
    AdjusterRegisterComponent,
    AdjusterDashboardComponent,
    AdjusterClaimDetailComponent
  ],
  imports: [
    BrowserModule,
    AppRoutingModule,
    FormsModule,
    ReactiveFormsModule,
    HttpClientModule
  ],
  providers: [],
  bootstrap: [AppComponent]
})
export class AppModule { }
