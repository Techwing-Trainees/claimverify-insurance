"""
ClaimVerify - Risk Scorer & Approval Engine (OpenClaw Equivalent)
=================================================================
Stage 3 of the Gen AI Pipeline.

This module:
- Takes liability assessment from Stage 2 (Nous Hermes / Liability Analyzer)
- Calculates final composite risk score (0-100)
- Makes approve/reject/manual-review decision based on configurable thresholds
- Auto-drafts approval/rejection notification letter
- Generates payout recommendation with amount breakdown
- Outputs: Final decision + notification draft + payout details

Uses Google Gemini API as a substitute for OpenClaw.
"""

import json
import time
from datetime import datetime, timedelta

from langchain_google_genai import ChatGoogleGenerativeAI
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.output_parsers import JsonOutputParser

from models.schemas import (
    ClaimSubmission,
    DocumentProcessorResult,
    LiabilityAssessment,
    RiskScoreResult,
    PayoutRecommendation,
    ApprovalNotification,
    DecisionType,
)
from config import get_config


# ── Risk Scoring Prompt ────────────────────────────────────────────────────────

RISK_SCORE_PROMPT = ChatPromptTemplate.from_messages([
    (
        "system",
        """You are OpenClaw, an expert AI risk scoring engine for insurance claims.
Your job is to calculate a final risk score, make a decision, and draft notifications.

Decision thresholds:
- Risk Score 0-{auto_approve_max}: AUTO-APPROVE (if payout <= ${max_auto_approve_amt})
- Risk Score {auto_approve_max_plus1}-{manual_review_max}: MANUAL REVIEW required
- Risk Score {manual_review_max_plus1}-100: AUTO-REJECT

Respond ONLY with a valid JSON object matching this exact schema:
{{
    "risk_score": number (0-100, composite risk score),
    "decision": "APPROVED" or "REJECTED" or "MANUAL_REVIEW",
    "decision_reasoning": "string (detailed explanation of the decision)",
    "risk_factors": ["list of risk factors considered with their impact"],
    "payout": {{
        "recommended_amount": number (recommended payout amount in dollars),
        "deductible_applied": number (deductible amount subtracted),
        "coverage_type": "string (primary coverage type used)",
        "breakdown": {{
            "vehicle_damage": number,
            "medical_expenses": number,
            "rental_car": number,
            "towing": number,
            "other": number
        }},
        "notes": "string (payout calculation notes)"
    }},
    "notification": {{
        "subject": "string (email subject line)",
        "body": "string (full professional notification letter body)",
        "notification_type": "APPROVAL" or "REJECTION" or "REVIEW_REQUIRED"
    }}
}}"""
    ),
    (
        "human",
        """Calculate the final risk score and decision for this claim:

**Policyholder:** {policyholder_name} ({policyholder_email})
**Policy:** {policy_id}

**Claim Amount:** ${estimated_damage}

**Liability Assessment (from Nous Hermes):**
- Liability %: {liability_pct}%
- Liable Party: {liable_party}
- Fraud Score: {fraud_score}
- Discrepancies Found: {discrepancies}
- Fraud Indicators: {fraud_indicators}
- Policy Limitation Issues: {policy_issues}

**Policy Compliance (from Document Processor):**
- Is Covered: {is_covered}
- Max Coverage: ${max_coverage}
- Deductible: ${deductible}
- Applicable Coverage: {applicable_coverage}

**Key Details:**
- Injuries: {injuries}
- Police Report: {police_report}
- Witnesses: {witness_count}

Calculate the risk score, make a decision, recommend a payout amount, and draft the notification letter. Return the structured JSON."""
    ),
])


# ── Risk Scorer Function ──────────────────────────────────────────────────────

