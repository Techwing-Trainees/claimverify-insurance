"""
ClaimVerify - Pipeline Orchestrator
====================================
Orchestrates the full 3-stage Gen AI pipeline:
  1. Document Processor (LangChain4j) → Extracts & structures claim data
  2. Liability Analyzer (Nous Hermes) → Assesses liability & detects fraud
  3. Risk Scorer (OpenClaw) → Final decision, payout, notification

Manages state between stages, handles errors gracefully, and returns
comprehensive analysis results.
"""

import time
from datetime import datetime

from models.schemas import (
    ClaimSubmission,
    PipelineResult,
    PipelineStage,
    ClaimStatus,
)
from ai_pipeline.document_processor import process_document
from ai_pipeline.liability_analyzer import analyze_liability
from ai_pipeline.risk_scorer import score_risk


async def run_pipeline(
    claim_id: str,
    submission: ClaimSubmission,
) -> PipelineResult:
    """
    Execute the full 3-stage Gen AI claims processing pipeline.

    This is the main entry point that orchestrates all three AI modules
    in sequence, passing results from each stage to the next.

    Args:
        claim_id: Unique identifier for this claim.
        submission: The raw claim submission from the policyholder.

    Returns:
        PipelineResult containing results from all three stages.
    """
    pipeline_start = time.time()

    result = PipelineResult(
        claim_id=claim_id,
        status=ClaimStatus.PROCESSING,
        current_stage=PipelineStage.DOCUMENT_PROCESSING,
        created_at=datetime.now().isoformat(),
    )

    # ── Stage 1: Document Processor (LangChain4j) ────────────────────────
    try:
        result.current_stage = PipelineStage.DOCUMENT_PROCESSING
        doc_result = await process_document(submission)
        result.document_processing = doc_result
    except Exception as e:
        result.current_stage = PipelineStage.FAILED
        result.status = ClaimStatus.MANUAL_REVIEW
        result.error_message = f"Document processing failed: {str(e)}"
        result.total_processing_time = time.time() - pipeline_start
        result.completed_at = datetime.now().isoformat()
        return result

    # ── Stage 2: Liability Analyzer (Nous Hermes) ────────────────────────
    try:
        result.current_stage = PipelineStage.LIABILITY_ANALYSIS
        liability_result = await analyze_liability(submission, doc_result)
        result.liability_assessment = liability_result
    except Exception as e:
        result.current_stage = PipelineStage.FAILED
        result.status = ClaimStatus.MANUAL_REVIEW
        result.error_message = f"Liability analysis failed: {str(e)}"
        result.total_processing_time = time.time() - pipeline_start
        result.completed_at = datetime.now().isoformat()
        return result

    # ── Stage 3: Risk Scorer (OpenClaw) ──────────────────────────────────
    try:
        result.current_stage = PipelineStage.RISK_SCORING
        risk_result = await score_risk(submission, doc_result, liability_result)
        result.risk_score = risk_result
    except Exception as e:
        result.current_stage = PipelineStage.FAILED
        result.status = ClaimStatus.MANUAL_REVIEW
        result.error_message = f"Risk scoring failed: {str(e)}"
        result.total_processing_time = time.time() - pipeline_start
        result.completed_at = datetime.now().isoformat()
        return result

    # ── Pipeline Complete ────────────────────────────────────────────────
    result.current_stage = PipelineStage.COMPLETED
    result.status = ClaimStatus(risk_result.decision.value)
    result.total_processing_time = time.time() - pipeline_start
    result.completed_at = datetime.now().isoformat()

    return result
