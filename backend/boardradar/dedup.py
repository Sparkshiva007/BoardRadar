"""Duplicate detection, deadline-change auditing, and conflict flagging."""
from __future__ import annotations

import re
import urllib.parse
from datetime import datetime, timezone

from .models import ChangeRecord, Opportunity


def canonical_url(url: str) -> str:
    parsed = urllib.parse.urlparse(url.strip())
    host = parsed.netloc.lower().removeprefix("www.")
    path = parsed.path.rstrip("/").lower()
    return f"{host}{path}"


def normalize_title(title: str) -> str:
    t = title.lower()
    t = re.sub(r"[^a-z0-9]+", " ", t).strip()
    t = re.sub(r"\b(the|challenge|competition|contest|design|20\d{2})\b", "", t)
    return re.sub(r"\s+", " ", t).strip()


def title_similarity(a: str, b: str) -> float:
    ta = set(normalize_title(a).split())
    tb = set(normalize_title(b).split())
    if not ta or not tb:
        return 0.0
    return len(ta & tb) / len(ta | tb)


HUB_PATHS = {"", "/", "/contests", "/challenges", "/challenges-projects/design-challenges", "/project/contest.html"}


def is_generic_hub_url(url: str) -> bool:
    parsed = urllib.parse.urlparse(url.strip())
    path = parsed.path.rstrip("/").lower()
    return path in HUB_PATHS


def find_duplicate(candidate: Opportunity, existing: list[Opportunity]) -> Opportunity | None:
    cand_url = canonical_url(candidate.official_url)
    cand_is_hub = is_generic_hub_url(candidate.official_url)
    for item in existing:
        if item.id == candidate.id:
            return item
        if not cand_is_hub and not is_generic_hub_url(item.official_url) and canonical_url(item.official_url) == cand_url:
            return item
        if title_similarity(candidate.title, item.title) >= 0.8:
            return item
    return None


def detect_changes_and_conflicts(
    previous: Opportunity,
    current: Opportunity,
    source_url: str,
) -> list[ChangeRecord]:
    now_iso = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    changes: list[ChangeRecord] = []

    if (
        previous.application_deadline
        and current.application_deadline
        and previous.application_deadline != current.application_deadline
    ):
        changes.append(
            ChangeRecord(
                opportunity_id=previous.id,
                field_name="application_deadline",
                previous_value=f"{previous.application_deadline} ({previous.application_timezone or 'TZ unconfirmed'})",
                new_value=f"{current.application_deadline} ({current.application_timezone or 'TZ unconfirmed'})",
                source_url=source_url,
                evidence=current.evidence[0] if current.evidence else None,
                detected_at=now_iso,
            )
        )
        flag = f"Application deadline shifted from {previous.application_deadline} to {current.application_deadline}"
        if flag not in current.conflict_flags:
            current.conflict_flags.append(flag)

    if (
        previous.submission_deadline
        and current.submission_deadline
        and previous.submission_deadline != current.submission_deadline
    ):
        changes.append(
            ChangeRecord(
                opportunity_id=previous.id,
                field_name="submission_deadline",
                previous_value=previous.submission_deadline,
                new_value=current.submission_deadline,
                source_url=source_url,
                evidence=current.evidence[0] if current.evidence else None,
                detected_at=now_iso,
            )
        )

    return changes
