"""Base parser & normalization utilities for official government recruitment portals."""

from __future__ import annotations

import hashlib
import json
import re
import urllib.parse
import xml.etree.ElementTree as ET
from dataclasses import dataclass
from html.parser import HTMLParser
from typing import Iterable

from app.models.schemas import ImportantDates, NoticeCategory, NoticeCreate, TimelineStep
from app.services.notifications import build_fcm_topics


@dataclass
class PortalSource:
    name: str
    organization: str
    base_url: str
    feed_url: str
    source_type: str  # "rss" | "html" | "ssc_spa" | "rrb_spa"
    default_state: str = "All-India"
    link_keywords: tuple[str, ...] = ("recruitment", "admit", "result", "vacancy", "notice", "exam")
    url_keywords: tuple[str, ...] = ()
    exclude_keywords: tuple[str, ...] = ("tender", "contact", "about", "privacy", "gallery", "javascript:")
    render_js: bool = False
    max_items: int = 12


@dataclass
class RawNoticeItem:
    title: str
    url: str
    summary: str = ""


class _AnchorExtractor(HTMLParser):
    """Dependency-free HTML anchor extractor for official notice boards."""

    def __init__(self) -> None:
        super().__init__()
        self._in_a = False
        self._current_href = ""
        self._text_parts: list[str] = []
        self.links: list[tuple[str, str]] = []

    def handle_starttag(self, tag: str, attrs: list[tuple[str, str | None]]) -> None:
        if tag.lower() == "a":
            attr_map = dict(attrs)
            href = attr_map.get("href") or ""
            if href and not href.startswith(("#", "javascript:")):
                self._in_a = True
                self._current_href = href.strip()
                self._text_parts = []

    def handle_data(self, data: str) -> None:
        if self._in_a:
            self._text_parts.append(data)

    def handle_endtag(self, tag: str) -> None:
        if tag.lower() == "a" and self._in_a:
            text = " ".join(" ".join(self._text_parts).split())
            if text and len(text) >= 10:
                self.links.append((text, self._current_href))
            self._in_a = False
            self._current_href = ""
            self._text_parts = []


def slugify(text: str) -> str:
    slug = re.sub(r"[^a-z0-9]+", "-", text.lower()).strip("-")
    return slug[:90] or "notice"


def infer_category(title: str) -> NoticeCategory:
    t = title.lower()
    if any(
        k in t
        for k in (
            "admit card",
            "e-admit",
            "hall ticket",
            "call letter",
            "skill test",
            "दक्षता परीक्षा",
            "document verification",
            "physical efficiency test",
            "exam schedule",
            "to be held",
            "as per schedule",
        )
    ):
        return NoticeCategory.ADMIT_CARD
    if "answer key" in t or "response sheet" in t or "objection link" in t or "उत्तर कुंजी" in t:
        return NoticeCategory.ANSWER_KEY
    if any(
        k in t
        for k in (
            "result",
            "merit list",
            "cut off",
            "cutoff",
            "marks of recommended",
            "scores of",
            "score card",
            "scorecard",
            "selection panel",
            "provisional part panel",
            "provisional panel",
            "short-listed",
            "shortlisted",
            "tentative allocation",
        )
    ):
        return NoticeCategory.RESULT
    if "syllabus" in t or "exam pattern" in t:
        return NoticeCategory.SYLLABUS
    return NoticeCategory.LATEST_JOB


def _matches_any_token(text: str, word_tokens: tuple[str, ...], substring_tokens: tuple[str, ...] = ()) -> bool:
    for w in word_tokens:
        if re.search(rf"\b{re.escape(w)}\b", text):
            return True
    return any(s in text for s in substring_tokens)


