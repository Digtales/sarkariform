"""Seed data for local testing and first-boot populated feeds."""

from __future__ import annotations

from datetime import date, timedelta

from app.db.repository import NoticeRepository
from app.models.schemas import (
    AffiliateResource,
    AgeLimitInfo,
    ImportantDates,
    NoticeCategory,
    NoticeCreate,
    TimelineStep,
)
from app.services.notifications import build_fcm_topics


def build_seed_notices(reference_date: date | None = None) -> list[NoticeCreate]:
    today = reference_date or date.today()

    raw_items = [
        NoticeCreate(
            slug="ssc-chsl-2026-recruitment",
            title="SSC CHSL (10+2) Recruitment 2026",
            organization="Staff Selection Commission (SSC)",
            category=NoticeCategory.LATEST_JOB,
            state="All-India",
            qualifications=["12th"],
            vacancies_count=3712,
            summary="Combined Higher Secondary Level (LDC, JSA, DEO) recruitment across central ministries.",
            important_dates=ImportantDates(
                apply_start=today - timedelta(days=14),
                apply_end=today + timedelta(days=2),
                fee_last_date=today + timedelta(days=3),
                exam_date="Tier-I: Next Month (Tentative)",
            ),
            age_limit=AgeLimitInfo(
                min_age=18,
                max_age=27,
                cutoff_date=date(today.year, 8, 1),
                relaxation_note="OBC +3 yrs, SC/ST +5 yrs as per SSC rules.",
            ),
            application_fee="Gen/OBC/EWS: ₹100 | SC/ST/Women/PwBD: ₹0",
            official_source_url="https://ssc.gov.in",
            apply_url="https://ssc.gov.in/portal/apply",
            notification_pdf_url="https://ssc.gov.in/api/attachment/chsl-notice.pdf",
            syllabus_pdf_url="https://ssc.gov.in/api/attachment/chsl-syllabus.pdf",
            timeline_events=[
                TimelineStep(stage="Application Open", status="active", date_label="Closing in 2 days"),
                TimelineStep(stage="Admit Card", status="upcoming", date_label="7 days before exam"),
                TimelineStep(stage="Tier-I CBT Exam", status="upcoming", date_label="Tentative"),
                TimelineStep(stage="Result", status="upcoming", date_label="TBA"),
            ],
            affiliate_resources=[
                AffiliateResource(
                    title="SSC CHSL Full Mock Test Series",
                    provider="Testbook",
                    resource_type="mock_test",
                    url="https://testbook.com/ssc-chsl",
                ),
                AffiliateResource(
                    title="SSC CHSL Chapterwise Solved Papers (Hindi/Eng)",
                    provider="Amazon Associates",
                    resource_type="book",
                    url="https://www.amazon.in/s?k=ssc+chsl+book",
                ),
            ],
        ),
        NoticeCreate(
            slug="rrb-alp-technician-iti-2026",
            title="RRB Assistant Loco Pilot & Technician Bharti 2026",
            organization="Railway Recruitment Board (RRB)",
            category=NoticeCategory.LATEST_JOB,
            state="All-India",
            qualifications=["10th", "ITI", "Diploma", "Engineering"],
            vacancies_count=9144,
            summary="Indian Railways recruitment for ALP and Grade-III Technicians across all zones.",
            important_dates=ImportantDates(
                apply_start=today - timedelta(days=5),
                apply_end=today + timedelta(days=18),
                fee_last_date=today + timedelta(days=18),
                exam_date="CBT-1 Scheduled Q3",
            ),
            age_limit=AgeLimitInfo(
                min_age=18,
                max_age=30,
                cutoff_date=date(today.year, 7, 1),
                relaxation_note="OBC +3 yrs, SC/ST +5 yrs.",
            ),
            application_fee="Gen/OBC: ₹500 (₹400 refunded after CBT-1) | SC/ST/Women: ₹250",
            official_source_url="https://www.rrbapply.gov.in",
            apply_url="https://www.rrbapply.gov.in",
            notification_pdf_url="https://indianrailways.gov.in/rrb-alp-notice.pdf",
            timeline_events=[
                TimelineStep(stage="Application Open", status="active", date_label="18 days left"),
                TimelineStep(stage="Exam City Slip", status="upcoming", date_label="10 days before CBT"),
                TimelineStep(stage="CBT-1 Exam", status="upcoming", date_label="Q3"),
                TimelineStep(stage="Result", status="upcoming", date_label="TBA"),
            ],
            affiliate_resources=[
                AffiliateResource(
                    title="RRB ALP & Technician Trade Test Pack",
                    provider="Adda247",
                    resource_type="course",
                    url="https://www.adda247.com/rrb-alp",
                ),
            ],
        ),
        NoticeCreate(
            slug="bihar-ssc-inter-level-2026",
            title="BSSC 2nd Inter Level (10+2) Combined Vacancy",
            organization="Bihar Staff Selection Commission (BSSC)",
            category=NoticeCategory.LATEST_JOB,
            state="Bihar",
            qualifications=["12th"],
            vacancies_count=12199,
            summary="State clerical, revenue clerk, and panchayat secretary posts across Bihar districts.",
            important_dates=ImportantDates(
                apply_start=today - timedelta(days=10),
                apply_end=today + timedelta(days=1),
                fee_last_date=today + timedelta(days=1),
                exam_date="Prelims Next Quarter",
            ),
            age_limit=AgeLimitInfo(
                min_age=18,
                max_age=37,
                cutoff_date=date(today.year, 8, 1),
                relaxation_note="Bihar BC/EBC Male: 40 yrs, Female: 40 yrs, SC/ST: 42 yrs.",
            ),
            application_fee="Gen/BC/EBC: ₹540 | SC/ST/Bihar Women: ₹135",
            official_source_url="https://bssc.bihar.gov.in",
            apply_url="https://bssc.bihar.gov.in/NoticeBoard.htm",
            notification_pdf_url="https://bssc.bihar.gov.in/NoticeBoard.htm",
            timeline_events=[
                TimelineStep(stage="Application Open", status="active", date_label="Last day tomorrow"),
                TimelineStep(stage="Admit Card", status="upcoming", date_label="TBA"),
                TimelineStep(stage="Prelims Exam", status="upcoming", date_label="Next Quarter"),
                TimelineStep(stage="Result", status="upcoming", date_label="TBA"),
            ],
        ),
        NoticeCreate(
            slug="up-police-constable-admit-card",
            title="UP Police Constable Re-Exam Admit Card 2026",
            organization="UPPRPB",
            category=NoticeCategory.ADMIT_CARD,
            state="Uttar Pradesh",
            qualifications=["12th"],
            vacancies_count=60244,
            summary="Download UP Police Sipahi Bharti city intimation and hall ticket.",
            important_dates=ImportantDates(
                exam_date="23, 24, 25, 30, 31 August",
                admit_card_date="Released (3 days before exam date)",
            ),
            age_limit=AgeLimitInfo(min_age=18, max_age=25),
            application_fee="Admit Card Download Free",
            official_source_url="https://uppbpb.gov.in",
            apply_url="https://uppbpb.gov.in/Notice",
            notification_pdf_url="https://uppbpb.gov.in/admit-card-guidelines.pdf",
            timeline_events=[
                TimelineStep(stage="Application Closed", status="completed"),
                TimelineStep(stage="Admit Card Released", status="active", date_label="Available now"),
                TimelineStep(stage="OMR Exam", status="upcoming", date_label="Scheduled"),
                TimelineStep(stage="Result", status="upcoming"),
            ],
        ),
        NoticeCreate(
            slug="jssc-cgl-graduate-admit-card",
            title="JSSC CGL (JGGLCCE) Admit Card & Exam Schedule",
            organization="Jharkhand Staff Selection Commission (JSSC)",
            category=NoticeCategory.ADMIT_CARD,
            state="Jharkhand",
            qualifications=["Graduate"],
            vacancies_count=2025,
            summary="Jharkhand General Graduate Level Combined Competitive Exam admit card notice.",
            important_dates=ImportantDates(
                exam_date="21 & 22 September",
                admit_card_date="Released",
            ),
            age_limit=AgeLimitInfo(min_age=21, max_age=35),
            official_source_url="https://jssc.nic.in",
            apply_url="https://jssc.nic.in/notices/admit-card",
            timeline_events=[
                TimelineStep(stage="Application Closed", status="completed"),
                TimelineStep(stage="Admit Card Released", status="active", date_label="Live"),
                TimelineStep(stage="Exam", status="upcoming"),
            ],
        ),
        NoticeCreate(
            slug="upsc-cse-prelims-result-2026",
            title="UPSC Civil Services (IAS / IPS) Prelims Result 2026",
            organization="Union Public Service Commission (UPSC)",
            category=NoticeCategory.RESULT,
            state="All-India",
            qualifications=["Graduate", "Engineering"],
            vacancies_count=1056,
            summary="Roll-number wise list of candidates qualified for UPSC CSE Mains examination.",
            important_dates=ImportantDates(
                result_date="Declared",
                exam_date="Mains Scheduled September",
            ),
            age_limit=AgeLimitInfo(min_age=21, max_age=32),
            official_source_url="https://upsc.gov.in",
            notification_pdf_url="https://upsc.gov.in/sites/default/files/WR-CSP-Result.pdf",
            timeline_events=[
                TimelineStep(stage="Prelims Exam", status="completed"),
                TimelineStep(stage="Prelims Result", status="completed", date_label="Declared"),
                TimelineStep(stage="Mains DAF", status="active"),
            ],
        ),
        NoticeCreate(
            slug="ibps-po-mt-xiv-vacancy",
            title="IBPS PO / Management Trainee Recruitment",
            organization="Institute of Banking Personnel Selection (IBPS)",
            category=NoticeCategory.LATEST_JOB,
            state="All-India",
            qualifications=["Graduate"],
            vacancies_count=4455,
            summary="Common Recruitment Process for Probationary Officers across participating public sector banks.",
            important_dates=ImportantDates(
                apply_start=today - timedelta(days=3),
                apply_end=today + timedelta(days=20),
                exam_date="Prelims October | Mains November",
            ),
            age_limit=AgeLimitInfo(
                min_age=20,
                max_age=30,
                cutoff_date=date(today.year, 8, 1),
            ),
            application_fee="Gen/OBC/EWS: ₹850 | SC/ST/PwBD: ₹175",
            official_source_url="https://www.ibps.in",
            apply_url="https://ibpsonline.ibps.in",
            timeline_events=[
                TimelineStep(stage="Application Open", status="active", date_label="20 days left"),
                TimelineStep(stage="Prelims Call Letter", status="upcoming"),
                TimelineStep(stage="Prelims Exam", status="upcoming"),
            ],
        ),
        NoticeCreate(
            slug="ssc-mts-havaldar-answer-key",
            title="SSC MTS & Havaldar Official Answer Key",
            organization="Staff Selection Commission (SSC)",
            category=NoticeCategory.ANSWER_KEY,
            state="All-India",
            qualifications=["10th"],
            vacancies_count=9583,
            summary="Tentative answer key and response sheet objection window for MTS & Havaldar.",
            important_dates=ImportantDates(
                apply_end=today + timedelta(days=4),
                result_date="After Objection Review",
            ),
            official_source_url="https://ssc.gov.in",
            apply_url="https://ssc.gov.in/answer-key",
            timeline_events=[
                TimelineStep(stage="CBT Exam", status="completed"),
                TimelineStep(stage="Answer Key Objection", status="active", date_label="4 days left"),
                TimelineStep(stage="Final Result", status="upcoming"),
            ],
        ),
    ]

    for item in raw_items:
        item.fcm_topics = build_fcm_topics(item.state, item.qualifications, item.category.value)
    return raw_items


def seed_if_empty(repo: NoticeRepository) -> int:
    if repo.count_all() > 0:
        return 0
    inserted = 0
    for item in build_seed_notices():
        status, _ = repo.upsert_notice(item)
        if status == "inserted":
            inserted += 1
    return inserted
