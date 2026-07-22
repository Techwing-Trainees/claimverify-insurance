import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ClaimService, Claim } from '../../services/claim.service';
import { DocumentDownloadService } from '../../services/document-download.service';

@Component({
  selector: 'app-submit-claim',
  templateUrl: './submit-claim.component.html',
  styleUrls: ['./submit-claim.component.css']
})
export class SubmitClaimComponent implements OnInit {
  currentStep = 1;
  isLoading = false;
  isCopied = false;
  
  // Forms for wizard
  policyForm!: FormGroup;
  statementForm!: FormGroup;
  
  // Provider Selection (Real-World Insurance Companies)
  providers = [
    { name: 'State Farm', selected: false },
    { name: 'GEICO', selected: false },
    { name: 'Progressive', selected: false },
    { name: 'Allstate', selected: false },
    { name: 'Liberty Mutual', selected: false },
    { name: 'Farmers', selected: false },
    { name: 'Nationwide', selected: false },
    { name: 'Travelers', selected: false },
    { name: 'USAA', selected: false },
    { name: 'Chubb', selected: false },
    { name: 'American Family', selected: false },
    { name: 'Erie Insurance', selected: false }
  ];
  selectedProvider: string | null = null;
  providerSearch = '';

  // File Upload State
  uploadedFiles: { name: string; size: string; content?: string; rawFile?: File }[] = [];

  // Submission Results
  newClaim: Claim | null = null;

  constructor(
    private fb: FormBuilder,
    private claimService: ClaimService,
    private downloadService: DocumentDownloadService,
    private router: Router
  ) {}

  currentUser: any = null;

  ngOnInit() {
    this.claimService.getCurrentCustomer().subscribe(user => {
      if (!user) {
        this.router.navigate(['/login']);
      } else {
        this.currentUser = user;
        if (user.policyNumber) {
          this.policyForm.patchValue({ policyNumber: user.policyNumber });
        }
        if (user.provider) {
          this.selectProvider(user.provider);
        }
      }
    });

    this.policyForm = this.fb.group({
      policyNumber: ['', [Validators.required]],
      incidentDate: ['', [Validators.required]],
      incidentLocation: ['', [Validators.required]]
    });

    this.statementForm = this.fb.group({
      statement: ['', [Validators.required, Validators.minLength(20)]]
    });
  }

  // Search Filter for Providers
  getFilteredProviders() {
    return this.providers.filter(p => 
      p.name.toLowerCase().includes(this.providerSearch.toLowerCase())
    );
  }

  selectProvider(providerName: string) {
    this.providers.forEach(p => p.selected = (p.name === providerName));
    this.selectedProvider = providerName;
  }

  useCurrentLocation() {
    this.policyForm.patchValue({
      incidentLocation: '12th St & Market St, San Francisco, CA'
    });
  }

  // Device File Upload Handlers
  onFileSelected(event: any) {
    const files = event.target.files;
    if (files) {
      this.handleFileEntries(files);
    }
  }

  onDragOver(event: DragEvent) {
    event.preventDefault();
    event.stopPropagation();
  }

  onDrop(event: DragEvent) {
    event.preventDefault();
    event.stopPropagation();
    const files = event.dataTransfer?.files;
    if (files) {
      this.handleFileEntries(files);
    }
  }

  private handleFileEntries(files: FileList) {
    for (let i = 0; i < files.length; i++) {
      const file = files[i];
      const sizeMB = (file.size / (1024 * 1024)).toFixed(1);
      const fileEntry: { name: string; size: string; content?: string; dataUrl?: string; url?: string; rawFile?: File } = {
        name: file.name,
        size: `${sizeMB} MB`,
        rawFile: file
      };

      const dataReader = new FileReader();
      dataReader.onload = (e: any) => {
        const dataUrl = e.target?.result as string;
        if (dataUrl) {
          fileEntry.dataUrl = dataUrl;
          fileEntry.url = dataUrl;
        }
      };
      dataReader.readAsDataURL(file);

      if (file.type.startsWith('text/') || 
          file.name.endsWith('.txt') || 
          file.name.endsWith('.csv') || 
          file.name.endsWith('.json') || 
          file.name.endsWith('.log')) {
        const textReader = new FileReader();
        textReader.onload = (e: any) => {
          const text = e.target?.result as string;
          if (text) {
            fileEntry.content = text.length > 3000 ? text.substring(0, 3000) + '\n[Content truncated]' : text;
          }
        };
        textReader.readAsText(file);
      }

      this.uploadedFiles.push(fileEntry);
    }
  }

