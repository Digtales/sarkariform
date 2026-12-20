"""Vacancy, Admit Card, Result, Answer Key & Reminder endpoints."""

from __future__ import annotations

from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query

from app.db.repository import NoticeRepository
from app.dependencies import get_repo, require_admin_key
from app.models.schemas import NoticeCreate, NoticeListResponse, NoticeOut

router = APIRouter(prefix="/api/v1/notices", tags=["Notices"])


@router.get("", response_model=NoticeListResponse)
def list_notices(
    state: Optional[str] = Query(default=None, description="e.g. Bihar, Jharkhand, Uttar Pradesh, All-India"),
    qualification: Optional[str] = Query(default=None, description="e.g. 10th, 12th, ITI, Graduate, Engineering"),
    category: Optional[str] = Query(default=None, description="latest_job | admit_card | result | answer_key | syllabus"),
    q: Optional[str] = Query(default=None, description="Search keyword"),
    only_active: bool = Query(default=False),
    page: int = Query(default=1, ge=1),
    limit: int = Query(default=20, ge=1, le=100),
    repo: NoticeRepository = Depends(get_repo),
) -> NoticeListResponse:
    items, total = repo.list_notices(
        state=state,
        qualification=qualification,
        category=category,
        q=q,
        only_active=only_active,
        page=page,
        limit=limit,
    )
    return NoticeListResponse(items=items, total=total, page=page, limit=limit)


@router.get("/reminders/upcoming", response_model=list[NoticeOut])
def upcoming_deadline_reminders(
    within_days: int = Query(default=2, ge=1, le=14),
    repo: NoticeRepository = Depends(get_repo),
) -> list[NoticeOut]:
    return repo.get_upcoming_deadline_notices(within_days=within_days)


@router.get("/{notice_id}", response_model=NoticeOut)
def get_notice_detail(
    notice_id: str,
    repo: NoticeRepository = Depends(get_repo),
) -> NoticeOut:
    notice = repo.get_notice(notice_id)
    if not notice:
        raise HTTPException(status_code=404, detail="Notice not found")
    return notice


@router.post("", response_model=NoticeOut, status_code=201, dependencies=[Depends(require_admin_key)])
def upsert_notice(
    payload: NoticeCreate,
    repo: NoticeRepository = Depends(get_repo),
) -> NoticeOut:
    _, saved = repo.upsert_notice(payload)
    return saved
