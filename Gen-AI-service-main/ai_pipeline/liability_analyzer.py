"""
ClaimVerify - Liability Analyzer (Nous Hermes Equivalent)
==========================================================
Stage 2 of the Gen AI Pipeline.

This module:
- Takes structured claim data from Document Processor (Stage 1)
- Reads statement text and identifies discrepancies with policy limitations
- Estimates liability levels (0-100%)
- Flags potential fraud indicators with confidence scores
- Outputs: Liability assessment report with reasoning

Uses Google Gemini API as a substitute for Nous Hermes model.
"""

import json
import os
import time

from langchain_google_genai import ChatGoogleGenerativeAI
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.output_parsers import JsonOutputParser

from models.schemas import (
    ClaimSubmission,
    DocumentProcessorResult,
    FraudIndicator,
    LiabilityAssessment,
)
from config import get_config

# Load fraud indicators from policy rules
POLICY_RULES_PATH = os.path.join(
    os.path.dirname(os.path.dirname(__file__)),
    "sample_data",
    "policy_rules.json",
)


def _load_fraud_indicators() -> list:
    """Load fraud indicator definitions."""
    try:
        with open(POLICY_RULES_PATH, "r", encoding="utf-8") as f:
            data = json.load(f)
            return data.get("fraud_indicators", [])
    except FileNotFoundError:
        return []


# ── Liability Analysis Prompt ──────────────────────────────────────────────────

LIABILITY_PROMPT = ChatPromptTemplate.from_messages([
    (
        "system",
        """You are Nous Hermes, an expert AI liability analyst for insurance claims.
Your job is to analyze claim data, identify discrepancies, assess liability,
and detect potential fraud. Be thorough, fair, and evidence-based.

Known fraud patterns to check for:
{fraud_patterns}

Respond ONLY with a valid JSON object matching this exact schema:
{{
    "liability_percentage": number (0-100, how liable is the policyholder),
    "liability_party": "string (who bears primary liability)",
    "discrepancies": ["list of discrepancies found between statement and evidence"],
    "fraud_indicators": [
        {{
            "indicator_type": "string (type of fraud indicator)",
            "description": "string (what was detected)",
            "confidence": number (0.0-1.0, how confident in this indicator),
            "evidence": ["list of evidence supporting this indicator"]
        }}
    ],
    "overall_fraud_score": number (0.0-1.0, overall fraud likelihood),
    "policy_limitation_issues": ["list of policy limits or issues affecting this claim"],
    "assessment_reasoning": "string (detailed reasoning for the assessment)",
    "confidence_score": number (0.0-1.0, confidence in this assessment)
}}"""
    ),
    (
        "human",
        """Analyze this insurance claim for liability and fraud:

**Policyholder:** {policyholder_name} (Policy: {policy_id})

**Original Accident Statement:**
{accident_statement}

**Extracted & Structured Claim Data:**
{extracted_data}

**Policy Compliance Results:**
- Covered: {is_covered}
- Applicable Coverage: {applicable_coverage}
- Exclusions Triggered: {exclusions_triggered}
- Conditions Not Met: {conditions_not_met}
- Max Coverage: ${max_coverage}
- Deductible: ${deductible}

**Claim Amount Requested:** ${estimated_damage}
**Injuries Reported:** {injuries}
**Police Report Filed:** {police_report}
**Witness Count:** {witness_count}

Perform a thorough liability analysis and fraud assessment. Return the structured JSON."""
    ),
])


# ── Liability Analyzer Function ────────────────────────────────────────────────