  removeFile(index: number) {
    this.uploadedFiles.splice(index, 1);
  }

  // Generate and trigger download of dynamic claim summary PDF Report
  downloadClaimSummary() {
    if (!this.newClaim) return;
    this.downloadService.downloadClaimReportPdf(this.newClaim);
  }

  downloadClaimSummaryCsv() {
    if (!this.newClaim) return;
    this.downloadService.downloadClaimReportCsv(this.newClaim);
  }

  // Stepper controls
  nextStep() {
    if (this.currentStep === 1 && this.policyForm.invalid) {
      this.policyForm.markAllAsTouched();
      return;
    }
    if (this.currentStep === 2 && !this.selectedProvider) {
      return; // Must select provider
    }
    if (this.currentStep === 3 && this.statementForm.invalid) {
      this.statementForm.markAllAsTouched();
      return;
    }

    if (this.currentStep < 5) {
      this.currentStep++;
    }
  }

  prevStep() {
    if (this.currentStep > 1) {
      this.currentStep--;
    }
  }

  submitClaim() {
    this.isLoading = true;

    // Build claim request object
    const claimPayload = {
      policyNumber: this.policyForm.value.policyNumber,
      incidentDate: this.policyForm.value.incidentDate,
      incidentLocation: this.policyForm.value.incidentLocation,
      insuranceProvider: this.selectedProvider || 'Unknown',
      statement: this.statementForm.value.statement,
      files: this.uploadedFiles.length > 0 ? this.uploadedFiles : [
        { name: 'car_damage_front.jpg', size: '2.4 MB' },
        { name: 'police_report.pdf', size: '1.1 MB' }
      ]
    };

    this.claimService.submitClaim(claimPayload).subscribe({
      next: (claim) => {
        this.newClaim = claim;
        
        // Upload each file to S3
        if (this.uploadedFiles.length > 0) {
          let uploadsCompleted = 0;
          for (const fileEntry of this.uploadedFiles) {
            if (fileEntry.rawFile) {
              this.claimService.uploadFile(claim.id, fileEntry.rawFile).subscribe({
                next: (res) => {
                  uploadsCompleted++;
                  if (uploadsCompleted === this.uploadedFiles.length) {
                    this.isLoading = false;
                    this.currentStep = 5;
                  }
                },
                error: (err) => {
                  console.error('File upload error', err);
                  uploadsCompleted++;
                  if (uploadsCompleted === this.uploadedFiles.length) {
                    this.isLoading = false;
                    this.currentStep = 5;
                  }
                }
              });
            } else {
              uploadsCompleted++;
              if (uploadsCompleted === this.uploadedFiles.length) {
                this.isLoading = false;
                this.currentStep = 5;
              }
            }
          }
        } else {
          this.isLoading = false;
          this.currentStep = 5;
        }
      },
      error: (err) => {
        console.error('Submit claim error:', err);
        this.isLoading = false;
        this.currentStep = 5;
      }
    });
  }

  copyClaimId() {
    if (this.newClaim) {
      navigator.clipboard.writeText(this.newClaim.id);
      this.isCopied = true;
      setTimeout(() => this.isCopied = false, 2000);
    }
  }

  trackClaimStatus() {
    // Navigate to dashboard and select new claim
    this.router.navigate(['/dashboard']);
  }

  navigateTo(path: string) {
    this.router.navigate([path]);
  }
}
