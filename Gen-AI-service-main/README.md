# ClaimVerify — Gen AI Pipeline Service

Insurance claim processing powered by a **3-stage Gen AI pipeline** using Google Gemini.

## Architecture

```
main.py                          → FastAPI app entry point
routes/
  claims.py                      → All API endpoints
ai_pipeline/
  pipeline_orchestrator.py       → Orchestrates the 3-stage pipeline
  document_processor.py          → Stage 1: Extract & structure claim data
  liability_analyzer.py          → Stage 2: Liability assessment & fraud detection
  risk_scorer.py                 → Stage 3: Risk scoring, decision, payout & notification
models/
  schemas.py                     → Pydantic data models
config.py                        → Configuration (env-based)
sample_data/
  policy_rules.json              → Policy rules & fraud patterns
  sample_claims.json             → Test claims
```

## Pipeline Stages

| Stage | Module | Purpose |
|-------|--------|---------|
| 1 | Document Processor | Extracts structured data from accident statements, checks policy compliance |
| 2 | Liability Analyzer | Assesses liability %, detects fraud indicators with confidence scores |
| 3 | Risk Scorer | Calculates composite risk score (0-100), makes approve/reject/review decision, recommends payout, drafts notification |

## Quick Start

```bash
# 1. Install dependencies
pip install -r requirements.txt

# 2. Configure API key (optional — runs in mock mode without it)
cp .env.example .env
# Edit .env and set GEMINI_API_KEY

# 3. Run the service
uvicorn main:app --reload --port 8000
```

Open **http://localhost:8000/docs** for interactive Swagger documentation.

## API Endpoints

### Core

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/` | Service info & endpoint listing |
| `GET` | `/api/v1/health` | Health check with config status |
| `GET` | `/api/v1/config` | Current pipeline configuration |

### Claims Processing

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/claims` | Submit a claim → runs full 3-stage pipeline |
| `GET` | `/api/v1/claims` | List all processed claims |
| `GET` | `/api/v1/claims/{claim_id}` | Get a specific claim result |

### Individual Pipeline Stages

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/v1/pipeline/document-processor` | Run Stage 1 only |
| `POST` | `/api/v1/pipeline/liability-analyzer` | Run Stages 1 + 2 |
| `POST` | `/api/v1/pipeline/risk-scorer` | Run all 3 stages (without storing) |

### Sample Data / Testing

| Method | Endpoint | Description |
|--------|----------|-------------|
| `GET` | `/api/v1/sample-claims` | View sample test claims |
| `POST` | `/api/v1/sample-claims/{index}/process` | Process a sample claim by index |

## Example Request

```bash
curl -X POST http://localhost:8000/api/v1/claims \
  -H "Content-Type: application/json" \
  -d '{
    "policyholder_name": "Jane Smith",
    "policy_id": "POL-AUTO-001",
    "policyholder_email": "jane@example.com",
    "accident_statement": "I was rear-ended at a red light on Main St...",
    "accident_date": "2025-07-15",
    "accident_location": "Main St & 5th Ave",
    "damage_description": "Rear bumper, trunk dented",
    "estimated_damage": 8500.00,
    "police_report_number": "PR-2025-4421",
    "witnesses": ["John Doe"]
  }'
```

## Configuration

Set via environment variables or `.env` file:

| Variable | Default | Description |
|----------|---------|-------------|
| `GEMINI_API_KEY` | _(none)_ | Google Gemini API key. Without it, pipeline runs in **mock mode** |
| `GEMINI_MODEL` | `gemini-2.0-flash` | Gemini model name |
| `AI_TEMPERATURE` | `0.3` | LLM temperature |
| `RISK_AUTO_APPROVE` | `30` | Risk score ≤ this → auto-approve |
| `RISK_MANUAL_REVIEW` | `70` | Risk score ≤ this → manual review; above → reject |
| `MAX_AUTO_APPROVE_AMT` | `25000` | Max payout for auto-approval ($) |
