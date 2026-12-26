"""End-to-end BoardRadar discovery, verification, change-history & JSON publishing pipeline."""
from __future__ import annotations

import argparse
import hashlib
import json
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

from .classifier import classify_categories, extract_technologies, is_hardware_relevant, should_exclude
from .dedup import detect_changes_and_conflicts, find_duplicate
from .extractors import (
    extract_deadline,
    extract_entry_fee,
    extract_hardware_support,
    extract_india_eligibility,
    extract_prize_usd,
    extract_student_eligibility,
)
from .fetchers import extract_html_metadata, parse_rss_or_atom, parse_sitemap_urls
from .models import ChangeRecord, Milestone, Opportunity
from .robots import PoliteFetcher
from .verification import evaluate_verification


def stable_id(prefix: str, value: str) -> str:
    digest = hashlib.sha256(value.encode("utf-8")).hexdigest()[:10]
    return f"{prefix}_{digest}"


def build_opportunity_from_text(
    title: str,
    url: str,
    organiser: str,
    text: str,
    source_name: str,
    today_iso: str,
    is_official: bool = True,
) -> Opportunity | None:
    combined = f"{title} {text}"
    excluded, _ = should_exclude(combined)
    if excluded or not is_hardware_relevant(combined):
        return None

    primary_cat, cats = classify_categories(combined)
    techs = extract_technologies(combined)
    deadline_iso, tz, dl_evidence = extract_deadline(combined)
    india_elig, elig_evidence = extract_india_eligibility(combined)
    if india_elig == "EXCLUDED":
        return None
    student_elig = extract_student_eligibility(combined)
    hw_type, purchase_req, hw_evidence = extract_hardware_support(combined)
    prizes, prize_usd = extract_prize_usd(combined)
    entry_fee, is_free_entry = extract_entry_fee(combined)

    evidence = [e for e in (dl_evidence, elig_evidence, hw_evidence) if e]
    opp = Opportunity(
        id=stable_id("opp", url),
        title=title.strip()[:160],
        organiser=organiser.strip()[:100],
        official_url=url.strip(),
        description=text.strip()[:500],
        category=primary_cat,
        categories=cats,
        technologies=techs,
        eligibility="Check official rules for exact country & university terms.",
        india_eligibility=india_elig,
        student_eligibility=student_elig,
        application_deadline=deadline_iso,
        application_timezone=tz,
        prizes=prizes,
        prize_value_usd=prize_usd,
        hardware_support_type=hw_type,
        purchase_required=purchase_req,
        entry_fee=entry_fee,
        is_free_entry=is_free_entry,
        verification_status="NEEDS_REVIEW",
        evidence=evidence,
        first_discovered=today_iso,
        last_verified=today_iso,
        status="OPEN",
        is_sample_data=False,
        source_name=source_name,
    )
    return evaluate_verification(opp, official_domain_match=is_official)


def load_json(path: Path, default: Any) -> Any:
    if not path.exists():
        return default
    return json.loads(path.read_text(encoding="utf-8"))