async def score_risk(
    submission: ClaimSubmission,
    doc_result: DocumentProcessorResult,
    liability: LiabilityAssessment,
) -> RiskScoreResult:
    """
    Stage 3: Risk Scorer & Approval Engine (OpenClaw equivalent).

    Calculates final risk score, makes decision, drafts notification, and
    recommends payout.

    Args:
        submission: Original claim submission.
        doc_result: Results from Stage 1 (Document Processor).
        liability: Results from Stage 2 (Liability Analyzer).

    Returns:
        RiskScoreResult with score, decision, payout, and notification.
    """
    config = get_config()
    start_time = time.time()

    if not config.ai.gemini_api_key or config.ai.gemini_api_key.startswith("AQ.") or "YOUR_" in config.ai.gemini_api_key:
        result = _mock_risk_scoring(submission, doc_result, liability)
        result.processing_time_seconds = time.time() - start_time
        return result

    llm = ChatGoogleGenerativeAI(
        model=config.ai.model_name,
        google_api_key=config.ai.gemini_api_key,
        temperature=config.ai.temperature,
        max_output_tokens=config.ai.max_output_tokens,
    )

    risk_thresholds = config.risk

    # Build chain
    scoring_chain = RISK_SCORE_PROMPT | llm | JsonOutputParser()

    # Format fraud indicators for prompt
    fraud_indicator_text = "None detected"
    if liability.fraud_indicators:
        fraud_indicator_text = "; ".join(
            f"{fi.indicator_type} (confidence: {fi.confidence:.0%}): {fi.description}"
            for fi in liability.fraud_indicators
        )

    compliance = doc_result.policy_compliance

    try:
        result_raw = await scoring_chain.ainvoke({
            "auto_approve_max": risk_thresholds.auto_approve_max_score,
            "max_auto_approve_amt": risk_thresholds.max_auto_approve_amount,
            "auto_approve_max_plus1": risk_thresholds.auto_approve_max_score + 1,
            "manual_review_max": risk_thresholds.manual_review_max_score,
            "manual_review_max_plus1": risk_thresholds.manual_review_max_score + 1,
            "policyholder_name": submission.policyholder.name,
            "policyholder_email": submission.policyholder.email,
            "policy_id": submission.policyholder.policy_id,
            "estimated_damage": submission.estimated_damage,
            "liability_pct": liability.liability_percentage,
            "liable_party": liability.liability_party,
            "fraud_score": f"{liability.overall_fraud_score:.0%}",
            "discrepancies": "; ".join(liability.discrepancies) or "None",
            "fraud_indicators": fraud_indicator_text,
            "policy_issues": "; ".join(liability.policy_limitation_issues) or "None",
            "is_covered": compliance.is_covered,
            "max_coverage": compliance.max_coverage_amount,
            "deductible": compliance.deductible,
            "applicable_coverage": ", ".join(compliance.applicable_coverage) or "None",
            "injuries": submission.injuries or "None",
            "police_report": submission.police_report_number or "Not filed",
            "witness_count": doc_result.extracted_data.witness_count,
        })

        # Parse payout
        payout_raw = result_raw.get("payout", {})
        payout = PayoutRecommendation(
            recommended_amount=payout_raw.get("recommended_amount", 0.0),
            deductible_applied=payout_raw.get("deductible_applied", 0.0),
            coverage_type=payout_raw.get("coverage_type", ""),
            breakdown=payout_raw.get("breakdown", {}),
            notes=payout_raw.get("notes", ""),
        )

        # Parse notification
        notif_raw = result_raw.get("notification", {})
        notification = ApprovalNotification(
            subject=notif_raw.get("subject", ""),
            body=notif_raw.get("body", ""),
            recipient_name=submission.policyholder.name,
            recipient_email=submission.policyholder.email,
            notification_type=notif_raw.get("notification_type", "REVIEW_REQUIRED"),
        )

        # Parse decision
        decision_str = result_raw.get("decision", "MANUAL_REVIEW")
        try:
            decision = DecisionType(decision_str)
        except ValueError:
            decision = DecisionType.MANUAL_REVIEW

        elapsed = time.time() - start_time

        return RiskScoreResult(
            risk_score=int(result_raw.get("risk_score", 50)),
            decision=decision,
            decision_reasoning=result_raw.get("decision_reasoning", ""),
            risk_factors=result_raw.get("risk_factors", []),
            payout=payout,
            notification=notification,
            processing_time_seconds=elapsed,
        )

    except Exception as e:
        elapsed = time.time() - start_time
        result = _mock_risk_scoring(submission, doc_result, liability)
        result.processing_time_seconds = elapsed
        return result


# ── Mock Function ──────────────────────────────────────────────────────────────

