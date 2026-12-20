"""Periodic sync worker for scraping, deduplicating, saving, and notifying."""

from __future__ import annotations

import logging
import os
import shutil
import subprocess
from pathlib import Path
from typing import Callable

import requests
from requests.adapters import HTTPAdapter
from urllib3.util.retry import Retry

from app.config import settings
from app.db.repository import NoticeRepository
from app.models.schemas import SyncSummary
from app.scraper.base import (
    PortalSource,
    normalize_raw_item,
    parse_html_links,
    parse_rrb_notice_items,
    parse_rss_items,
    parse_ssc_json_notices,
    parse_ssc_notice_cards,
)
from app.scraper.sources import OFFICIAL_SOURCES
from app.services.notifications import FCMNotifier

logger = logging.getLogger(__name__)


def _find_headless_browser() -> str | None:
    candidates = [
        settings.chromium_path,
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
        "/usr/bin/chromium",
        "/usr/bin/chromium-browser",
        "/usr/bin/google-chrome",
        shutil.which("chromium") or "",
        shutil.which("chromium-browser") or "",
        shutil.which("google-chrome") or "",
        shutil.which("msedge") or "",
    ]
    for path in candidates:
        if path and Path(path).is_file():
            return path
    return None


def default_fetcher(url: str, render_js: bool = False) -> str:
    if render_js:
        browser = _find_headless_browser()
        if browser:
            cmd = [
                browser,
                "--headless=new",
                "--disable-gpu",
                "--disable-extensions",
                "--disable-background-networking",
                "--blink-settings=imagesEnabled=false",
                "--dump-dom",
                "--virtual-time-budget=5000",
            ]
            if os.name != "nt":
                cmd.extend(["--no-sandbox", "--disable-dev-shm-usage"])
            cmd.append(url)
            proc = subprocess.run(
                cmd,
                capture_output=True,
                text=True,
                encoding="utf-8",
                errors="ignore",
                timeout=25,
            )
            if proc.stdout and len(proc.stdout) > 500:
                return proc.stdout

    session = requests.Session()
    retries = Retry(total=3, backoff_factor=0.8, status_forcelist=(500, 502, 503, 504))
    session.mount("https://", HTTPAdapter(max_retries=retries))
    session.mount("http://", HTTPAdapter(max_retries=retries))
    resp = session.get(
        url,
        headers={
            "User-Agent": settings.scraper_user_agent,
            "Accept": "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
        },
        timeout=settings.scraper_timeout_seconds,
    )
    resp.raise_for_status()
    return resp.text


class SyncWorker:
    """Fetches official portals, deduplicates notices, upserts into DB, and triggers alerts."""

    def __init__(
        self,
        repo: NoticeRepository,
        notifier: FCMNotifier | None = None,
        sources: list[PortalSource] | None = None,
        fetcher: Callable[[str], str] | None = None,
    ) -> None:
        self.repo = repo
        self.notifier = notifier or FCMNotifier()
        self.sources = sources if sources is not None else OFFICIAL_SOURCES
        self.fetcher = fetcher

    def _fetch_source(self, source: PortalSource) -> str:
        if self.fetcher is not None:
            return self.fetcher(source.feed_url)
        return default_fetcher(source.feed_url, render_js=source.render_js)

    def run_once(self, max_per_source: int = 40, send_notifications: bool = True) -> SyncSummary:
        inserted = 0
        updated = 0
        skipped = 0
        errors: list[str] = []

        for source in self.sources:
            try:
                body = self._fetch_source(source)
                if source.source_type == "rss":
                    raw_items = parse_rss_items(body, source.base_url)
                elif source.source_type == "ssc_json":
                    raw_items = parse_ssc_json_notices(body, source.base_url)
                elif source.source_type == "ssc_spa":
                    raw_items = parse_ssc_notice_cards(body, source.base_url)
                elif source.source_type == "rrb_spa":
                    raw_items = parse_rrb_notice_items(body, source.base_url)
                else:
                    raw_items = parse_html_links(
                        body,
                        source.base_url,
                        keywords=source.link_keywords,
                        url_keywords=source.url_keywords,
                        exclude_keywords=source.exclude_keywords,
                    )

                limit = min(max_per_source, source.max_items)
                for raw in raw_items[:limit]:
                    notice_create = normalize_raw_item(raw, source)
                    status, saved = self.repo.upsert_notice(notice_create)
                    if status == "inserted":
                        inserted += 1
                        if send_notifications:
                            self.notifier.notify_new_notice(saved)
                    elif status == "updated":
                        updated += 1
                    else:
                        skipped += 1
            except Exception as exc:
                msg = f"{source.name}: {exc}"
                logger.warning("Sync error for %s", msg)
                errors.append(msg)

        return SyncSummary(
            sources_checked=len(self.sources),
            inserted=inserted,
            updated=updated,
            skipped_duplicates=skipped,
            errors=errors,
        )