async def analyze_liability(
    submission: ClaimSubmission,
    doc_result: DocumentProcessorResult,
) -> LiabilityAssessment:
    """
    Stage 2: Liability Analyzer (Nous Hermes equivalent).

    Analyzes the structured claim data for liability assessment and fraud detection.

    Args:
        submission: The original claim submission.
        doc_result: Results from Stage 1 (Document Processor).

    Returns:
        LiabilityAssessment with liability %, fraud indicators, and reasoning.
    """
    config = get_config()
    start_time = time.time()

    # Check for API key
    if not config.ai.gemini_api_key or config.ai.gemini_api_key.startswith("AQ.") or "YOUR_" in config.ai.gemini_api_key:
        return _mock_liability_analysis(submission, doc_result)

    llm = ChatGoogleGenerativeAI(
        model=config.ai.model_name,
        google_api_key=config.ai.gemini_api_key,
        temperature=config.ai.temperature,
        max_output_tokens=config.ai.max_output_tokens,
    )

    # Load fraud patterns for context
    fraud_indicators = _load_fraud_indicators()
    fraud_patterns_text = json.dumps(fraud_indicators, indent=2) if fraud_indicators else "Standard fraud detection patterns"

    # Build the analysis chain
    analysis_chain = LIABILITY_PROMPT | llm | JsonOutputParser()

    extracted = doc_result.extracted_data
    compliance = doc_result.policy_compliance

    try:
        result_raw = await analysis_chain.ainvoke({
            "fraud_patterns": fraud_patterns_text,
            "policyholder_name": submission.policyholder.name,
            "policy_id": submission.policyholder.policy_id,
            "accident_statement": submission.accident_statement,
            "extracted_data": json.dumps(extracted.model_dump(), indent=2),
            "is_covered": compliance.is_covered,
            "applicable_coverage": ", ".join(compliance.applicable_coverage) or "None",
            "exclusions_triggered": ", ".join(compliance.exclusions_triggered) or "None",
            "conditions_not_met": ", ".join(compliance.conditions_not_met) or "All met",
            "max_coverage": compliance.max_coverage_amount,
            "deductible": compliance.deductible,
            "estimated_damage": submission.estimated_damage,
            "injuries": submission.injuries or "None reported",
            "police_report": submission.police_report_number or "Not filed",
            "witness_count": extracted.witness_count,
        })

        # Parse fraud indicators
        fraud_items = []
        for fi in result_raw.get("fraud_indicators", []):
            fraud_items.append(FraudIndicator(
                indicator_type=fi.get("indicator_type", ""),
                description=fi.get("description", ""),
                confidence=fi.get("confidence", 0.0),
                evidence=fi.get("evidence", []),
            ))

        assessment = LiabilityAssessment(
            liability_percentage=result_raw.get("liability_percentage", 50.0),
            liability_party=result_raw.get("liability_party", "Unknown"),
            discrepancies=result_raw.get("discrepancies", []),
            fraud_indicators=fraud_items,
            overall_fraud_score=result_raw.get("overall_fraud_score", 0.0),
            policy_limitation_issues=result_raw.get("policy_limitation_issues", []),
            assessment_reasoning=result_raw.get("assessment_reasoning", ""),
            confidence_score=result_raw.get("confidence_score", 0.7),
        )

        return assessment

    except Exception as e:
        assessment = _mock_liability_analysis(submission, doc_result)
        assessment.discrepancies.append(f"System Note: Gemini API offline, using rule-based assessment")
        return assessment


# ── Mock Function ──────────────────────────────────────────────────────────────

def _mock_liability_analysis(
    submission: ClaimSubmission,
    doc_result: DocumentProcessorResult,
) -> LiabilityAssessment:
    """Mock liability analysis for demo/testing without API key."""
    has_police_report = bool(submission.police_report_number)
    has_witnesses = len(submission.witnesses) > 0
    other_party_at_fault = (
        submission.other_party and submission.other_party.admitted_fault
    )
    high_claim = submission.estimated_damage > 20000

    # Simple heuristic scoring for mock
    fraud_score = 0.1
    liability_pct = 50.0
    discrepancies = []
    fraud_items = []

    if not has_police_report:
        fraud_score += 0.15
        discrepancies.append("No police report filed — limits independent verification")
        fraud_items.append(FraudIndicator(
            indicator_type="missing_documentation",
            description="No police report filed for the accident",
            confidence=0.4,
            evidence=["Police report number not provided in claim submission"],
        ))

    if not has_witnesses:
        fraud_score += 0.1
        discrepancies.append("No independent witnesses available")

    if other_party_at_fault:
        liability_pct = 10.0
    elif has_police_report and has_witnesses:
        liability_pct = 30.0

    if high_claim and not has_police_report:
        fraud_score += 0.2
        fraud_items.append(FraudIndicator(
            indicator_type="exaggerated_damage",
            description="High claim amount without supporting police documentation",
            confidence=0.5,
            evidence=[
                f"Claimed amount: ${submission.estimated_damage:,.2f}",
                "No police report to corroborate damage extent",
            ],
        ))

    # Check policy coverage
    policy_issues = []
    if not doc_result.policy_compliance.is_covered:
        policy_issues.append("Claim type may not be covered under current policy")
    if doc_result.policy_compliance.exclusions_triggered:
        policy_issues.extend(
            f"Exclusion: {e}" for e in doc_result.policy_compliance.exclusions_triggered
        )

    return LiabilityAssessment(
        liability_percentage=liability_pct,
        liability_party="Other Party" if other_party_at_fault else "Shared/Policyholder",
        discrepancies=discrepancies,
        fraud_indicators=fraud_items,
        overall_fraud_score=min(fraud_score, 1.0),
        policy_limitation_issues=policy_issues,
        assessment_reasoning=(
            f"Mock analysis for {submission.policyholder.name}'s claim. "
            f"Police report: {'Yes' if has_police_report else 'No'}. "
            f"Witnesses: {len(submission.witnesses)}. "
            f"Other party fault admitted: {other_party_at_fault}. "
            "Configure GEMINI_API_KEY for real AI-powered analysis."
        ),
        confidence_score=0.5,
    )
