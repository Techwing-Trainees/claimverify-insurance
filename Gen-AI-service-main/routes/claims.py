"""
ClaimVerify - Claim Processing API Endpoints
==============================================
All GenAI pipeline API endpoints for insurance claim processing.
"""

import json
import os
import uuid
from datetime import datetime
from typing import Optional

from fastapi import APIRouter, HTTPException, Query
from pydantic import BaseModel, Field

from models.schemas import (
    ClaimSubmission,
    ClaimStatus,
    OtherParty,
    PolicyHolder,
    PipelineResult,
    DocumentProcessorResult,
    LiabilityAssessment,
    RiskScoreResult,
)
from ai_pipeline.pipeline_orchestrator import run_pipeline
from ai_pipeline.document_processor import process_document
from ai_pipeline.liability_analyzer import analyze_liability
from ai_pipeline.risk_scorer import score_risk
from config import get_config


router = APIRouter(prefix="/api/v1", tags=["Claims"])


# ── In-Memory Claim Store (replace with DB in production) ─────────────────────

_claims_store: dict[str, dict] = {}


# ── Request / Response Models ─────────────────────────────────────────────────

class ClaimRequest(BaseModel):
    """Request body for submitting a new insurance claim."""
    policyholder_name: str
    policy_id: str
    policyholder_email: str = ""
    policyholder_phone: str = ""
    accident_statement: str
    accident_date: str
    accident_location: str = ""
    damage_description: str = ""
    estimated_damage: float = 0.0
    injuries: str = ""
    police_report_number: str = ""
    witnesses: list[str] = Field(default_factory=list)
    other_party_name: str = ""
    other_party_insurance: str = ""
    other_party_admitted_fault: bool = False
    document_filenames: list[str] = Field(default_factory=list)


class ClaimResponse(BaseModel):
    """Response after submitting a claim."""
    claim_id: str
    status: str
    message: str


class PipelineResultResponse(BaseModel):
    """Full pipeline result response."""
    claim_id: str
    status: str
    current_stage: str
    document_processing: Optional[dict] = None
    liability_assessment: Optional[dict] = None
    risk_score: Optional[dict] = None
    total_processing_time: float = 0.0
    error_message: str = ""
    created_at: str = ""
    completed_at: str = ""


class HealthResponse(BaseModel):
    """Health check response."""
    status: str
    service: str
    version: str
    gemini_configured: bool
    model: str
    timestamp: str


class ConfigResponse(BaseModel):
    """Configuration info response."""
    model_name: str
    temperature: float
    gemini_configured: bool
    auto_approve_max_score: int
    manual_review_max_score: int
    max_auto_approve_amount: float
    fraud_flag_threshold: float


# ── Helper ────────────────────────────────────────────────────────────────────

def _build_submission(data: ClaimRequest) -> ClaimSubmission:
    """Convert a ClaimRequest into a ClaimSubmission model."""
    other_party = None
    if data.other_party_name:
        other_party = OtherParty(
            name=data.other_party_name,
            insurance=data.other_party_insurance,
            admitted_fault=data.other_party_admitted_fault,
        )

    return ClaimSubmission(
        policyholder=PolicyHolder(
            name=data.policyholder_name,
            policy_id=data.policy_id,
            email=data.policyholder_email,
            phone=data.policyholder_phone,
        ),
        accident_statement=data.accident_statement,
        accident_date=data.accident_date,
        accident_location=data.accident_location,
        damage_description=data.damage_description,
        estimated_damage=data.estimated_damage,
        injuries=data.injuries,
        police_report_number=data.police_report_number,
        witnesses=data.witnesses,
        other_party=other_party,
        document_filenames=data.document_filenames,
    )


# ── Endpoints ─────────────────────────────────────────────────────────────────

@router.get("/health", response_model=HealthResponse)
async def health_check():
    """Health check — verify the service is running and show config status."""
    config = get_config()
    return HealthResponse(
        status="healthy",
        service="ClaimVerify GenAI Pipeline",
        version="1.0.0",
        gemini_configured=bool(config.ai.gemini_api_key),
        model=config.ai.model_name,
        timestamp=datetime.now().isoformat(),
    )


@router.get("/config", response_model=ConfigResponse)
async def get_service_config():
    """Return the current pipeline configuration (non-sensitive)."""
    config = get_config()
    return ConfigResponse(
        model_name=config.ai.model_name,
        temperature=config.ai.temperature,
        gemini_configured=bool(config.ai.gemini_api_key),
        auto_approve_max_score=config.risk.auto_approve_max_score,
        manual_review_max_score=config.risk.manual_review_max_score,
        max_auto_approve_amount=config.risk.max_auto_approve_amount,
        fraud_flag_threshold=config.risk.fraud_flag_threshold,
    )


@router.post("/claims", response_model=PipelineResultResponse, status_code=201)
async def submit_claim(request: ClaimRequest):
    """
    Submit a new insurance claim and run the full 3-stage GenAI pipeline.

    The pipeline processes the claim through:
    1. **Document Processor** — Extracts structured data & checks policy compliance
    2. **Liability Analyzer** — Assesses liability & detects fraud indicators
    3. **Risk Scorer** — Calculates risk score, makes decision, drafts notification
    """
    claim_id = f"CLM-{uuid.uuid4().hex[:8].upper()}"
    submission = _build_submission(request)

    # Run the full pipeline
    result = await run_pipeline(claim_id, submission)

    # Store the result
    result_dict = result.model_dump()
    _claims_store[claim_id] = {
        "request": request.model_dump(),
        "result": result_dict,
        "submitted_at": datetime.now().isoformat(),
    }

    return PipelineResultResponse(
        claim_id=result.claim_id,
        status=result.status.value,
        current_stage=result.current_stage.value,
        document_processing=result.document_processing.model_dump() if result.document_processing else None,
        liability_assessment=result.liability_assessment.model_dump() if result.liability_assessment else None,
        risk_score=result.risk_score.model_dump() if result.risk_score else None,
        total_processing_time=result.total_processing_time,
        error_message=result.error_message,
        created_at=result.created_at,
        completed_at=result.completed_at,
    )


