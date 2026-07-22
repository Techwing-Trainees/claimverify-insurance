import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { ClaimService, Claim } from '../../services/claim.service';
import { DocumentDownloadService } from '../../services/document-download.service';

@Component({
  selector: 'app-customer-dashboard',
  templateUrl: './customer-dashboard.component.html',
  styleUrls: ['./customer-dashboard.component.css']
})
export class CustomerDashboardComponent implements OnInit {
  claims: Claim[] = [];
  filteredClaims: Claim[] = [];
  selectedClaim: Claim | null = null;
  currentUser: any = null;
  userInitials = 'MS';

  // Live Chat Drawer state
  isChatOpen = false;
  chatInput = '';
  isSendingChat = false;

  constructor(
    private claimService: ClaimService,
    private downloadService: DocumentDownloadService,
    private router: Router
  ) {}

  ngOnInit() {
    // Check if logged in, otherwise redirect
    this.claimService.getCurrentCustomer().subscribe(user => {
      if (!user) {
        this.router.navigate(['/login']);
      } else {
        this.currentUser = user;
        this.getInitials(user.name);
        this.loadClaims();
      }
    });
  }

  loadClaims() {
    this.claimService.getClaims().subscribe(allClaims => {
      if (this.currentUser) {
        // Filter claims for current policyholder
        const userEmail = (this.currentUser.email || '').toLowerCase();
        this.claims = allClaims.filter(c => (c.policyholderEmail || '').toLowerCase() === userEmail);
        
        // Default select first claim
        if (this.claims.length > 0) {
          // Keep same claim selected if it still exists
          const currentSelectedId = this.selectedClaim?.id;
          const found = this.claims.find(c => c.id === currentSelectedId);
          const claimToSelect = found || this.claims[0];
          if (claimToSelect) {
            this.selectClaim(claimToSelect);
          }
        } else {
          this.selectedClaim = null;
        }
      }
    });
  }

  getInitials(name: string) {
    if (!name) return;
    const parts = name.split(' ');
    this.userInitials = parts.map(p => p[0]).join('').toUpperCase().substring(0, 2);
  }

  selectClaim(claim: Claim) {
    this.selectedClaim = claim;
    this.claimService.getFilesByClaimId(claim.id).subscribe({
      next: (files) => {
        (this.selectedClaim as any).s3Files = files;
      },
      error: (err) => console.error('Error fetching S3 files:', err)
    });
  }

  getStepClass(stepNumber: number, claim: Claim): string {
    const status = claim.status;
    
    // Status to step mapping:
    // Submitted = 1
    // Under Review = 2
    // Risk Assessment / Flagged = 3
    // Approved = 4
    // Payout Scheduled = 5
    // Denied = special case

    let currentStep = 1;
    if (status === 'Under Review') currentStep = 2;
    else if (status === 'Flagged' || status === 'Risk Assessment') currentStep = 3;
    else if (status === 'Approved') currentStep = 4;
    else if (status === 'Payout Scheduled') currentStep = 5;
    else if (status === 'Denied') currentStep = 4; // Denied shows block at step 4

    if (stepNumber < currentStep) return 'completed';
    if (stepNumber === currentStep) {
      if (status === 'Denied') return 'denied';
      if (status === 'Flagged') return 'flagged';
      return 'active';
    }
    return 'pending';
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'Approved': return 'badge-success';
      case 'Payout Scheduled': return 'badge-info';
      case 'Under Review': return 'badge-warning';
      case 'Flagged': return 'badge-danger';
      case 'Denied': return 'badge-danger-outline';
      default: return 'badge-muted';
    }
  }

  logout() {
    this.claimService.customerLogout();
    this.router.navigate(['/login']);
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }

  downloadDocument(doc: { name: string; size?: string; url?: string; fileUrl?: string }, claim: any) {
    this.downloadService.downloadDocument(doc, claim);
  }

  previewDocument(doc: { name: string; size?: string; url?: string; fileUrl?: string }, claim: any) {
    this.downloadService.previewDocument(doc, claim);
  }

  downloadClaimReport(claim: any) {
    if (!claim) return;
    this.downloadService.downloadClaimReportPdf(claim);
  }

  downloadClaimReportCsv(claim: any) {
    if (!claim) return;
    this.downloadService.downloadClaimReportCsv(claim);
  }

  // Live Chat Drawer Handlers
  toggleChat() {
    this.isChatOpen = !this.isChatOpen;
  }

  sendChatMessage() {
    if (!this.selectedClaim || !this.chatInput.trim() || this.isSendingChat) return;

    const text = this.chatInput.trim();
    this.chatInput = '';
    this.isSendingChat = true;

    const customerMsg = {
      sender: 'customer' as const,
      senderName: this.currentUser?.name || 'Policyholder',
      text: text
    };

    this.claimService.sendChatMessage(this.selectedClaim.id, customerMsg).subscribe({
      next: (updatedClaim) => {
        this.selectedClaim = updatedClaim;
        this.isSendingChat = false;

        // Simulate automated adjuster acknowledgement if needed
        setTimeout(() => {
          if (this.selectedClaim && (!this.selectedClaim.messages || this.selectedClaim.messages.length <= 1)) {
            const autoAck = {
              sender: 'adjuster' as const,
              senderName: this.selectedClaim.adjusterName || 'Claim Adjuster',
              text: `Hello ${this.currentUser?.name || 'Policyholder'}, thank you for contacting me regarding Claim ${this.selectedClaim.id}. I have received your message and will review your file details.`
            };
            this.claimService.sendChatMessage(this.selectedClaim.id, autoAck).subscribe(c => {
              this.selectedClaim = c;
            });
          }
        }, 1500);
      },
      error: () => {
        this.isSendingChat = false;
      }
    });
  }
}
