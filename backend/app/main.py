"""FastAPI application entry point for SarkariForm backend."""

from __future__ import annotations

import logging
import os
import threading
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from app.config import settings
from app.db.repository import NoticeRepository, build_repository
from app.db.seed import seed_if_empty
from app.models.schemas import FilterMetadata
from app.routers import notices, sync, tools
from app.scraper.sync_worker import SyncWorker

logger = logging.getLogger(__name__)


def create_app(
    repo: NoticeRepository | None = None,
    seed_demo_data: bool | None = None,
    enable_scheduler: bool | None = None,
) -> FastAPI:
    should_seed = seed_demo_data if seed_demo_data is not None else settings.seed_demo_data
    should_schedule = (
        enable_scheduler
        if enable_scheduler is not None
        else settings.enable_background_sync
    )

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        active_repo = repo or build_repository()
        active_repo.init_schema()
        active_repo.purge_expired(settings.notice_retention_days)
        app.state.repo = active_repo
        if should_seed:
            seeded = seed_if_empty(active_repo)
            if seeded:
                logger.info("Seeded %d initial notices.", seeded)

        stop_event = threading.Event()
        thread: threading.Thread | None = None

        if should_schedule:
            interval_sec = max(settings.sync_interval_minutes, 5) * 60

            def _loop() -> None:
                # Run an immediate live sync on startup so real portal notices populate quickly
                try:
                    SyncWorker(repo=active_repo).run_once(send_notifications=False)
                except Exception as exc:
                    logger.warning("Initial background sync failed: %s", exc)
                while not stop_event.wait(interval_sec):
                    try:
                        SyncWorker(repo=active_repo).run_once()
                    except Exception as exc:
                        logger.warning("Background sync failed: %s", exc)

            thread = threading.Thread(target=_loop, daemon=True, name="sarkari-sync-cron")
            thread.start()

        try:
            yield
        finally:
            stop_event.set()
            if thread and thread.is_alive():
                thread.join(timeout=2)
            active_repo.close()

    app = FastAPI(
        title="SarkariForm & Job Alert API",
        version="1.0.0",
        description=(
            "Personalized Sarkari Naukri, Admit Card, Result & Built-in Form Toolkit API. "
            "Private informational service; not affiliated with any Government entity."
        ),
        lifespan=lifespan,
    )

    allowed_origins = [
        origin.strip()
        for origin in settings.cors_origins.split(",")
        if origin.strip()
    ] or ["*"]

    app.add_middleware(
        CORSMiddleware,
        allow_origins=allowed_origins,
        allow_credentials=False,
        allow_methods=["*"],
        allow_headers=["*"],
    )

    app.include_router(notices.router)
    app.include_router(tools.router)
    app.include_router(sync.router)

    @app.get("/health", tags=["System"])
    def health_check() -> dict[str, str]:
        db_mode = "mongodb" if settings.database_backend.startswith("mongodb") and settings.mongodb_uri else "sqlite"
        return {"status": "ok", "database_backend": db_mode}

    @app.get("/api/v1/meta/filters", response_model=FilterMetadata, tags=["System"])
    def get_filter_metadata() -> FilterMetadata:
        return FilterMetadata(
            states=[
                "All-India",
                "Bihar",
                "Uttar Pradesh",
                "Jharkhand",
                "Rajasthan",
                "Madhya Pradesh",
                "Maharashtra",
                "Delhi",
            ],
            qualifications=["10th", "12th", "ITI", "Diploma", "Graduate", "Engineering"],
            categories=[
                {"key": "latest_job", "label": "Latest Jobs"},
                {"key": "admit_card", "label": "Admit Cards"},
                {"key": "result", "label": "Results"},
                {"key": "answer_key", "label": "Answer Keys"},
                {"key": "syllabus", "label": "Syllabus"},
            ],
            legal_disclaimer=settings.legal_disclaimer,
            play_store_url=settings.play_store_url,
        )

    return app


app = create_app()
