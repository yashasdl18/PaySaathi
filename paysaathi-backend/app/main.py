"""PaySaathi FastAPI Backend — Phase 1 Foundation."""

from __future__ import annotations

import os
import re
from typing import Dict, List

from dotenv import load_dotenv
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel

load_dotenv()

ALLOWED_ORIGINS: List[str] = [
    origin.strip()
    for origin in os.environ.get("ALLOWED_ORIGINS", "http://10.0.2.2:8000,http://localhost:8000").split(",")
    if origin.strip()
]

app = FastAPI(
    title="PaySaathi API",
    version="1.0.0",
    description="AI-Powered Digital Payment Safety Companion Backend (FastAPI + PostgreSQL + scikit-learn)",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=ALLOWED_ORIGINS,
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["Authorization", "Content-Type"],
)


def mask_sensitive_text(raw_text: str) -> str:
    """Mask OTPs, 10-digit phones, and long bank account numbers before logging or AI calls."""
    masked = re.sub(r"\b\d{4,6}\b", "[MASKED_CODE]", raw_text)
    masked = re.sub(r"(?:\+?91[-\s]?)?[6-9]\d{9}\b", "[MASKED_PHONE]", masked)
    masked = re.sub(r"\b\d{9,18}\b", "[MASKED_ACCOUNT]", masked)
    return masked


class HealthResponse(BaseModel):
    status: str
    service: str
    database_configured: bool
    ai_configured: bool
    security_invariants: List[str]


@app.get("/health", response_model=HealthResponse)
def health_check() -> HealthResponse:
    return HealthResponse(
        status="ok",
        service="PaySaathi FastAPI Backend",
        database_configured=bool(os.environ.get("DATABASE_URL")),
        ai_configured=bool(os.environ.get("GEMINI_API_KEY")),
        security_invariants=[
            "Never stores or requests UPI PIN, OTP, or banking passwords",
            "Parameterized PostgreSQL queries enforced",
            "Sensitive data masked prior to AI context analysis",
        ],
    )


@app.get("/api/v1/architecture")
def get_architecture() -> Dict[str, object]:
    return {
        "phase": 1,
        "client": "Native Android (Kotlin + Jetpack Compose + Material 3 + MVVM + Navigation Compose)",
        "on_device_ml": ["CameraX", "ML Kit Barcode Scanning", "ML Kit Text Recognition"],
        "backend": ["FastAPI", "PostgreSQL", "scikit-learn", "Gemini Context Layer"],
        "planned_modules": [
            "Phase 2: Scan & Pay + Payment Review + Payment Pause + Demo History",
            "Phase 3: Multi-Layer Pay Guard + scikit-learn Pipeline + Scam Alert Radar",
            "Phase 4: Saathi Voice Assistant (STT/TTS) + Message Explainer (OCR + Masking)",
            "Phase 5: Scam Gym + Community Fraud Reputation (Expiry & Appeals)",
            "Phase 6: Safety Kit + Guided Emergency Mode + Family Safety Circle + Biometric Lock",
        ],
    }
