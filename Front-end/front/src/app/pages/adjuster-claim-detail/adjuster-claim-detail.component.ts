import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ClaimService, Claim } from '../../services/claim.service';
import { DocumentDownloadService } from '../../services/document-download.service';

@Component({
  selector: 'app-adjuster-claim-detail',
  templateUrl: './adjuster-claim-detail.component.html',
  styleUrls: ['./adjuster-claim-detail.component.css']
})
export class AdjusterClaimDetailComponent implements OnInit {
  claim: Claim | null = null;
  currentAdjuster: any = null;
  isActionLoading = false;
  actionResult: { type: 'success' | 'danger'; message: string } | null = null;
  noteInput = '';

  // Adjuster Chat reply state
  adjusterChatInput = '';
  isSendingAdjusterChat = false;

  // SVG ring gauge computed values
  riskCircumference = 2 * Math.PI * 52; // radius=52

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private claimService: ClaimService,
    private downloadService: DocumentDownloadService
  ) {}

  ngOnInit() {
    this.claimService.getCurrentAdjuster().subscribe(adj => {
      if (adj) {
        this.currentAdjuster = adj;
      }
    });

    const claimId = this.route.snapshot.paramMap.get('id');
    if (!claimId) {
      this.router.navigate(['/adjuster/dashboard']);
      return;
    }

    this.claimService.getClaims().subscribe(claims => {
      const found = claims.find(c => c.id === claimId);
      if (!found) {
        this.router.navigate(['/adjuster/dashboard']);
      } else {
        this.claim = found;
        this.claimService.getFilesByClaimId(this.claim.id).subscribe({
          next: (files) => {
            (this.claim as any).s3Files = files;
          },
          error: (err) => console.error('Error fetching S3 files:', err)
        });
      }
    });
  }

  getAdjusterName(): string {
    return this.currentAdjuster?.name || 'Adjuster';
  }

  getRiskStrokeDashoffset(): number {
    if (!this.claim) return this.riskCircumference;
    const progress = this.claim.riskScore / 100;
    return this.riskCircumference - (progress * this.riskCircumference);
  }

  getRiskColor(): string {
    if (!this.claim) return '#94a3b8';
    if (this.claim.riskScore >= 70) return '#ef4444';
    if (this.claim.riskScore >= 35) return '#f59e0b';
    return '#10b981';
  }

  getRiskLevelClass(): string {
    if (!this.claim) return '';
    if (this.claim.riskScore >= 70) return 'risk-high';
    if (this.claim.riskScore >= 35) return 'risk-medium';
    return 'risk-low';
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'Approved': case 'Payout Scheduled': return 'badge-approved';
      case 'Flagged': return 'badge-flagged';
      case 'Denied': return 'badge-denied';
      default: return 'badge-pending';
    }
  }

  approveClaim() {
    if (!this.claim || this.isActionLoading) return;
    this.isActionLoading = true;
    const adjName = this.getAdjusterName();

    this.claimService.updateClaimStatus(
      this.claim!.id,
      'Approved',
      undefined,
      `Claim approved by ${adjName}. Manual adjuster review confirmed: evidence consistent, statements verified.`,
      adjName
    ).subscribe({
      next: () => {
        this.actionResult = { type: 'success', message: `Claim ${this.claim!.id} has been approved. Payout processing will begin within 24 hours.` };
        this.isActionLoading = false;
      },
      error: () => {
        this.isActionLoading = false;
      }
    });
  }

  schedulePayout() {
    if (!this.claim || this.isActionLoading) return;
    this.isActionLoading = true;
    const adjName = this.getAdjusterName();

    this.claimService.updateClaimStatus(
      this.claim!.id,
      'Payout Scheduled',
      'Scheduled',
      `Payout scheduled by ${adjName}. ACH Transfer initiated.`,
      adjName
    ).subscribe({
      next: () => {
        this.actionResult = { type: 'success', message: `Payout for ${this.claim!.id} has been scheduled. ACH transfer will complete within 2 business days.` };
        this.isActionLoading = false;
      },
      error: () => {
        this.isActionLoading = false;
      }
    });
  }

  denyClaim() {
    if (!this.claim || this.isActionLoading) return;
    this.isActionLoading = true;
    const adjName = this.getAdjusterName();

    const note = this.noteInput.trim() || `Claim denied after manual adjuster review by ${adjName}. Evidence inconsistencies detected.`;

    this.claimService.updateClaimStatus(this.claim!.id, 'Denied', undefined, note, adjName).subscribe({
      next: () => {
        this.actionResult = { type: 'danger', message: `Claim ${this.claim!.id} has been denied. The policyholder will be notified.` };
        this.isActionLoading = false;
      },
      error: () => {
        this.isActionLoading = false;
      }
    });
  }

  requestMoreInfo() {
    if (!this.claim || this.isActionLoading) return;
    this.isActionLoading = true;
    const adjName = this.getAdjusterName();

    this.claimService.updateClaimStatus(
      this.claim!.id,
      'Under Review',
      undefined,
      `Additional information requested by ${adjName}. Policyholder has been notified to submit supplemental documents.`,
      adjName
    ).subscribe({
      next: () => {
        this.actionResult = { type: 'success', message: `Additional information has been requested from the policyholder for claim ${this.claim!.id}.` };
        this.isActionLoading = false;
      },
      error: () => {
        this.isActionLoading = false;
      }
    });
  }

  flagClaim() {
    if (!this.claim || this.isActionLoading) return;
    this.isActionLoading = true;
    const adjName = this.getAdjusterName();

    this.claimService.updateClaimStatus(
      this.claim!.id,
      'Flagged',
      undefined,
      `Claim escalated and flagged for senior review by ${adjName}.`,
      adjName
    ).subscribe({
      next: () => {
        this.actionResult = { type: 'danger', message: `Claim ${this.claim!.id} has been flagged and escalated for senior adjuster review.` };
        this.isActionLoading = false;
      },
      error: () => {
        this.isActionLoading = false;
      }
    });
  }

  backToDashboard() {
    this.router.navigate(['/adjuster/dashboard']);
  }

  downloadDocument(doc: { name: string; size?: string; url?: string; fileUrl?: string }) {
    if (!this.claim) return;
    this.downloadService.downloadDocument(doc, this.claim);
  }

  previewDocument(doc: { name: string; size?: string; url?: string; fileUrl?: string }) {
    if (!this.claim) return;
    this.downloadService.previewDocument(doc, this.claim);
  }

  downloadClaimReportPdf() {
    if (!this.claim) return;
    this.downloadService.downloadClaimReportPdf(this.claim);
  }

  downloadClaimReportCsv() {
    if (!this.claim) return;
    this.downloadService.downloadClaimReportCsv(this.claim);
  }

  sendAdjusterReply() {
    if (!this.claim || !this.adjusterChatInput.trim() || this.isSendingAdjusterChat) return;

    const text = this.adjusterChatInput.trim();
    this.adjusterChatInput = '';
    this.isSendingAdjusterChat = true;

    const replyMsg = {
      sender: 'adjuster' as const,
      senderName: this.getAdjusterName(),
      text: text
    };

    this.claimService.sendChatMessage(this.claim.id, replyMsg).subscribe({
      next: (updatedClaim) => {
        this.claim = updatedClaim;
        this.isSendingAdjusterChat = false;
      },
      error: () => {
        this.isSendingAdjusterChat = false;
      }
    });
  }
}
