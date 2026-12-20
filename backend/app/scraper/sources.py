"""Configured official government portals & notice boards."""

from __future__ import annotations

from app.scraper.base import PortalSource

OFFICIAL_SOURCES: list[PortalSource] = [
    PortalSource(
        name="ssc",
        organization="Staff Selection Commission (SSC)",
        base_url="https://ssc.gov.in",
        feed_url=(
            "https://ssc.gov.in/api/general-website/portal/notice-boards"
            "?page=1&limit=15&contentType=notice-boards&key=createdAt&order=DESC"
            "&isAttachment=true&language=english"
            "&attributes=id,headline,examId,contentType,startDate,endDate,language,createdAt"
        ),
        source_type="ssc_json",
        default_state="All-India",
        render_js=False,
        max_items=15,
    ),
    PortalSource(
        name="rrb",
        organization="Railway Recruitment Board (RRB)",
        base_url="https://www.rrbapply.gov.in",
        feed_url="https://api.recruitmentrrb.in/api/Advertisement/WhatsNew",
        source_type="rrb_api",
        default_state="All-India",
        render_js=False,
    ),
    PortalSource(
        name="ibps",
        organization="Institute of Banking Personnel Selection (IBPS)",
        base_url="https://www.ibps.in",
        feed_url="https://www.ibps.in",
        source_type="html",
        default_state="All-India",
        link_keywords=("call letter", "admit", "hall ticket", "registration from", "result", "scores", "crp-"),
        exclude_keywords=(
            "tender",
            "contact",
            "about",
            "privacy",
            "gallery",
            "javascript:",
            "training for interviewing",
            "personnel selection services",
        ),
    ),
    PortalSource(
        name="upsc",
        organization="Union Public Service Commission (UPSC)",
        base_url="https://upsc.gov.in",
        feed_url="https://upsc.gov.in/whats-new",
        source_type="html",
        default_state="All-India",
        link_keywords=("examination", "notification", "result", "admit", "recruitment"),
        url_keywords=("latest-updates/", ".pdf"),
    ),
    PortalSource(
        name="bpsc",
        organization="Bihar Public Service Commission (BPSC)",
        base_url="https://bpsc.bihar.gov.in",
        feed_url="https://bpsc.bihar.gov.in",
        source_type="html",
        default_state="Bihar",
        link_keywords=("notice", "exam", "result", "admit", "post", "recruitment"),
        url_keywords=(".pdf", "notices/"),
    ),
    PortalSource(
        name="uppbpb",
        organization="Uttar Pradesh Police Recruitment & Promotion Board (UPPRPB)",
        base_url="https://uppbpb.gov.in",
        feed_url="https://uppbpb.gov.in/",
        source_type="html",
        default_state="Uttar Pradesh",
        link_keywords=("notice", "constable", "पुलिस", "विज्ञप्ति", "भर्ती", "exam"),
        url_keywords=(".pdf",),
    ),
    PortalSource(
        name="isro",
        organization="Indian Space Research Organisation (ISRO)",
        base_url="https://www.isro.gov.in",
        feed_url="https://www.isro.gov.in/Careers.html",
        source_type="html",
        default_state="All-India",
        link_keywords=("advt", "recruit", "technician", "technical assistant", "engineer", "answer key", "response sheet", "selection panel"),
    ),
    PortalSource(
        name="rrcer",
        organization="Railway Recruitment Cell (RRC Eastern Railway)",
        base_url="https://www.rrcer.org",
        feed_url="https://www.rrcer.org/notice_board.html",
        source_type="html",
        default_state="All-India",
        link_keywords=("2026-27", "2026", "2025"),
        url_keywords=("2026", "2025", "cen", "apprentice", "sports"),
        exclude_keywords=("2018", "2019", "2020", "2021", "2022", "2023", "tender", "contact"),
        max_items=8,
    ),
]
