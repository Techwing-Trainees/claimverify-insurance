import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { ClaimService, Claim } from '../../services/claim.service';

@Component({
  selector: 'app-adjuster-dashboard',
  templateUrl: './adjuster-dashboard.component.html',
  styleUrls: ['./adjuster-dashboard.component.css']
})
export class AdjusterDashboardComponent implements OnInit {
  claims: Claim[] = [];
  filteredClaims: Claim[] = [];
  currentAdjuster: any = null;
  
  // Search and Filter State
  searchQuery = '';
  activeTab: 'all' | 'pending' | 'approved' | 'denied' = 'all';

  // Dynamic Metrics
  totalCount = 0;
  pendingCount = 0;
  approvedCount = 0;
  flaggedCount = 0;

  // Real date display
  todayDateFormatted = '';

  // Dynamic Chart Days
  chartDays: { day: string; height: number; isToday: boolean }[] = [];

  constructor(
    private claimService: ClaimService,
    private router: Router
  ) {}

  ngOnInit() {
    this.setTodayDate();
    this.setChartDays();
    this.claimService.getCurrentAdjuster().subscribe(user => {
      if (!user) {
        this.router.navigate(['/adjuster/login']);
      } else {
        this.currentAdjuster = user;
        this.loadClaims();
      }
    });
  }

  setTodayDate() {
    const options: Intl.DateTimeFormatOptions = { month: 'short', day: 'numeric' };
    const formatted = new Date().toLocaleDateString('en-US', options);
    this.todayDateFormatted = `Today, ${formatted}`;
  }

  setChartDays() {
    const dayNames = ['SUN', 'MON', 'TUE', 'WED', 'THU', 'FRI', 'SAT'];
    const now = new Date();
    const heights = [30, 45, 90, 50, 55, 75, 40];
    const list = [];

    for (let i = 6; i >= 0; i--) {
      const d = new Date();
      d.setDate(now.getDate() - i);
      const dayStr = dayNames[d.getDay()];
      const isToday = (i === 0);
      list.push({
        day: isToday ? `${dayStr} (NOW)` : dayStr,
        height: heights[6 - i],
        isToday
      });
    }
    this.chartDays = list;
  }

  getInitials(name?: string): string {
    if (!name) return 'AD';
    const parts = name.trim().split(' ');
    return parts.map(p => p[0]).join('').toUpperCase().substring(0, 2);
  }

  loadClaims() {
    this.claimService.getClaims().subscribe(allClaims => {
      this.claims = allClaims;
      this.calculateMetrics();
      this.applyFilters();
    });
  }

  calculateMetrics() {
    this.totalCount = 124; // Static offset + dynamic
    
    // Dynamic counts from active mock DB
    const activeClaims = this.claims;
    this.pendingCount = activeClaims.filter(c => c.status === 'Under Review' || c.status === 'Submitted').length;
    this.approvedCount = activeClaims.filter(c => c.status === 'Approved' || c.status === 'Payout Scheduled').length;
    this.flaggedCount = activeClaims.filter(c => c.status === 'Flagged').length;
  }

  applyFilters() {
    let result = [...this.claims];

    // Filter by tab
    if (this.activeTab === 'pending') {
      result = result.filter(c => c.status === 'Submitted' || c.status === 'Under Review' || c.status === 'Flagged');
    } else if (this.activeTab === 'approved') {
      result = result.filter(c => c.status === 'Approved' || c.status === 'Payout Scheduled');
    } else if (this.activeTab === 'denied') {
      result = result.filter(c => c.status === 'Denied');
    }

    // Filter by search query
    if (this.searchQuery.trim() !== '') {
      const q = this.searchQuery.toLowerCase();
      result = result.filter(c => 
        c.id.toLowerCase().includes(q) ||
        c.policyholder.toLowerCase().includes(q) ||
        c.policyNumber.toLowerCase().includes(q) ||
        c.type.toLowerCase().includes(q)
      );
    }

    this.filteredClaims = result;
  }

  selectTab(tab: 'all' | 'pending' | 'approved' | 'denied') {
    this.activeTab = tab;
    this.applyFilters();
  }

  onSearch() {
    this.applyFilters();
  }

  investigateClaim(claimId: string) {
    this.router.navigate(['/adjuster/claim', claimId]);
  }

  getRiskClass(score: number): string {
    if (score >= 70) return 'risk-high';
    if (score >= 35) return 'risk-medium';
    return 'risk-low';
  }

  getStatusClass(status: string): string {
    switch (status) {
      case 'Approved':
      case 'Payout Scheduled':
        return 'status-approved';
      case 'Flagged': return 'status-flagged';
      case 'Denied': return 'status-denied';
      default: return 'status-pending';
    }
  }

  logout() {
    this.claimService.adjusterLogout();
    this.router.navigate(['/adjuster/login']);
  }

  exportReport() {
    const header = 'Claim ID,Policyholder,Policy Number,Date Submitted,Type,Status,Risk Level,Risk Score,Provider';
    const rows = this.filteredClaims.map(c =>
      [
        c.id,
        `"${c.policyholder}"`,
        c.policyNumber,
        c.dateSubmitted,
        `"${c.type}"`,
        c.status,
        c.riskLevel,
        c.riskScore,
        `"${c.insuranceProvider || 'N/A'}"`
      ].join(',')
    );
    const csvContent = [header, ...rows].join('\n');
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' });
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ClaimVerify_Report_${new Date().toISOString().slice(0, 10)}.csv`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(url);
  }
}
