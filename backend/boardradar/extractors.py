"""Deterministic extraction of deadlines, timezones, eligibility, funding, hardware support, and prizes."""
from __future__ import annotations

import re
from datetime import datetime

MONTH_MAP = {
    "jan": 1, "january": 1,
    "feb": 2, "february": 2,
    "mar": 3, "march": 3,
    "apr": 4, "april": 4,
    "may": 5,
    "jun": 6, "june": 6,
    "jul": 7, "july": 7,
    "aug": 8, "august": 8,
    "sep": 9, "sept": 9, "september": 9,
    "oct": 10, "october": 10,
    "nov": 11, "november": 11,
    "dec": 12, "december": 12,
}

TIMEZONE_RE = re.compile(r"\b(UTC|GMT|IST|EST|EDT|PST|PDT|CST|CDT|CET|CEST|JST|KST|SGT|AoE|Asia/Kolkata)\b", re.I)

DEADLINE_PATTERNS = [
    re.compile(r"(?:deadline|closes?|ends?|submit by|due|registration closes?)[:\s]+([A-Za-z]{3,9}\s+\d{1,2},?\s+20\d{2})", re.I),
    re.compile(r"(?:deadline|closes?|ends?|submit by|due|registration closes?)[:\s]+(\d{1,2}\s+[A-Za-z]{3,9}\s+20\d{2})", re.I),
    re.compile(r"(?:deadline|closes?|ends?|submit by|due)[:\s]+(20\d{2}-\d{2}-\d{2})", re.I),
]

DATE_MDY_RE = re.compile(r"^([A-Za-z]{3,9})\s+(\d{1,2}),?\s+(20\d{2})$")
DATE_DMY_RE = re.compile(r"^(\d{1,2})\s+([A-Za-z]{3,9})\s+(20\d{2})$")
DATE_ISO_RE = re.compile(r"^(20\d{2})-(\d{2})-(\d{2})$")


def parse_date_to_iso(raw: str) -> str | None:
    cleaned = raw.strip()
    m = DATE_ISO_RE.match(cleaned)
    if m:
        return f"{m.group(1)}-{m.group(2)}-{m.group(3)}"
    m = DATE_MDY_RE.match(cleaned)
    if m and m.group(1).lower() in MONTH_MAP:
        return f"{int(m.group(3)):04d}-{MONTH_MAP[m.group(1).lower()]:02d}-{int(m.group(2)):02d}"
    m = DATE_DMY_RE.match(cleaned)
    if m and m.group(2).lower() in MONTH_MAP:
        return f"{int(m.group(3)):04d}-{MONTH_MAP[m.group(2).lower()]:02d}-{int(m.group(1)):02d}"
    return None


def extract_deadline(text: str) -> tuple[str | None, str | None, str | None]:
    """Returns (iso_date, timezone, evidence_snippet). Never invents missing dates."""
    for pat in DEADLINE_PATTERNS:
        m = pat.search(text)
        if m:
            iso = parse_date_to_iso(m.group(1))
            if iso:
                try:
                    datetime.strptime(iso, "%Y-%m-%d")
                except ValueError:
                    continue
                window = text[max(0, m.start() - 20):min(len(text), m.end() + 50)]
                tz_match = TIMEZONE_RE.search(window)
                tz = tz_match.group(1).upper() if tz_match else None
                if tz == "AOE":
                    tz = "AoE"
                elif tz == "ASIA/KOLKATA":
                    tz = "Asia/Kolkata"
                return iso, tz, window.strip()
    return None, None, None


