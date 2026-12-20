"""Application configuration loaded from environment variables."""

from __future__ import annotations

import os
from dataclasses import dataclass
from pathlib import Path
from dotenv import load_dotenv

BASE_DIR = Path(__file__).resolve().parent.parent
load_dotenv(BASE_DIR / ".env")


@dataclass(frozen=True)
class Settings:
    database_backend: str = os.getenv("DATABASE_BACKEND", "sqlite").lower()
    sqlite_path: str = os.getenv("SQLITE_PATH", str(BASE_DIR / "sarkari_form.db"))
    mongodb_uri: str = os.getenv("MONGODB_URI", "")
    mongodb_db_name: str = os.getenv("MONGODB_DB_NAME", "sarkari_form")

    sync_interval_minutes: int = int(os.getenv("SYNC_INTERVAL_MINUTES", "30"))
    notice_retention_days: int = int(os.getenv("NOTICE_RETENTION_DAYS", "30"))
    scraper_timeout_seconds: int = int(os.getenv("SCRAPER_TIMEOUT_SECONDS", "15"))
    scraper_user_agent: str = os.getenv(
        "SCRAPER_USER_AGENT",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
    )
    seed_demo_data: bool = os.getenv("SEED_DEMO_DATA", "false").lower() == "true"
    enable_background_sync: bool = os.getenv("ENABLE_BACKGROUND_SYNC", "true").lower() == "true"

    fcm_enabled: bool = os.getenv("FCM_ENABLED", "false").lower() == "true"
    fcm_credentials_path: str = os.getenv("FCM_CREDENTIALS_PATH", "")

    play_store_url: str = os.getenv(
        "PLAY_STORE_URL",
        "https://play.google.com/store/apps/details?id=com.sarkariform.app",
    )
    legal_disclaimer: str = os.getenv(
        "LEGAL_DISCLAIMER",
        "Private informational app. Not affiliated with any Government entity. "
        "Always verify details from the official source link provided below.",
    )
    environment: str = os.getenv("ENVIRONMENT", "development").lower()
    admin_api_key: str = os.getenv("ADMIN_API_KEY", "")
    cors_origins: str = os.getenv("CORS_ORIGINS", "*")
    chromium_path: str = os.getenv("CHROMIUM_PATH", "")


settings = Settings()
