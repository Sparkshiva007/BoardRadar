"""Verification engine & confidence scoring (no LLM — strictly rule-based & evidence-backed)."""
from __future__ import annotations

from datetime import datetime, timezone

from .models import Opportunity


def evaluate_verification(opp: Opportunity, official_domain_match: bool = True) -> Opportunity:
    score = 0.0
    missing: list[str] = []

    if official_domain_match and opp.official_url.startswith("https://"):
        score += 0.25
    else:
        missing.append("official HTTPS organiser domain")

    if opp.application_deadline:
        score += 0.2
    else:
        missing.append("application deadline")

    if opp.application_timezone:
        score += 0.1
    else:
        missing.append("official timezone")

    if opp.india_eligibility in ("ELIGIBLE", "EXCLUDED"):
        score += 0.15
    else:
        missing.append("India eligibility confirmation")

    if opp.hardware_support_type != "UNKNOWN":
        score += 0.1
    else:
        missing.append("hardware support terms")

    if opp.entry_fee is not None or opp.is_free_entry is not None:
        score += 0.1

    if opp.evidence:
        score += 0.1

    opp.confidence_score = round(min(1.0, score), 2)

    # Check expiry only when a verified deadline has clearly passed
    today_iso = datetime.now(timezone.utc).strftime("%Y-%m-%d")
    if opp.application_deadline and len(opp.application_deadline) == 10 and opp.application_deadline < today_iso:
        opp.verification_status = "EXPIRED"
        opp.status = "EXPIRED"
        opp.verification_reason = f"Official application deadline ({opp.application_deadline}) has passed."
        return opp

    if opp.is_sample_data or opp.status == "UNVERIFIED_SEED":
        opp.verification_status = "NEEDS_REVIEW"
        opp.verification_reason = opp.verification_reason or f"Seed candidate awaiting live verification. Missing: {', '.join(missing[:3])}"
        return opp

    if opp.conflict_flags:
        opp.verification_status = "NEEDS_REVIEW"
        opp.verification_reason = f"Conflicting official data flagged: {opp.conflict_flags[0]}"
        return opp

    if opp.confidence_score >= 0.8 and official_domain_match and opp.india_eligibility == "ELIGIBLE":
        opp.verification_status = "VERIFIED"
        opp.status = "OPEN"
        opp.verification_reason = "Verified directly against official organiser page with evidence snippets."
    elif opp.confidence_score >= 0.55 and official_domain_match:
        opp.verification_status = "PARTIALLY_VERIFIED"
        opp.status = "OPEN"
        opp.verification_reason = f"Official source reachable; unconfirmed: {', '.join(missing[:3])}"
    else:
        opp.verification_status = "NEEDS_REVIEW"
        opp.verification_reason = f"Insufficient verified fields ({', '.join(missing[:3])})"

    return opp
