"""
ClaimVerify - Gen AI Pipeline Configuration
=============================================
Central configuration for the Gen AI pipeline.
Set GEMINI_API_KEY as an environment variable before running.
"""

import os
from dataclasses import dataclass, field


@dataclass
class AIConfig:
    """Configuration for AI/LLM providers."""
    gemini_api_key: str = ""
    model_name: str = "gemini-2.0-flash"
    temperature: float = 0.3
    max_output_tokens: int = 4096

    def __post_init__(self):
        if not self.gemini_api_key:
            self.gemini_api_key = os.getenv("GEMINI_API_KEY", "")


@dataclass
class RiskThresholds:
    """Configurable thresholds for risk scoring and decision making."""
    auto_approve_max_score: int = 30       # Risk score <= 30 → auto-approve
    manual_review_max_score: int = 70      # Risk score 31-70 → manual review
    auto_reject_min_score: int = 71        # Risk score > 70 → auto-reject
    max_auto_approve_amount: float = 25000.0  # Max payout for auto-approval ($)
    fraud_flag_threshold: float = 0.7      # Fraud confidence >= 0.7 → flag


@dataclass
class PipelineConfig:
    """Configuration for the Gen AI pipeline."""
    ai: AIConfig = field(default_factory=AIConfig)
    risk: RiskThresholds = field(default_factory=RiskThresholds)


def get_config() -> PipelineConfig:
    """Get pipeline configuration with environment overrides."""
    config = PipelineConfig(
        ai=AIConfig(
            gemini_api_key=os.getenv("GEMINI_API_KEY", ""),
            model_name=os.getenv("GEMINI_MODEL", "gemini-2.0-flash"),
            temperature=float(os.getenv("AI_TEMPERATURE", "0.3")),
        ),
        risk=RiskThresholds(
            auto_approve_max_score=int(os.getenv("RISK_AUTO_APPROVE", "30")),
            manual_review_max_score=int(os.getenv("RISK_MANUAL_REVIEW", "70")),
            max_auto_approve_amount=float(os.getenv("MAX_AUTO_APPROVE_AMT", "25000")),
        ),
    )
    return config