def save_json(path: Path, data: Any) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def run_pipeline(
    config_dir: Path,
    output_dir: Path,
    offline_only: bool = False,
) -> dict[str, int]:
    today_iso = datetime.now(timezone.utc).strftime("%Y-%m-%d")
    generated_at = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")

    sources_cfg = load_json(config_dir / "sources.json", {"sources": []})
    seed_cfg = load_json(config_dir / "seed_candidates.json", {"candidates": []})
    prev_feed = load_json(output_dir / "opportunities.json", {"opportunities": []})
    prev_history = load_json(output_dir / "change_history.json", {"changes": []})

    existing_opps: list[Opportunity] = []
    for item in prev_feed.get("opportunities", []):
        raw_ms = item.pop("milestones", []) or []
        ms_objs = [Milestone(**m) for m in raw_ms]
        opp_obj = Opportunity(**item)
        opp_obj.milestones = ms_objs
        existing_opps.append(opp_obj)

    # Ensure the 10 seed candidates exist as UNVERIFIED_SEED / NEEDS_REVIEW (never falsely active)
    for cand in seed_cfg.get("candidates", []):
        opp = Opportunity(
            id=cand["id"],
            title=cand["title"],
            organiser=cand["organiser"],
            official_url=cand["official_url"],
            description=cand.get("description", ""),
            category=cand.get("category", "Embedded Systems"),
            categories=cand.get("categories", [cand.get("category", "Embedded Systems")]),
            technologies=cand.get("technologies", []),
            india_eligibility=cand.get("india_eligibility", "UNKNOWN"),
            student_eligibility=cand.get("student_eligibility", "UNKNOWN"),
            hardware_support_type=cand.get("hardware_support_type", "UNKNOWN"),
            verification_status="NEEDS_REVIEW",
            verification_reason="Seed candidate awaiting live official-page verification.",
            confidence_score=0.25,
            evidence=["Seeded from project candidate list — recheck official page before treating as active."],
            first_discovered=today_iso,
            last_verified=None,
            status="UNVERIFIED_SEED",
            is_sample_data=True,
            source_name="Seed Candidate Registry",
        )
        if find_duplicate(opp, existing_opps) is None:
            existing_opps.append(opp)

    fetcher = PoliteFetcher(min_interval_seconds=2.0)
    changes: list[ChangeRecord] = []
    source_statuses: list[dict[str, Any]] = []

    for src in sources_cfg.get("sources", []):
        if not src.get("enabled", True):
            continue
        src_status = {
            "source_id": src["id"],
            "name": src["name"],
            "url": src["url"],
            "source_type": src.get("type", "HTML"),
            "last_status": "PENDING" if offline_only else "OK",
            "item_count": 0,
        }
        if offline_only:
            source_statuses.append(src_status)
            continue

        code, body, err = fetcher.fetch_text(src["url"])
        if err or not body:
            src_status["last_status"] = f"SKIPPED: {err or code}"
            source_statuses.append(src_status)
            continue

        discovered_count = 0
        stype = src.get("type", "HTML").upper()
        raw_items = []
        if stype in ("RSS", "ATOM"):
            raw_items = parse_rss_or_atom(body, src["name"])
        elif stype == "SITEMAP":
            for u in parse_sitemap_urls(body)[:10]:
                sc, page_body, perr = fetcher.fetch_text(u)
                if page_body and not perr:
                    raw_items.append(extract_html_metadata(page_body, u, src["name"]))
        else:
            raw_items = [extract_html_metadata(body, src["url"], src["name"])]

        for raw in raw_items:
            try:
                cand = build_opportunity_from_text(
                    title=raw.title,
                    url=raw.url,
                    organiser=src["name"],
                    text=raw.summary,
                    source_name=src["name"],
                    today_iso=today_iso,
                    is_official=src.get("is_official", True),
                )
            except Exception:
                continue
            if cand is None:
                continue
            dup = find_duplicate(cand, existing_opps)
            if dup is not None:
                changes.extend(detect_changes_and_conflicts(dup, cand, raw.url))
            else:
                existing_opps.append(cand)
                discovered_count += 1

        src_status["item_count"] = discovered_count
        source_statuses.append(src_status)

    verified_list = [o.to_dict() for o in existing_opps if o.verification_status in ("VERIFIED", "PARTIALLY_VERIFIED")]
    review_list = [o.to_dict() for o in existing_opps if o.verification_status == "NEEDS_REVIEW"]

    save_json(
        output_dir / "opportunities.json",
        {
            "schema_version": 2,
            "generated_at": generated_at,
            "is_sample_data": all(o.is_sample_data for o in existing_opps) if existing_opps else True,
            "opportunities": [o.to_dict() for o in existing_opps],
            "sources": source_statuses,
        },
    )
    save_json(
        output_dir / "review_queue.json",
        {
            "generated_at": generated_at,
            "count": len(review_list),
            "items": review_list,
        },
    )
    all_changes = prev_history.get("changes", []) + [c.to_dict() for c in changes]
    save_json(
        output_dir / "change_history.json",
        {"generated_at": generated_at, "changes": all_changes[-500:]},
    )

    if not (output_dir / "announcements.json").exists():
        save_json(
            output_dir / "announcements.json",
            {"generated_at": generated_at, "is_sample_data": True, "announcements": []},
        )

    return {
        "total": len(existing_opps),
        "verified_or_partial": len(verified_list),
        "needs_review": len(review_list),
        "changes_detected": len(changes),
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="BoardRadar deterministic discovery pipeline")
    parser.add_argument("--config-dir", type=Path, default=Path("backend/config"))
    parser.add_argument("--output-dir", type=Path, default=Path("data"))
    parser.add_argument("--offline", action="store_true", help="Skip HTTP fetches and validate/rebuild seed JSON")
    args = parser.parse_args()
    stats = run_pipeline(args.config_dir, args.output_dir, offline_only=args.offline)
    print(json.dumps(stats, indent=2))


if __name__ == "__main__":
    main()