def extract_india_eligibility(text: str) -> tuple[str, str | None]:
    """
    Strictly honest rule:
    Do NOT assume global contests accept India just because they don't exclude it.
    Returns (status, evidence_snippet).
    """
    low = text.lower()
    exclude_patterns = [
        r"excludes?\s+india",
        r"india\s+(?:is\s+)?not\s+eligible",
        r"residents?\s+of\s+(?:the\s+)?(?:united states|u\.s\.|us)\s+only",
        r"u\.s\.\s+citizens?\s+only",
        r"european union\s+(?:residents?\s+)?only",
    ]
    for pat in exclude_patterns:
        m = re.search(pat, low)
        if m:
            return "EXCLUDED", text[max(0, m.start() - 20):min(len(text), m.end() + 50)].strip()

    include_patterns = [
        r"\bindia\b.{0,30}\beligible\b",
        r"open to.{0,50}\bindia\b",
        r"worldwide.{0,30}including\s+india",
        r"indian\s+students?",
        r"ssn college|iit\s|nit\s|india chapter",
    ]
    for pat in include_patterns:
        m = re.search(pat, low)
        if m:
            return "ELIGIBLE", text[max(0, m.start() - 20):min(len(text), m.end() + 50)].strip()

    if any(tok in low for tok in ("worldwide", "open globally", "international participants", "all countries")):
        return "LIKELY_UNCONFIRMED", "Mentions worldwide/international — verify country exclusion list in official rules"

    return "UNKNOWN", None


def extract_student_eligibility(text: str) -> str:
    low = text.lower()
    if any(k in low for k in ("undergraduate", "b.tech", "b.e.", "bachelor")):
        return "UNDERGRADUATE"
    if any(k in low for k in ("university students", "college students", "all students", "student design")):
        return "ALL_STUDENTS"
    if any(k in low for k in ("open to all", "makers", "engineers worldwide")):
        return "OPEN"
    return "UNKNOWN"


def extract_hardware_support(text: str) -> tuple[str, bool | None, str | None]:
    """
    Returns (hardware_support_type, purchase_required, evidence_snippet).
    Never labels selective programmes as guaranteed free boards.
    """
    low = text.lower()
    if re.search(r"reimburs|rebate|refund.{0,20}purchase|purchase.{0,30}refund", low):
        return "PURCHASE_REBATE", True, "Mentions purchase-first reimbursement / rebate terms"
    if re.search(r"waitlist|limited supply.{0,20}wait", low):
        return "WAITLIST", None, "Mentions hardware waitlist or constrained allocation"
    if re.search(r"selected (?:teams|applicants|participants).{0,40}(?:free|receive|shipped|kit|board)", low):
        return "FREE_AFTER_SELECTION", False, "Hardware provided after proposal selection"
    if re.search(r"apply for (?:a )?(?:free )?(?:dev(?:elopment)? )?(?:kit|board)|hardware grant|sponsored kit", low):
        return "SELECTIVE_ASSISTANCE", False, "Selective hardware assistance / kit application"
    if re.search(r"free (?:dev(?:elopment)? )?(?:board|kit).{0,25}shipped|receive a free.{0,25}board", low):
        return "DIRECT_FREE", False, "Free development board shipped directly"
    if re.search(r"win (?:a )?(?:dev(?:elopment)? )?(?:board|kit)|hardware prize", low):
        return "HARDWARE_PRIZE_ONLY", None, "Hardware listed as prize only"
    if "no hardware provided" in low or "bring your own hardware" in low:
        return "NONE", None, "No hardware supplied by organiser"
    return "UNKNOWN", None, None


def extract_prize_usd(text: str) -> tuple[str | None, float | None]:
    m = re.search(r"\$\s?(\d[\d,]*(?:\.\d{1,2})?)", text)
    if m:
        raw_num = m.group(1).replace(",", "")
        try:
            val = float(raw_num)
            return f"${m.group(1)} (extracted)", val
        except ValueError:
            pass
    m_inr = re.search(r"(?:₹|INR|Rs\.?)\s?(\d[\d,]*)", text, re.I)
    if m_inr:
        raw_num = m_inr.group(1).replace(",", "")
        try:
            val_inr = float(raw_num)
            return f"₹{m_inr.group(1)} (extracted)", round(val_inr / 84.0, 2)
        except ValueError:
            pass
    return None, None


def extract_entry_fee(text: str) -> tuple[str | None, bool | None]:
    low = text.lower()
    if any(k in low for k in ("free to enter", "no entry fee", "free registration", "no registration fee")):
        return "Free", True
    m = re.search(r"(?:entry fee|registration fee)[:\s]+(\$\d+|₹\d+|€\d+)", text, re.I)
    if m:
        return m.group(1), False
    return None, None
