"""Shared FastAPI dependencies for repository access and admin authorization."""

from __future__ import annotations

import hmac
from typing import Optional

from fastapi import Header, HTTPException, Request

from app.config import settings
from app.db.repository import NoticeRepository


def get_repo(request: Request) -> NoticeRepository:
    return request.app.state.repo


def require_admin_key(
    x_admin_key: Optional[str] = Header(default=None, alias="X-Admin-Key"),
) -> None:
    expected = settings.admin_api_key.strip()
    if not expected:
        if settings.environment == "production":
            raise HTTPException(
                status_code=503,
                detail="ADMIN_API_KEY is required in production environment.",
            )
        return

    if not x_admin_key or not hmac.compare_digest(x_admin_key, expected):
        raise HTTPException(status_code=401, detail="Invalid or missing X-Admin-Key")
