-- PaySaathi PostgreSQL Schema (Phase 1 Foundation)
-- SECURITY INVARIANT: Never store UPI PINs, ATM PINs, OTPs, CVVs, or banking passwords.

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    display_name VARCHAR(120) NOT NULL,
    preferred_language VARCHAR(5) NOT NULL DEFAULT 'en' CHECK (preferred_language IN ('en', 'hi', 'kn')),
    biometric_lock_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    digital_safety_score INTEGER NOT NULL DEFAULT 0 CHECK (digital_safety_score BETWEEN 0 AND 100),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS family_safety_circles (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    elder_user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    trusted_member_name VARCHAR(120) NOT NULL,
    masked_contact VARCHAR(32) NOT NULL,
    alert_on_red_only BOOLEAN NOT NULL DEFAULT TRUE,
    elder_consent_active BOOLEAN NOT NULL DEFAULT TRUE,
    -- Trusted member receives alerts ONLY; never holds account control permissions
    can_control_account BOOLEAN NOT NULL DEFAULT FALSE CHECK (can_control_account = FALSE),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS fraud_reputation_entities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    identifier_hash VARCHAR(64) UNIQUE NOT NULL,
    masked_identifier VARCHAR(120) NOT NULL,
    entity_type VARCHAR(24) NOT NULL CHECK (entity_type IN ('upi', 'phone', 'website', 'qr', 'message')),
    verified_report_count INTEGER NOT NULL DEFAULT 0,
    confidence_level VARCHAR(24) NOT NULL DEFAULT 'UNDER_REVIEW'
        CHECK (confidence_level IN ('UNDER_REVIEW', 'COMMUNITY_CAUTION', 'VERIFIED_WARNING', 'APPEALED', 'EXPIRED')),
    expires_at TIMESTAMPTZ NOT NULL DEFAULT (NOW() + INTERVAL '180 days'),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS fraud_reports (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    entity_id UUID NOT NULL REFERENCES fraud_reputation_entities(id) ON DELETE CASCADE,
    category VARCHAR(64) NOT NULL,
    redacted_description TEXT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'UNDER_REVIEW'
        CHECK (status IN ('UNDER_REVIEW', 'VERIFIED', 'REJECTED', 'APPEAL_OPEN')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS safety_check_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    channel VARCHAR(32) NOT NULL CHECK (channel IN ('PAY_GUARD', 'QR_SCAN', 'MESSAGE_EXPLAINER')),
    verdict VARCHAR(10) NOT NULL CHECK (verdict IN ('GREEN', 'AMBER', 'RED')),
    ml_risk_probability NUMERIC(5,4),
    explanation_summary TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS demo_payment_transactions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reference_id VARCHAR(40) UNIQUE NOT NULL,
    recipient_name VARCHAR(120) NOT NULL,
    masked_upi_id VARCHAR(120) NOT NULL,
    amount_inr NUMERIC(12,2) NOT NULL CHECK (amount_inr > 0),
    status VARCHAR(32) NOT NULL CHECK (status IN ('INITIATED', 'AWAITING_AUTHORIZATION', 'PENDING', 'SUCCESSFUL', 'FAILED', 'CANCELLED', 'UNKNOWN')),
    safety_verdict VARCHAR(10) NOT NULL CHECK (safety_verdict IN ('GREEN', 'AMBER', 'RED')),
    is_demo BOOLEAN NOT NULL DEFAULT TRUE CHECK (is_demo = TRUE),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