@router.get("/claims/{claim_id}", response_model=PipelineResultResponse)
async def get_claim(claim_id: str):
    """Retrieve a previously processed claim by its ID."""
    if claim_id not in _claims_store:
        raise HTTPException(status_code=404, detail=f"Claim '{claim_id}' not found")

    stored = _claims_store[claim_id]["result"]
    return PipelineResultResponse(**stored)


@router.get("/claims", response_model=list[dict])
async def list_claims(
    status: Optional[str] = Query(None, description="Filter by claim status"),
    limit: int = Query(50, ge=1, le=200, description="Max results to return"),
):
    """List all processed claims, optionally filtered by status."""
    results = []
    for cid, data in _claims_store.items():
        r = data["result"]
        if status and r.get("status") != status:
            continue
        results.append({
            "claim_id": cid,
            "status": r.get("status", ""),
            "total_processing_time": r.get("total_processing_time", 0),
            "submitted_at": data.get("submitted_at", ""),
            "decision": r.get("risk_score", {}).get("decision", "") if r.get("risk_score") else "",
        })
        if len(results) >= limit:
            break

    return results


# ── Individual Stage Endpoints ────────────────────────────────────────────────

@router.post("/pipeline/document-processor")
async def run_document_processor(request: ClaimRequest):
    """
    Run **only Stage 1** (Document Processor) on a claim.

    Extracts structured data from the accident statement and checks policy compliance.
    """
    submission = _build_submission(request)
    result = await process_document(submission)
    return result.model_dump()


@router.post("/pipeline/liability-analyzer")
async def run_liability_analyzer(request: ClaimRequest):
    """
    Run **Stages 1 + 2** (Document Processor → Liability Analyzer) on a claim.

    Stage 2 requires Stage 1 output, so both stages are executed.
    """
    submission = _build_submission(request)

    # Stage 1 first
    doc_result = await process_document(submission)
    # Stage 2
    liability_result = await analyze_liability(submission, doc_result)

    return {
        "document_processing": doc_result.model_dump(),
        "liability_assessment": liability_result.model_dump(),
    }


@router.post("/pipeline/risk-scorer")
async def run_risk_scorer(request: ClaimRequest):
    """
    Run the **full 3-stage pipeline** (Document Processor → Liability Analyzer → Risk Scorer).

    This is equivalent to POST /claims but returns raw stage outputs without storing the result.
    """
    submission = _build_submission(request)

    # Run all 3 stages
    doc_result = await process_document(submission)
    liability_result = await analyze_liability(submission, doc_result)
    risk_result = await score_risk(submission, doc_result, liability_result)

    return {
        "document_processing": doc_result.model_dump(),
        "liability_assessment": liability_result.model_dump(),
        "risk_score": risk_result.model_dump(),
    }


# ── Sample Data Endpoint ──────────────────────────────────────────────────────

SAMPLE_CLAIMS_PATH = os.path.join(
    os.path.dirname(os.path.dirname(__file__)),
    "sample_data",
    "sample_claims.json",
)


@router.get("/sample-claims")
async def get_sample_claims():
    """Return the sample claims data for testing / reference."""
    try:
        with open(SAMPLE_CLAIMS_PATH, "r", encoding="utf-8") as f:
            data = json.load(f)
            claims = data.get("claims", data) if isinstance(data, dict) else data
            return {"count": len(claims), "claims": claims}
    except FileNotFoundError:
        raise HTTPException(
            status_code=404,
            detail="Sample claims file not found",
        )


@router.post("/sample-claims/{index}/process", response_model=PipelineResultResponse)
async def process_sample_claim(index: int):
    """
    Load a sample claim by index and run the full pipeline on it.

    Useful for quick testing without crafting a full request body.
    """
    try:
        with open(SAMPLE_CLAIMS_PATH, "r", encoding="utf-8") as f:
            data = json.load(f)
            claims = data.get("claims", data) if isinstance(data, dict) else data
    except FileNotFoundError:
        raise HTTPException(status_code=404, detail="Sample claims file not found")

    if index < 0 or index >= len(claims):
        raise HTTPException(
            status_code=400,
            detail=f"Index {index} out of range. Available: 0–{len(claims) - 1}",
        )

    claim_data = claims[index]
    claim_request = ClaimRequest(
        policyholder_name=claim_data.get("policyholder_name", "Test User"),
        policy_id=claim_data.get("policy_id", "POL-AUTO-001"),
        policyholder_email=claim_data.get("policyholder_email", ""),
        policyholder_phone=claim_data.get("policyholder_phone", ""),
        accident_statement=claim_data.get("accident_statement", ""),
        accident_date=claim_data.get("accident_date", ""),
        accident_location=claim_data.get("accident_location", ""),
        damage_description=claim_data.get("damage_description", ""),
        estimated_damage=claim_data.get("estimated_damage", 0.0),
        injuries=claim_data.get("injuries", ""),
        police_report_number=claim_data.get("police_report_number", ""),
        witnesses=claim_data.get("witnesses", []),
        other_party_name=claim_data.get("other_party_name", ""),
        other_party_insurance=claim_data.get("other_party_insurance", ""),
        other_party_admitted_fault=claim_data.get("other_party_admitted_fault", False),
    )

    return await submit_claim(claim_request)
