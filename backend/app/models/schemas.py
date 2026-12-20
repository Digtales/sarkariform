"""Pydantic schemas for notices, timelines, toolkit tools, and sync operations."""

from __future__ import annotations

from datetime import date, datetime, timezone
from enum import Enum
from typing import Optional
from pydantic import BaseModel, Field


class NoticeCategory(str, Enum):
    LATEST_JOB = "latest_job"
    ADMIT_CARD = "admit_card"
    RESULT = "result"
    ANSWER_KEY = "answer_key"
    SYLLABUS = "syllabus"


class QualificationLevel(str, Enum):
    TENTH = "10th"
    TWELFTH = "12th"
    ITI = "ITI"
    DIPLOMA = "Diploma"
    GRADUATE = "Graduate"
    ENGINEERING = "Engineering"
    POST_GRADUATE = "Post Graduate"


class ImportantDates(BaseModel):
    apply_start: Optional[date] = None
    apply_end: Optional[date] = None
    fee_last_date: Optional[date] = None
    exam_date: Optional[str] = None
    admit_card_date: Optional[str] = None
    result_date: Optional[str] = None


class AgeLimitInfo(BaseModel):
    min_age: Optional[int] = None
    max_age: Optional[int] = None
    cutoff_date: Optional[date] = None
    relaxation_note: str = "Age relaxation extra as per official recruitment rules."


class TimelineStep(BaseModel):
    stage: str
    status: str = Field(description="upcoming | active | completed")
    date_label: Optional[str] = None


class AffiliateResource(BaseModel):
    title: str
    provider: str
    resource_type: str = Field(description="mock_test | book | course")
    url: str


class NoticeBase(BaseModel):
    slug: str
    title: str
    organization: str
    category: NoticeCategory
    state: str = "All-India"
    qualifications: list[str] = Field(default_factory=list)
    vacancies_count: Optional[int] = None
    summary: str = ""
    important_dates: ImportantDates = Field(default_factory=ImportantDates)
    age_limit: AgeLimitInfo = Field(default_factory=AgeLimitInfo)
    application_fee: str = "Check official notification"
    official_source_url: str
    apply_url: Optional[str] = None
    notification_pdf_url: Optional[str] = None
    syllabus_pdf_url: Optional[str] = None
    timeline_events: list[TimelineStep] = Field(default_factory=list)
    affiliate_resources: list[AffiliateResource] = Field(default_factory=list)
    fcm_topics: list[str] = Field(default_factory=list)
    disclaimer: str = (
        "Private informational app. Not affiliated with any Government entity. "
        "Verify all dates and eligibility on the official source website."
    )


class NoticeCreate(NoticeBase):
    content_hash: Optional[str] = None


class NoticeOut(NoticeBase):
    id: str
    content_hash: str
    created_at: datetime
    updated_at: datetime


class NoticeListResponse(BaseModel):
    items: list[NoticeOut]
    total: int
    page: int
    limit: int


class PhotoPreset(BaseModel):
    id: str
    exam_name: str
    doc_type: str = Field(description="photo | signature")
    min_kb: int
    max_kb: int
    width_px: int
    height_px: int
    dpi: int = 200
    notes: str


class AgeCheckRequest(BaseModel):
    date_of_birth: date
    cutoff_date: date
    min_age: Optional[int] = None
    max_age: Optional[int] = None


class AgeCheckResponse(BaseModel):
    years: int
    months: int
    days: int
    formatted: str
    is_eligible: Optional[bool] = None
    eligibility_reason: str


class SyncSummary(BaseModel):
    sources_checked: int
    inserted: int
    updated: int
    skipped_duplicates: int
    purged_expired: int = 0
    errors: list[str] = Field(default_factory=list)
    synced_at: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))


class FilterMetadata(BaseModel):
    states: list[str]
    qualifications: list[str]
    categories: list[dict[str, str]]
    legal_disclaimer: str
    play_store_url: str