def infer_qualifications(text: str) -> list[str]:
    t = text.lower()
    found: list[str] = []
    checks: list[tuple[str, tuple[str, ...], tuple[str, ...]]] = [
        (
            "10th",
            ("10th", "matric", "mts", "havaldar", "cgept", "level-1", "hvd-a", "lvd-a", "scd-a"),
            ("multi tasking", "high school", "home guard", "होमगार्ड्स", "act apprentice", "group -'d'", "group-d", "technician b", "sports quota"),
        ),
        (
            "12th",
            ("12th", "10+2", "chsl", "constable", "ldc", "nda"),
            ("inter level", "आरक्षी", "national defence academy", "stenographer", "typing", "sports quota", "group - 'c'"),
        ),
        (
            "ITI",
            ("iti",),
            ("act apprentice", "trade apprentice", "technician b", "technician", "driver", "चालक"),
        ),
        (
            "Diploma",
            ("diploma", "polytechnic"),
            ("technical assistant",),
        ),
        (
            "Engineering",
            ("b.tech", "b.e", "gate", "je", "aee"),
            ("engineering", "scientist/engineer", "junior engineer", "cyber security"),
        ),
        (
            "Graduate",
            ("graduate", "cgl", "upsc", "ibps", "po", "clerk", "csa", "cce", "cds", "apfc", "uda", "udc"),
            ("civil services", "sub inspector", "उपनिरीक्षक", "degree", "officer", "translator", "assistant section"),
        ),
    ]
    for label, word_tokens, sub_tokens in checks:
        if _matches_any_token(t, word_tokens, sub_tokens):
            found.append(label)
    return found or ["Graduate"]


def infer_state(text: str, default_state: str = "All-India") -> str:
    t = text.lower()
    state_map = {
        "Bihar": ("bihar", "bssc", "bpsc", "patna"),
        "Uttar Pradesh": ("uttar pradesh", "uppsc", "uppbpb", "upsssc", "lucknow"),
        "Jharkhand": ("jharkhand", "jssc", "jpsc", "ranchi"),
        "Rajasthan": ("rajasthan", "rpsc", "rsmssb"),
        "Madhya Pradesh": ("madhya pradesh", "mppsc", "mpesb"),
        "Maharashtra": ("maharashtra", "mpsc"),
        "Delhi": ("delhi", "dsssb"),
    }
    for state_name, keywords in state_map.items():
        if any(k in t for k in keywords):
            return state_name
    return default_state


def parse_rss_items(xml_text: str, base_url: str) -> list[RawNoticeItem]:
    root = ET.fromstring(xml_text)
    items: list[RawNoticeItem] = []

    # Support RSS <item> and Atom <entry>
    for item_el in root.findall(".//item"):
        title = (item_el.findtext("title") or "").strip()
        link = (item_el.findtext("link") or "").strip()
        desc = (item_el.findtext("description") or "").strip()
        if title and link:
            items.append(
                RawNoticeItem(
                    title=title,
                    url=urllib.parse.urljoin(base_url, link),
                    summary=re.sub(r"<[^>]+>", " ", desc).strip()[:400],
                )
            )

    if not items:
        ns = {"atom": "http://www.w3.org/2005/Atom"}
        for entry in root.findall(".//atom:entry", ns) + root.findall(".//entry"):
            title = (
                entry.findtext("atom:title", namespaces=ns)
                or entry.findtext("title")
                or ""
            ).strip()
            link_el = entry.find("atom:link", ns) or entry.find("link")
            href = (link_el.attrib.get("href") if link_el is not None else "") or ""
            summary = (
                entry.findtext("atom:summary", namespaces=ns)
                or entry.findtext("summary")
                or ""
            ).strip()
            if title and href:
                items.append(
                    RawNoticeItem(
                        title=title,
                        url=urllib.parse.urljoin(base_url, href),
                        summary=re.sub(r"<[^>]+>", " ", summary).strip()[:400],
                    )
                )
    return items


def parse_html_links(
    html_text: str,
    base_url: str,
    keywords: Iterable[str] = (),
    url_keywords: Iterable[str] = (),
    exclude_keywords: Iterable[str] = (),
) -> list[RawNoticeItem]:
    parser = _AnchorExtractor()
    parser.feed(html_text)
    kw_list = [k.lower() for k in keywords]
    url_kw_list = [k.lower() for k in url_keywords]
    excl_list = [k.lower() for k in exclude_keywords]

    results_by_url: dict[str, RawNoticeItem] = {}
    for text, href in parser.links:
        abs_url = urllib.parse.urljoin(base_url, href)
        low_text = text.lower()
        low_url = abs_url.lower()
        if excl_list and any(ex in low_text or ex in low_url for ex in excl_list):
            continue
        if kw_list and not any(k in low_text or k in low_url for k in kw_list):
            continue
        if url_kw_list and not any(uk in low_url for uk in url_kw_list):
            continue
        existing = results_by_url.get(abs_url)
        if existing is None or len(text) > len(existing.title):
            results_by_url[abs_url] = RawNoticeItem(title=text, url=abs_url)
    return list(results_by_url.values())


