"""Structured opportunity, milestone, announcement, and change-history models."""
from __future__ import annotations

from dataclasses import asdict, dataclass, field
from typing import Any


@dataclass
class Milestone:
    id: str
    title: str
    milestone_type: str = "APPLICATION"
    date_iso: str = ""
    timezone: str | None = None
    source_url: str | None = None
    evidence: str | None = None
    confidence_score: float = 0.5
    last_verified: str | None = None
    is_verified: bool = False


@dataclass
class Opportunity:
    id: str
    title: str
    organiser: str
    official_url: str
    description: str = ""
    logo_url: str | None = None
    category: str = "Embedded Systems"
    categories: list[str] = field(default_factory=list)
    technologies: list[str] = field(default_factory=list)
    application_url: str | None = None
    rules_url: str | None = None
    results_url: str | None = None
    announcements_url: str | None = None
    eligibility: str | None = None
    india_eligibility: str = "UNKNOWN"
    student_eligibility: str = "UNKNOWN"
    team_size: str | None = None
    application_deadline: str | None = None
    application_timezone: str | None = None
    submission_deadline: str | None = None
    submission_timezone: str | None = None
    prizes: str | None = None
    prize_value_usd: float | None = None
    hardware_support_type: str = "UNKNOWN"
    hardware_details: str | None = None
    board_manufacturer: str | None = None
    board_name: str | None = None
    board_count_disclosed: int | None = None
    purchase_required: bool | None = None
    rebate_conditions: str | None = None
    shipping_conditions: str | None = None
    customs_conditions: str | None = None
    entry_fee: str | None = None
    is_free_entry: bool | None = None
    project_requirements: str | None = None
    selection_process: str | None = None
    event_format: str | None = None
    final_location: str | None = None
    travel_requirements: str | None = None
    verification_status: str = "NEEDS_REVIEW"
    verification_reason: str | None = None
    confidence_score: float = 0.0
    evidence: list[str] = field(default_factory=list)
    conflict_flags: list[str] = field(default_factory=list)
    first_discovered: str = ""
    last_verified: str | None = None
    status: str = "UNVERIFIED_SEED"
    is_sample_data: bool = False
    source_name: str | None = None
    milestones: list[Milestone] = field(default_factory=list)

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


@dataclass
class Announcement:
    id: str
    opportunity_id: str
    title: str
    summary: str
    announcement_type: str
    source_url: str
    evidence_snippet: str | None = None
    published_at_iso: str | None = None
    raw_text_for_matching: str | None = None
    is_complete_list: bool = False

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)


@dataclass
class ChangeRecord:
    opportunity_id: str
    field_name: str
    previous_value: str | None
    new_value: str | None
    source_url: str | None
    evidence: str | None
    detected_at: str

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)
