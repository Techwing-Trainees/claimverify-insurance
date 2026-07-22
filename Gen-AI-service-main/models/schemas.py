"""
ClaimVerify - Pydantic Data Models
===================================
All data models used across the Gen AI pipeline.
"""

from enum import Enum
from typing import Dict, List, Optional
from pydantic import BaseModel, Field


# ── Enums ──────────────────────────────────────────────────────────────────────

class ClaimStatus(str, Enum):
    SUBMITTED = "SUBMITTED"
    PROCESSING = "PROCESSING"
    ANALYZED = "ANALYZED"
    APPROVED = "APPROVED"
    REJECTED = "REJECTED"
    MANUAL_REVIEW = "MANUAL_REVIEW"


class DecisionType(str, Enum):
    APPROVED = "APPROVED"
    REJECTED = "REJECTED"
    MANUAL_REVIEW = "MANUAL_REVIEW"


class PipelineStage(str, Enum):
    DOCUMENT_PROCESSING = "DOCUMENT_PROCESSING"
    LIABILITY_ANALYSIS = "LIABILITY_ANALYSIS"
    RISK_SCORING = "RISK_SCORING"
    COMPLETED = "COMPLETED"
    FAILED = "FAILED"


# ── Claim Submission Models ────────────────────────────────────────────────────

class PolicyHolder(BaseModel):
    name: str
    policy_id: str
    email: str = ""
    phone: str = ""


class OtherParty(BaseModel):
    name: str = ""
    insurance: str = ""
    admitted_fault: bool = False


class ClaimSubmission(BaseModel):
    """Input model: What the policyholder submits."""
    policyholder: PolicyHolder
    accident_statement: str
    accident_date: str
    accident_location: str = ""
    damage_description: str = ""
    estimated_damage: float = 0.0
    injuries: str = ""
    police_report_number: str = ""
    witnesses: List[str] = Field(default_factory=list)
    other_party: Optional[OtherParty] = None
    document_filenames: List[str] = Field(default_factory=list)


# ── Document Processor Output ─────────────────────────────────────────────────

class ExtractedClaimData(BaseModel):
    """Structured data extracted from the accident statement by the Document Processor."""
    accident_date: str = ""
    accident_time: str = ""
    accident_location: str = ""
    parties_involved: List[str] = Field(default_factory=list)
    damage_items: List[str] = Field(default_factory=list)
    injury_details: List[str] = Field(default_factory=list)
    fault_indicators: List[str] = Field(default_factory=list)
    police_report_referenced: bool = False
    witness_count: int = 0
    estimated_total_claim: float = 0.0
    key_facts: List[str] = Field(default_factory=list)


class PolicyComplianceCheck(BaseModel):
    """Result of checking the claim against policy rules."""
    policy_id: str = ""
    policy_type: str = ""
    is_covered: bool = False
    applicable_coverage: List[str] = Field(default_factory=list)
    exclusions_triggered: List[str] = Field(default_factory=list)
    conditions_met: List[str] = Field(default_factory=list)
    conditions_not_met: List[str] = Field(default_factory=list)
    max_coverage_amount: float = 0.0
    deductible: float = 0.0
    compliance_notes: List[str] = Field(default_factory=list)


class DocumentProcessorResult(BaseModel):
    """Output from Stage 1: Document Processor (LangChain4j equivalent)."""
    extracted_data: ExtractedClaimData = Field(default_factory=ExtractedClaimData)
    policy_compliance: PolicyComplianceCheck = Field(default_factory=PolicyComplianceCheck)
    processing_notes: List[str] = Field(default_factory=list)
    confidence_score: float = 0.0  # 0.0 to 1.0


# ── Liability Analyzer Output ─────────────────────────────────────────────────

class FraudIndicator(BaseModel):
    """A single fraud indicator detected by the Liability Analyzer."""
    indicator_type: str = ""
    description: str = ""
    confidence: float = 0.0  # 0.0 to 1.0
    evidence: List[str] = Field(default_factory=list)


class LiabilityAssessment(BaseModel):
    """Output from Stage 2: Liability Analyzer (Nous Hermes equivalent)."""
    liability_percentage: float = 0.0  # 0-100%
    liability_party: str = ""  # Who is liable
    discrepancies: List[str] = Field(default_factory=list)
    fraud_indicators: List[FraudIndicator] = Field(default_factory=list)
    overall_fraud_score: float = 0.0  # 0.0 to 1.0
    policy_limitation_issues: List[str] = Field(default_factory=list)
    assessment_reasoning: str = ""
    confidence_score: float = 0.0  # 0.0 to 1.0


# ── Risk Scorer Output ────────────────────────────────────────────────────────

class PayoutRecommendation(BaseModel):
    """Payout recommendation from the Risk Scorer."""
    recommended_amount: float = 0.0
    deductible_applied: float = 0.0
    coverage_type: str = ""
    breakdown: Dict[str, float] = Field(default_factory=dict)
    notes: str = ""


class ApprovalNotification(BaseModel):
    """Auto-drafted approval/rejection notification."""
    subject: str = ""
    body: str = ""
    recipient_name: str = ""
    recipient_email: str = ""
    notification_type: str = ""  # "APPROVAL", "REJECTION", "REVIEW_REQUIRED"


class RiskScoreResult(BaseModel):
    """Output from Stage 3: Risk Scorer (OpenClaw equivalent)."""
    risk_score: int = 0  # 0-100
    decision: DecisionType = DecisionType.MANUAL_REVIEW
    decision_reasoning: str = ""
    risk_factors: List[str] = Field(default_factory=list)
    payout: PayoutRecommendation = Field(default_factory=PayoutRecommendation)
    notification: ApprovalNotification = Field(default_factory=ApprovalNotification)
    processing_time_seconds: float = 0.0


# ── Full Pipeline Result ──────────────────────────────────────────────────────

class PipelineResult(BaseModel):
    """Complete output from the full 3-stage Gen AI pipeline."""
    claim_id: str = ""
    status: ClaimStatus = ClaimStatus.SUBMITTED
    current_stage: PipelineStage = PipelineStage.DOCUMENT_PROCESSING
    document_processing: Optional[DocumentProcessorResult] = None
    liability_assessment: Optional[LiabilityAssessment] = None
    risk_score: Optional[RiskScoreResult] = None
    total_processing_time: float = 0.0
    error_message: str = ""
    created_at: str = ""
    completed_at: str = ""