def parse_ssc_json_notices(json_text: str, base_url: str) -> list[RawNoticeItem]:
    """Parse SSC's official public JSON notice-board API response."""
    import html as html_lib

    payload = json.loads(json_text)
    rows = payload.get("data") or []
    items: list[RawNoticeItem] = []

    for row in rows:
        headline = html_lib.unescape(html_lib.unescape(str(row.get("headline") or "")))
        headline = headline.replace("\u2019", "'").replace("\u2018", "'").replace("\u201c", '"').replace("\u201d", '"')
        headline = " ".join(headline.split())
        if len(headline) < 10:
            continue

        attachments = row.get("attachments") or []
        target_url = urllib.parse.urljoin(base_url, "/home/notice-board")
        if attachments and isinstance(attachments, list):
            raw_path = str(attachments[0].get("path") or "").replace("\\", "/").lstrip("/")
            if raw_path:
                encoded_path = urllib.parse.quote(raw_path, safe="/")
                target_url = urllib.parse.urljoin(base_url, f"/api/attachment/{encoded_path}")

        created_at = str(row.get("createdAt") or "")[:10]
        summary = f"Published on {created_at} on SSC official Notice Board." if created_at else "Official notice published on SSC Notice Board."
        items.append(RawNoticeItem(title=headline, url=target_url, summary=summary))

    return items


def parse_ssc_notice_cards(html_text: str, base_url: str) -> list[RawNoticeItem]:
    """Extract live notices rendered inside SSC's Angular notice-board component."""
    import html as html_lib

    board_match = re.search(r"<app-notice-board-page.*?</app-notice-board-page>", html_text, re.S)
    scope = board_match.group(0) if board_match else html_text

    # Match each date block + notice text paragraph
    pattern = re.compile(
        r'class="year"[^>]*>\s*([A-Za-z]+)\s*</span>.*?'
        r'class="date"[^>]*>\s*(\d+)\s*</span>.*?'
        r'class="year"[^>]*>\s*(\d{4})\s*</span>.*?'
        r'<p[^>]*class="text"[^>]*>(.*?)</p>',
        re.S,
    )
    items: list[RawNoticeItem] = []
    seen_titles: set[str] = set()
    for month, day, year, raw_title in pattern.findall(scope):
        clean_title = html_lib.unescape(html_lib.unescape(re.sub(r"<[^>]+>", " ", raw_title)))
        clean_title = clean_title.replace("\u2019", "'").replace("\u2018", "'").replace("\u201c", '"').replace("\u201d", '"')
        clean_title = " ".join(clean_title.split())
        if len(clean_title) < 12 or clean_title in seen_titles:
            continue
        seen_titles.add(clean_title)
        items.append(
            RawNoticeItem(
                title=clean_title,
                url=urllib.parse.urljoin(base_url, "/home/notice-board"),
                summary=f"Published on {day} {month} {year} on SSC official Notice Board.",
            )
        )

    # Fallback if SSC template omits date spans
    if not items:
        for raw_title in re.findall(r'<p[^>]*class="text"[^>]*>(.*?)</p>', scope, re.S):
            clean_title = " ".join(html_lib.unescape(re.sub(r"<[^>]+>", " ", raw_title)).split())
            if len(clean_title) >= 15 and clean_title not in seen_titles:
                seen_titles.add(clean_title)
                items.append(
                    RawNoticeItem(
                        title=clean_title,
                        url=urllib.parse.urljoin(base_url, "/home/notice-board"),
                        summary="Official notice published on SSC Notice Board.",
                    )
                )
    return items


