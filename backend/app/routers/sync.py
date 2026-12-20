"""Sync worker trigger and FCM reminder dispatch endpoints."""

from __future__ import annotations

import threading
import time
from fastapi import APIRouter, Depends, Query

from app.db.repository import NoticeRepository
from app.dependencies import get_repo, require_admin_key
from app.models.schemas import SyncSummary
from app.scraper.sync_worker import SyncWorker
from app.services.notifications import FCMNotifier

router = APIRouter(prefix="/api/v1/sync", tags=["Sync"])
_sync_lock = threading.Lock()
_last_trigger_ts = 0.0
_TRIGGER_COOLDOWN_SECONDS = 120.0


@router.post("/run", response_model=SyncSummary, dependencies=[Depends(require_admin_key)])
def trigger_sync(
    max_per_source: int = Query(default=40, ge=1, le=100),
    notify: bool = Query(default=True),
    repo: NoticeRepository = Depends(get_repo),
) -> SyncSummary:
    worker = SyncWorker(repo=repo)
    return worker.run_once(max_per_source=max_per_source, send_notifications=notify)


@router.post("/trigger")
def trigger_sync_async(
    repo: NoticeRepository = Depends(get_repo),
) -> dict[str, str]:
    """Rate-limited non-blocking live sync trigger for mobile pull-to-refresh."""
    global _last_trigger_ts
    now = time.monotonic()
    if now - _last_trigger_ts < _TRIGGER_COOLDOWN_SECONDS:
        return {"status": "cooldown_active"}
    if not _sync_lock.acquire(blocking=False):
        return {"status": "already_running"}

    _last_trigger_ts = now

    def _run() -> None:
        try:
            SyncWorker(repo=repo).run_once(max_per_source=40, send_notifications=True)
        finally:
            _sync_lock.release()

    threading.Thread(target=_run, daemon=True, name="manual-live-sync").start()
    return {"status": "started"}


@router.post("/reminders/dispatch", dependencies=[Depends(require_admin_key)])
def dispatch_deadline_reminders(
    within_days: int = Query(default=2, ge=1, le=7),
    repo: NoticeRepository = Depends(get_repo),
) -> dict:
    notifier = FCMNotifier()
    upcoming = repo.get_upcoming_deadline_notices(within_days=within_days)
    dispatched = [notifier.send_deadline_reminder(item) for item in upcoming]
    return {
        "count": len(dispatched),
        "within_days": within_days,
        "reminders": dispatched,
    }
