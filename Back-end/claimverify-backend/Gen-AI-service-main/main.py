"""
ClaimVerify - Gen AI Pipeline Service
=======================================
FastAPI service exposing the 3-stage GenAI claims processing pipeline.

Stages:
  1. Document Processor  — Extracts & structures claim data using Gemini
  2. Liability Analyzer  — Assesses liability & detects fraud
  3. Risk Scorer         — Final decision, payout recommendation, notification

Run:
    uvicorn main:app --reload --port 8000
"""

from contextlib import asynccontextmanager

from dotenv import load_dotenv
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

# Load .env before anything reads env vars
load_dotenv()

from config import get_config
from routes.claims import router as claims_router


@asynccontextmanager
async def lifespan(app: FastAPI):
    """Startup / shutdown lifecycle."""
    config = get_config()
    print()
    print("+----------------------------------------------------------+")
    print("|       ClaimVerify - Gen AI Pipeline Service              |")
    print("+----------------------------------------------------------+")
    print()
    print(f"  Gemini API Key : {'Configured' if config.ai.gemini_api_key else 'Not set (mock mode)'}")
    print(f"  Model          : {config.ai.model_name}")
    print(f"  Temperature    : {config.ai.temperature}")
    print(f"  Auto-Approve   : Risk <= {config.risk.auto_approve_max_score}, Amount <= ${config.risk.max_auto_approve_amount:,.0f}")
    print(f"  Manual Review  : Risk {config.risk.auto_approve_max_score + 1}-{config.risk.manual_review_max_score}")
    print(f"  Auto-Reject    : Risk > {config.risk.manual_review_max_score}")
    print()
    yield



app = FastAPI(
    title="ClaimVerify GenAI Pipeline",
    description=(
        "Insurance claim processing powered by a 3-stage Gen AI pipeline.\n\n"
        "**Stage 1 — Document Processor:** Extracts structured data from accident statements "
        "and checks policy compliance.\n\n"
        "**Stage 2 — Liability Analyzer:** Assesses liability percentages and detects fraud indicators.\n\n"
        "**Stage 3 — Risk Scorer:** Calculates composite risk score, makes approve/reject/review decision, "
        "recommends payout, and drafts notification letters."
    ),
    version="1.0.0",
    lifespan=lifespan,
)

# CORS — allow all origins for development
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

# Register routes
app.include_router(claims_router)


@app.get("/", tags=["Root"])
async def root():
    """Root endpoint — service info."""
    config = get_config()
    return {
        "service": "ClaimVerify GenAI Pipeline",
        "version": "1.0.0",
        "docs": "/docs",
        "gemini_configured": bool(config.ai.gemini_api_key),
        "endpoints": {
            "health": "/api/v1/health",
            "config": "/api/v1/config",
            "submit_claim": "POST /api/v1/claims",
            "get_claim": "GET /api/v1/claims/{claim_id}",
            "list_claims": "GET /api/v1/claims",
            "document_processor": "POST /api/v1/pipeline/document-processor",
            "liability_analyzer": "POST /api/v1/pipeline/liability-analyzer",
            "risk_scorer": "POST /api/v1/pipeline/risk-scorer",
            "sample_claims": "GET /api/v1/sample-claims",
            "process_sample": "POST /api/v1/sample-claims/{index}/process",
        },
    }
