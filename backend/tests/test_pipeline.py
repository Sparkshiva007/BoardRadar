"""Unit tests for BoardRadar deterministic extraction, classification, dedup, verification & matching."""
from pathlib import Path
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from boardradar.classifier import classify_categories, should_exclude
from boardradar.dedup import detect_changes_and_conflicts, find_duplicate, title_similarity
from boardradar.extractors import (
    extract_deadline,
    extract_hardware_support,
    extract_india_eligibility,
    extract_prize_usd,
)
from boardradar.models import Opportunity
from boardradar.monitor import match_entity
from boardradar.verification import evaluate_verification


def test_deadline_and_timezone_extraction():
    iso, tz, ev = extract_deadline("Applications close. Deadline: March 15, 2027 11:59 PM AoE.")
    assert iso == "2027-03-15"
    assert tz == "AoE"
    assert ev is not None

    iso2, tz2, _ = extract_deadline("Registration closes: 2027-04-02 IST")
    assert iso2 == "2027-04-02"
    assert tz2 == "IST"


def test_india_eligibility_is_never_assumed():
    st, _ = extract_india_eligibility("Open worldwide to all electronics engineers.")
    assert st == "LIKELY_UNCONFIRMED"

    st_ok, _ = extract_india_eligibility("Open to undergraduate students including India.")
    assert st_ok == "ELIGIBLE"

    st_ex, _ = extract_india_eligibility("This contest excludes India residents.")
    assert st_ex == "EXCLUDED"


def test_hardware_support_classification_distinguishes_tiers():
    hw, req, _ = extract_hardware_support("Selected teams receive a free STM32 development kit.")
    assert hw == "FREE_AFTER_SELECTION"
    assert req is False

    hw2, req2, _ = extract_hardware_support("Purchase the board upfront for reimbursement after project submission.")
    assert hw2 == "PURCHASE_REBATE"
    assert req2 is True

    hw3, _, _ = extract_hardware_support("Waitlist available due to limited supply.")
    assert hw3 == "WAITLIST"

    hw4, _, _ = extract_hardware_support("Win a dev kit as the grand hardware prize.")
    assert hw4 == "HARDWARE_PRIZE_ONLY"


def test_exclusion_and_category_classification():
    ex, _ = should_exclude("Join our software-only hackathon with cash prizes!")
    assert ex is True

    ex2, _ = should_exclude("Enter our lucky draw random giveaway.")
    assert ex2 is True

    primary, cats = classify_categories("Design an STM32 PCB with KiCad and BLE sensor telemetry.")
    assert primary in ("PCB Design", "Embedded Systems")
    assert "PCB Design" in cats


def test_prize_extraction():
    label, val = extract_prize_usd("Grand prize pool of $15,000 in cash.")
    assert val == 15000.0
    assert "$15,000" in (label or "")

    # Regression: stray commas after currency markers must never raise ValueError
    assert extract_prize_usd("Supported in Rs., INR, and USD.") == (None, None)
    assert extract_prize_usd("Cost $, TBD") == (None, None)
    label_inr, val_inr = extract_prize_usd("Win ₹1,00,000 cash!")
    assert label_inr is not None and val_inr is not None and val_inr > 1000


def test_duplicate_and_deadline_change_detection():
    a = Opportunity(
        id="opp_1",
        title="Nordic Matter IoT Design Challenge 2027",
        organiser="Nordic",
        official_url="https://example.com/nordic-matter-2027/",
        application_deadline="2027-02-01",
        application_timezone="CET",
        india_eligibility="ELIGIBLE",
        verification_status="VERIFIED",
    )
    b = Opportunity(
        id="opp_2",
        title="Nordic Matter IoT Challenge 2027",
        organiser="Nordic",
        official_url="https://www.example.com/nordic-matter-2027",
        application_deadline="2027-02-15",
        application_timezone="CET",
        india_eligibility="ELIGIBLE",
        verification_status="VERIFIED",
    )
    assert title_similarity(a.title, b.title) >= 0.8
    assert find_duplicate(b, [a]) is a
    changes = detect_changes_and_conflicts(a, b, b.official_url)
    assert len(changes) == 1
    assert changes[0].previous_value.startswith("2027-02-01")
    assert changes[0].new_value.startswith("2027-02-15")
    assert len(b.conflict_flags) == 1


def test_different_competitions_sharing_hub_url_are_not_merged():
    a = Opportunity(id="h1", title="Renesas Emotion in Motion", organiser="Renesas", official_url="https://www.hackster.io/contests")
    b = Opportunity(id="h2", title="DEEPX Physical AI Challenge 2027", organiser="DEEPX", official_url="https://www.hackster.io/contests")
    assert find_duplicate(b, [a]) is None


def test_verification_never_promotes_seed_candidate():
    opp = Opportunity(
        id="seed_1",
        title="Unverified Seed Contest",
        organiser="Test",
        official_url="https://example.org/contest",
        is_sample_data=True,
        status="UNVERIFIED_SEED",
    )
    out = evaluate_verification(opp, official_domain_match=True)
    assert out.verification_status == "NEEDS_REVIEW"


def test_winner_and_shortlist_entity_matching():
    status, _ = match_entity(
        "Official Winners Announced! 1st place grand prize goes to Team VoltEdge (Project: SmartBMS).",
        team_name="VoltEdge",
    )
    assert status == "CONFIRMED_WIN"

    status_sl, _ = match_entity(
        "Shortlisted teams announced for hardware round: VoltEdge, AlphaLab.",
        team_name="VoltEdge",
    )
    assert status_sl == "CONFIRMED_SHORTLIST"

    status_amb, _ = match_entity(
        "Thank you to VoltEdge for participating in our community webinar.",
        team_name="VoltEdge",
    )
    assert status_amb == "POSSIBLE_MATCH"