def parse_rrb_notice_items(html_text: str, base_url: str) -> list[RawNoticeItem]:
    """Extract live CEN recruitment notices rendered inside RRB's Angular portal."""
    import html as html_lib

    items: list[RawNoticeItem] = []
    seen: set[str] = set()

    for block in re.findall(r'class="notice-item[^"]*"[^>]*>(.*?)</div>', html_text, re.S):
        clean = " ".join(html_lib.unescape(re.sub(r"<[^>]+>", " ", block)).split())
        clean = clean.lstrip("🔔 ").strip()
        if len(clean) >= 10 and clean not in seen:
            seen.add(clean)
            items.append(
                RawNoticeItem(
                    title=clean,
                    url=base_url,
                    summary="Active CEN recruitment announcement on official RRB portal.",
                )
            )
    return items


def parse_rrb_whatsnew_json(json_text: str, base_url: str) -> list[RawNoticeItem]:
    """Parse https://api.recruitmentrrb.in/api/Advertisement/WhatsNew JSON response."""
    payload = json.loads(json_text)
    rows = payload.get("result") or []
    items: list[RawNoticeItem] = []
    for row in rows:
        title = str(
            row.get("title")
            or row.get("advertisementName")
            or row.get("description")
            or row.get("cenNumber")
            or ""
        ).strip()
        if len(title) < 8:
            continue
        link = str(row.get("pdfUrl") or row.get("url") or base_url).strip()
        items.append(
            RawNoticeItem(
                title=title,
                url=urllib.parse.urljoin(base_url, link),
                summary="Live recruitment notification from official RRB portal.",
            )
        )
    return items


def parse_rrb_chunk_notices(js_text: str, base_url: str) -> list[RawNoticeItem]:
    """Extract ticker notices embedded in rrbapply.gov.in Angular chunk when WhatsNew is empty."""
    items: list[RawNoticeItem] = []
    seen: set[str] = set()
    pattern = re.compile(
        r'text:"([^"]+)"\s*,\s*startDate:"([^"]*)"\s*,\s*endDate:"([^"]*)"',
        re.S,
    )
    for raw_text, start_dt, end_dt in pattern.findall(js_text):
        cleaned = re.sub(r"\\u\{[0-9a-fA-F]+\}", "", raw_text)
        cleaned = cleaned.encode("utf-8").decode("unicode_escape", errors="ignore")
        cleaned = cleaned.replace("\U0001f514", "").lstrip("🔔 ").strip()
        if len(cleaned) < 8 or cleaned in seen:
            continue
        seen.add(cleaned)
        window = f" ({start_dt} to {end_dt})" if start_dt and end_dt else ""
        items.append(
            RawNoticeItem(
                title=f"{cleaned}{window}",
                url=base_url,
                summary="Announcement from official RRB apply portal (rrbapply.gov.in).",
            )
        )
    return items


def normalize_raw_item(raw: RawNoticeItem, source: PortalSource) -> NoticeCreate:
    category = infer_category(raw.title)
    combined_text = f"{raw.title} {raw.summary} {source.organization}"
    qualifications = infer_qualifications(combined_text)
    state = infer_state(combined_text, default_state=source.default_state)
    unique_suffix = hashlib.sha1(f"{source.name}|{raw.url}|{raw.title}".encode("utf-8")).hexdigest()[:8]
    slug = f"{slugify(f'{source.name}-{raw.title}')[:75]}-{unique_suffix}"
    is_pdf = raw.url.lower().endswith(".pdf")

    return NoticeCreate(
        slug=slug,
        title=raw.title,
        organization=source.organization,
        category=category,
        state=state,
        qualifications=qualifications,
        summary=raw.summary or f"Official update published by {source.organization}.",
        important_dates=ImportantDates(),
        official_source_url=source.base_url,
        apply_url=None if is_pdf else raw.url,
        notification_pdf_url=raw.url if is_pdf else None,
        timeline_events=[
            TimelineStep(
                stage="Official Notice Published",
                status="active",
                date_label="Synced from portal",
            )
        ],
        fcm_topics=build_fcm_topics(state, qualifications, category.value),
    )
