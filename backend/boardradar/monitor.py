"""Official announcement classification and team/project winner entity matcher."""
from __future__ import annotations

import re

ANNOUNCEMENT_TYPES = [
    ("WINNER_LIST", ["winners announced", "winning teams", "congratulations to the winners", "grand prize winner", "1st place"]),
    ("SHORTLIST", ["shortlisted", "shortlist announced", "selected teams", "advance to the next round"]),
    ("FINALIST", ["finalists announced", "finalist teams", "grand finale lineup"]),
    ("DEADLINE_EXTENSION", ["deadline extended", "extended until", "new deadline", "extension"]),
    ("RULE_CHANGE", ["rules updated", "amended rules", "updated eligibility"]),
    ("HARDWARE_UPDATE", ["boards shipped", "kits dispatched", "hardware shipment"]),
    ("RESULTS", ["results announced", "competition results", "official results"]),
]


def classify_announcement(text: str) -> str:
    low = text.lower()
    for ann_type, keywords in ANNOUNCEMENT_TYPES:
        if any(k in low for k in keywords):
            return ann_type
    return "GENERAL"


def match_entity(text: str, team_name: str = "", project_name: str = "", app_code: str = "") -> tuple[str, str]:
    """
    Mirrors the Android WinnerMatcher logic for offline pipeline checks.
    Returns (CONFIRMED_WIN | CONFIRMED_SHORTLIST | POSSIBLE_MATCH | NONE, reason).
    """
    norm_text = re.sub(r"[^a-z0-9]+", " ", text.lower()).strip()
    ann_type = classify_announcement(text)

    hits: list[str] = []
    for label, val in (("application ID", app_code), ("team", team_name), ("project", project_name)):
        nv = re.sub(r"[^a-z0-9]+", " ", val.lower()).strip()
        if len(nv) >= 3 and re.search(rf"(?<![a-z0-9]){re.escape(nv)}(?![a-z0-9])", norm_text):
            hits.append(f'{label} "{val}"')

    if not hits:
        return "NONE", "No matching team, project, or application ID found"

    if ann_type in ("WINNER_LIST", "RESULTS") and any(k in norm_text for k in ("winner", "1st place", "first place", "grand prize", "champion")):
        return "CONFIRMED_WIN", f"Matched {', '.join(hits)} in official winner announcement"
    if ann_type in ("SHORTLIST", "FINALIST"):
        return "CONFIRMED_SHORTLIST", f"Matched {', '.join(hits)} in official shortlist update"
    return "POSSIBLE_MATCH", f"Possible match for {', '.join(hits)} — manual verification required"