def _mock_risk_scoring(
    submission: ClaimSubmission,
    doc_result: DocumentProcessorResult,
    liability: LiabilityAssessment,
) -> RiskScoreResult:
    """Mock risk scoring for demo/testing without API key."""
    config = get_config()
    thresholds = config.risk

    # Calculate mock risk score based on heuristics
    risk_score = 20  # Base score
    risk_factors = []

    # Factor 1: Fraud score
    fraud_contribution = int(liability.overall_fraud_score * 40)
    risk_score += fraud_contribution
    if fraud_contribution > 0:
        risk_factors.append(
            f"Fraud likelihood ({liability.overall_fraud_score:.0%}) adds {fraud_contribution} points"
        )

    # Factor 2: Missing documentation
    if not submission.police_report_number:
        risk_score += 10
        risk_factors.append("No police report filed (+10 points)")

    if len(submission.witnesses) == 0:
        risk_score += 5
        risk_factors.append("No witnesses available (+5 points)")

    # Factor 3: Coverage issues
    if not doc_result.policy_compliance.is_covered:
        risk_score += 25
        risk_factors.append("Claim type not covered by policy (+25 points)")

    # Factor 4: Claim amount vs coverage
    if submission.estimated_damage > doc_result.policy_compliance.max_coverage_amount:
        risk_score += 15
        risk_factors.append("Claim exceeds maximum coverage (+15 points)")

    # Factor 5: Discrepancies
    disc_count = len(liability.discrepancies)
    if disc_count > 0:
        disc_points = min(disc_count * 5, 15)
        risk_score += disc_points
        risk_factors.append(f"{disc_count} discrepancies found (+{disc_points} points)")

    risk_score = min(risk_score, 100)

    # Make decision
    if risk_score <= thresholds.auto_approve_max_score and submission.estimated_damage <= thresholds.max_auto_approve_amount:
        decision = DecisionType.APPROVED
    elif risk_score > thresholds.manual_review_max_score:
        decision = DecisionType.REJECTED
    else:
        decision = DecisionType.MANUAL_REVIEW

    # Calculate payout
    deductible = doc_result.policy_compliance.deductible
    max_coverage = doc_result.policy_compliance.max_coverage_amount

    if decision == DecisionType.APPROVED:
        payout_amount = min(submission.estimated_damage - deductible, max_coverage)
        payout_amount = max(payout_amount, 0)
    elif decision == DecisionType.MANUAL_REVIEW:
        payout_amount = min(submission.estimated_damage - deductible, max_coverage) * 0.8
        payout_amount = max(payout_amount, 0)
    else:
        payout_amount = 0.0

    payout = PayoutRecommendation(
        recommended_amount=round(payout_amount, 2),
        deductible_applied=deductible,
        coverage_type="Collision" if doc_result.policy_compliance.is_covered else "N/A",
        breakdown={
            "vehicle_damage": round(payout_amount * 0.85, 2),
            "medical_expenses": round(payout_amount * 0.10, 2),
            "towing": round(payout_amount * 0.03, 2),
            "other": round(payout_amount * 0.02, 2),
        },
        notes=f"Mock payout calculation. Deductible: ${deductible:,.2f}. Configure GEMINI_API_KEY for real analysis.",
    )

    # Draft notification
    if decision == DecisionType.APPROVED:
        subject = f"Claim Approved — Ref #{submission.policyholder.policy_id}"
        body = (
            f"Dear {submission.policyholder.name},\n\n"
            f"We are pleased to inform you that your insurance claim for the accident "
            f"on {submission.accident_date} has been approved.\n\n"
            f"Approved Payout Amount: ${payout_amount:,.2f}\n"
            f"Deductible Applied: ${deductible:,.2f}\n\n"
            f"The payment will be processed within 5-7 business days and deposited "
            f"to your account on file.\n\n"
            f"If you have any questions, please contact our claims department.\n\n"
            f"Sincerely,\nClaimVerify Auto Insurance Claims Team"
        )
        notif_type = "APPROVAL"
    elif decision == DecisionType.REJECTED:
        subject = f"Claim Decision — Ref #{submission.policyholder.policy_id}"
        body = (
            f"Dear {submission.policyholder.name},\n\n"
            f"After careful review of your insurance claim for the accident "
            f"on {submission.accident_date}, we regret to inform you that your claim "
            f"has been denied.\n\n"
            f"Reason: The claim does not meet the criteria for approval based on our "
            f"assessment. Key factors include:\n"
            + "\n".join(f"  - {rf}" for rf in risk_factors[:3])
            + "\n\n"
            f"You have the right to appeal this decision within 60 days. "
            f"Please contact our claims department for more information.\n\n"
            f"Sincerely,\nClaimVerify Auto Insurance Claims Team"
        )
        notif_type = "REJECTION"
    else:
        subject = f"Claim Under Review — Ref #{submission.policyholder.policy_id}"
        body = (
            f"Dear {submission.policyholder.name},\n\n"
            f"Thank you for submitting your insurance claim for the accident "
            f"on {submission.accident_date}. Your claim is currently under review "
            f"by our adjusters.\n\n"
            f"A claims adjuster will contact you within 3-5 business days "
            f"to discuss your claim in detail.\n\n"
            f"Claim Reference: {submission.policyholder.policy_id}\n"
            f"Estimated Claim Amount: ${submission.estimated_damage:,.2f}\n\n"
            f"Sincerely,\nClaimVerify Auto Insurance Claims Team"
        )
        notif_type = "REVIEW_REQUIRED"

    notification = ApprovalNotification(
        subject=subject,
        body=body,
        recipient_name=submission.policyholder.name,
        recipient_email=submission.policyholder.email,
        notification_type=notif_type,
    )

    reasoning = (
        f"Risk Score: {risk_score}/100. "
        f"Decision: {decision.value}. "
        f"Based on fraud score ({liability.overall_fraud_score:.0%}), "
        f"coverage status ({'covered' if doc_result.policy_compliance.is_covered else 'not covered'}), "
        f"documentation ({'complete' if submission.police_report_number else 'incomplete'}), "
        f"and {len(liability.discrepancies)} discrepancies found. "
        f"Mock analysis — configure GEMINI_API_KEY for real scoring."
    )

    return RiskScoreResult(
        risk_score=risk_score,
        decision=decision,
        decision_reasoning=reasoning,
        risk_factors=risk_factors,
        payout=payout,
        notification=notification,
    )
