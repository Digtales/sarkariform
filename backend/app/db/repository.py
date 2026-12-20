"""Repository abstraction with SQLite (local default) and MongoDB Atlas implementations."""

from __future__ import annotations

import hashlib
import json
import sqlite3
import threading
import uuid
from abc import ABC, abstractmethod
from datetime import date, datetime, timedelta, timezone
from typing import Optional

from app.config import settings
from app.models.schemas import NoticeCreate, NoticeOut


def compute_content_hash(notice: NoticeCreate) -> str:
    """Create deterministic SHA-256 hash to detect duplicate or updated notices."""
    if notice.content_hash:
        return notice.content_hash
    payload = "|".join([
        notice.slug.strip().lower(),
        notice.title.strip().lower(),
        notice.organization.strip().lower(),
        notice.category.value,
        ",".join(sorted(notice.qualifications)),
        notice.official_source_url.strip(),
        (notice.apply_url or "").strip(),
        (notice.notification_pdf_url or "").strip(),
        str(notice.important_dates.apply_end or ""),
        notice.important_dates.exam_date or "",
        notice.important_dates.admit_card_date or "",
        notice.important_dates.result_date or "",
    ])
    return hashlib.sha256(payload.encode("utf-8")).hexdigest()


class NoticeRepository(ABC):
    @abstractmethod
    def init_schema(self) -> None:
        ...

    @abstractmethod
    def upsert_notice(self, notice: NoticeCreate) -> tuple[str, NoticeOut]:
        """Returns ('inserted' | 'updated' | 'skipped', NoticeOut)."""
        ...

    @abstractmethod
    def list_notices(
        self,
        state: Optional[str] = None,
        qualification: Optional[str] = None,
        category: Optional[str] = None,
        q: Optional[str] = None,
        only_active: bool = False,
        page: int = 1,
        limit: int = 20,
    ) -> tuple[list[NoticeOut], int]:
        ...

    @abstractmethod
    def get_notice(self, notice_id: str) -> Optional[NoticeOut]:
        ...

    @abstractmethod
    def get_upcoming_deadline_notices(self, within_days: int = 2) -> list[NoticeOut]:
        ...

    @abstractmethod
    def count_all(self) -> int:
        ...

    @abstractmethod
    def purge_expired(self, retention_days: int = 30) -> int:
        """Delete notices older than retention_days and return deleted count."""
        ...

    def close(self) -> None:
        pass


class SQLiteNoticeRepository(NoticeRepository):
    """Zero-config SQLite repository storing Mongo-shaped documents."""

    def __init__(self, db_path: str) -> None:
        self._db_path = db_path
        self._lock = threading.Lock()
        self._conn = sqlite3.connect(db_path, check_same_thread=False)
        self._conn.row_factory = sqlite3.Row

    def init_schema(self) -> None:
        with self._lock:
            self._conn.execute(
                """
                CREATE TABLE IF NOT EXISTS notices (
                    id TEXT PRIMARY KEY,
                    slug TEXT UNIQUE NOT NULL,
                    title TEXT NOT NULL,
                    organization TEXT NOT NULL,
                    category TEXT NOT NULL,
                    state TEXT NOT NULL,
                    qualifications_json TEXT NOT NULL,
                    apply_end TEXT,
                    content_hash TEXT NOT NULL,
                    document_json TEXT NOT NULL,
                    created_at TEXT NOT NULL,
                    updated_at TEXT NOT NULL
                )
                """
            )
            self._conn.execute(
                "CREATE INDEX IF NOT EXISTS idx_notices_cat_state ON notices(category, state)"
            )
            self._conn.execute(
                "CREATE INDEX IF NOT EXISTS idx_notices_apply_end ON notices(apply_end)"
            )
            self._conn.commit()

    def _row_to_notice(self, row: sqlite3.Row) -> NoticeOut:
        doc = json.loads(row["document_json"])
        doc["id"] = row["id"]
        doc["content_hash"] = row["content_hash"]
        doc["created_at"] = row["created_at"]
        doc["updated_at"] = row["updated_at"]
        return NoticeOut.model_validate(doc)

    def upsert_notice(self, notice: NoticeCreate) -> tuple[str, NoticeOut]:
        content_hash = compute_content_hash(notice)
        now_iso = datetime.now(timezone.utc).isoformat()
        doc_dict = notice.model_dump(mode="json")
        doc_dict.pop("content_hash", None)
        doc_json = json.dumps(doc_dict, ensure_ascii=False)
        qual_json = json.dumps(notice.qualifications, ensure_ascii=False)
        apply_end_str = (
            notice.important_dates.apply_end.isoformat()
            if notice.important_dates.apply_end
            else None
        )

        with self._lock:
            existing = self._conn.execute(
                "SELECT * FROM notices WHERE slug = ?",
                (notice.slug,),
            ).fetchone()

            if existing:
                if existing["content_hash"] == content_hash:
                    return "skipped", self._row_to_notice(existing)
                self._conn.execute(
                    """
                    UPDATE notices
                    SET title = ?, organization = ?, category = ?, state = ?,
                        qualifications_json = ?, apply_end = ?, content_hash = ?,
                        document_json = ?, updated_at = ?
                    WHERE id = ?
                    """,
                    (
                        notice.title,
                        notice.organization,
                        notice.category.value,
                        notice.state,
                        qual_json,
                        apply_end_str,
                        content_hash,
                        doc_json,
                        now_iso,
                        existing["id"],
                    ),
                )
                self._conn.commit()
                updated = self._conn.execute(
                    "SELECT * FROM notices WHERE id = ?",
                    (existing["id"],),
                ).fetchone()
                return "updated", self._row_to_notice(updated)

            notice_id = str(uuid.uuid4())
            self._conn.execute(
                """
                INSERT INTO notices (
                    id, slug, title, organization, category, state,
                    qualifications_json, apply_end, content_hash,
                    document_json, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    notice_id,
                    notice.slug,
                    notice.title,
                    notice.organization,
                    notice.category.value,
                    notice.state,
                    qual_json,
                    apply_end_str,
                    content_hash,
                    doc_json,
                    now_iso,
                    now_iso,
                ),
            )
            self._conn.commit()
            created = self._conn.execute(
                "SELECT * FROM notices WHERE id = ?",
                (notice_id,),
            ).fetchone()
            return "inserted", self._row_to_notice(created)

    def list_notices(
        self,
        state: Optional[str] = None,
        qualification: Optional[str] = None,
        category: Optional[str] = None,
        q: Optional[str] = None,
        only_active: bool = False,
        page: int = 1,
        limit: int = 20,
    ) -> tuple[list[NoticeOut], int]:
        where_clauses: list[str] = []
        params: list[object] = []

        if state and state.lower() != "all-india":
            # Include both the user's selected state and All-India central vacancies
            where_clauses.append("(LOWER(state) = LOWER(?) OR LOWER(state) = 'all-india')")
            params.append(state)
        elif state and state.lower() == "all-india":
            where_clauses.append("LOWER(state) = 'all-india'")

        if category:
            where_clauses.append("LOWER(category) = LOWER(?)")
            params.append(category)

        if qualification:
            where_clauses.append("LOWER(qualifications_json) LIKE ?")
            params.append(f'%"{qualification.lower()}"%')

        if q:
            where_clauses.append(
                "(LOWER(title) LIKE ? OR LOWER(organization) LIKE ? OR LOWER(document_json) LIKE ?)"
            )
            pattern = f"%{q.lower()}%"
            params.extend([pattern, pattern, pattern])

        if only_active:
            today_iso = date.today().isoformat()
            where_clauses.append("(apply_end IS NULL OR apply_end >= ?)")
            params.append(today_iso)

        where_sql = f"WHERE {' AND '.join(where_clauses)}" if where_clauses else ""
        offset = max(page - 1, 0) * limit

        with self._lock:
            total_row = self._conn.execute(
                f"SELECT COUNT(*) AS cnt FROM notices {where_sql}",
                params,
            ).fetchone()
            total = int(total_row["cnt"]) if total_row else 0

            rows = self._conn.execute(
                f"""
                SELECT * FROM notices
                {where_sql}
                ORDER BY
                    CASE WHEN apply_end IS NULL THEN 1 ELSE 0 END,
                    apply_end ASC,
                    updated_at DESC
                LIMIT ? OFFSET ?
                """,
                [*params, limit, offset],
            ).fetchall()

        return [self._row_to_notice(row) for row in rows], total

    def get_notice(self, notice_id: str) -> Optional[NoticeOut]:
        with self._lock:
            row = self._conn.execute(
                "SELECT * FROM notices WHERE id = ? OR slug = ?",
                (notice_id, notice_id),
            ).fetchone()
        return self._row_to_notice(row) if row else None

    def get_upcoming_deadline_notices(self, within_days: int = 2) -> list[NoticeOut]:
        today = date.today()
        end_window = today + timedelta(days=within_days)
        with self._lock:
            rows = self._conn.execute(
                """
                SELECT * FROM notices
                WHERE category = 'latest_job'
                  AND apply_end IS NOT NULL
                  AND apply_end >= ?
                  AND apply_end <= ?
                ORDER BY apply_end ASC
                """,
                (today.isoformat(), end_window.isoformat()),
            ).fetchall()
        return [self._row_to_notice(row) for row in rows]

    def count_all(self) -> int:
        with self._lock:
            row = self._conn.execute("SELECT COUNT(*) AS cnt FROM notices").fetchone()
        return int(row["cnt"]) if row else 0

    def purge_expired(self, retention_days: int = 30) -> int:
        cutoff_dt = (datetime.now(timezone.utc) - timedelta(days=retention_days)).isoformat()
        cutoff_date = (date.today() - timedelta(days=retention_days)).isoformat()
        with self._lock:
            cur = self._conn.execute(
                """
                DELETE FROM notices
                WHERE updated_at < ?
                   OR (apply_end IS NOT NULL AND apply_end < ?)
                """,
                (cutoff_dt, cutoff_date),
            )
            self._conn.commit()
            return int(cur.rowcount or 0)

    def close(self) -> None:
        with self._lock:
            self._conn.close()


class MongoNoticeRepository(NoticeRepository):
    """Production MongoDB Atlas repository using pymongo."""

    def __init__(self, uri: str, db_name: str) -> None:
        from pymongo import MongoClient  # type: ignore

        self._client = MongoClient(uri)
        self._db = self._client[db_name]
        self._col = self._db["notices"]

    def init_schema(self) -> None:
        from pymongo import ASCENDING, TEXT  # type: ignore

        self._col.create_index([("slug", ASCENDING)], unique=True)
        self._col.create_index([("content_hash", ASCENDING)])
        self._col.create_index(
            [("category", ASCENDING), ("state", ASCENDING), ("qualifications", ASCENDING)]
        )
        self._col.create_index([("important_dates.apply_end", ASCENDING)])
        self._col.create_index([("title", TEXT), ("organization", TEXT), ("summary", TEXT)])
        try:
            self._col.create_index(
                [("updated_at", ASCENDING)],
                expireAfterSeconds=max(settings.notice_retention_days, 1) * 86400,
            )
        except Exception:
            pass

    def _doc_to_notice(self, doc: dict) -> NoticeOut:
        normalized = dict(doc)
        normalized["id"] = str(normalized.pop("_id"))
        return NoticeOut.model_validate(normalized)

    def upsert_notice(self, notice: NoticeCreate) -> tuple[str, NoticeOut]:
        content_hash = compute_content_hash(notice)
        now = datetime.now(timezone.utc)
        existing = self._col.find_one({"slug": notice.slug})
        payload = notice.model_dump(mode="json")
        payload["content_hash"] = content_hash
        payload["updated_at"] = now

        if existing:
            if existing.get("content_hash") == content_hash:
                return "skipped", self._doc_to_notice(existing)
            self._col.update_one({"_id": existing["_id"]}, {"$set": payload})
            updated = self._col.find_one({"_id": existing["_id"]})
            return "updated", self._doc_to_notice(updated)

        payload["_id"] = str(uuid.uuid4())
        payload["created_at"] = now
        self._col.insert_one(payload)
        return "inserted", self._doc_to_notice(payload)

    def list_notices(
        self,
        state: Optional[str] = None,
        qualification: Optional[str] = None,
        category: Optional[str] = None,
        q: Optional[str] = None,
        only_active: bool = False,
        page: int = 1,
        limit: int = 20,
    ) -> tuple[list[NoticeOut], int]:
        from pymongo import ASCENDING, DESCENDING  # type: ignore

        query: dict = {}
        if state and state.lower() != "all-india":
            query["state"] = {"$in": [state, "All-India"]}
        elif state and state.lower() == "all-india":
            query["state"] = "All-India"

        if category:
            query["category"] = category
        if qualification:
            query["qualifications"] = qualification
        and_clauses: list[dict] = []
        if q:
            and_clauses.append(
                {
                    "$or": [
                        {"title": {"$regex": q, "$options": "i"}},
                        {"organization": {"$regex": q, "$options": "i"}},
                        {"summary": {"$regex": q, "$options": "i"}},
                    ]
                }
            )
        if only_active:
            today_iso = date.today().isoformat()
            and_clauses.append(
                {
                    "$or": [
                        {"important_dates.apply_end": None},
                        {"important_dates.apply_end": {"$gte": today_iso}},
                    ]
                }
            )
        if and_clauses:
            query["$and"] = and_clauses

        total = self._col.count_documents(query)
        cursor = (
            self._col.find(query)
            .sort([("important_dates.apply_end", ASCENDING), ("updated_at", DESCENDING)])
            .skip(max(page - 1, 0) * limit)
            .limit(limit)
        )
        return [self._doc_to_notice(d) for d in cursor], total

    def get_notice(self, notice_id: str) -> Optional[NoticeOut]:
        doc = self._col.find_one({"$or": [{"_id": notice_id}, {"slug": notice_id}]})
        return self._doc_to_notice(doc) if doc else None

    def get_upcoming_deadline_notices(self, within_days: int = 2) -> list[NoticeOut]:
        today = date.today()
        end_window = today + timedelta(days=within_days)
        cursor = self._col.find(
            {
                "category": "latest_job",
                "important_dates.apply_end": {
                    "$gte": today.isoformat(),
                    "$lte": end_window.isoformat(),
                },
            }
        )
        return [self._doc_to_notice(d) for d in cursor]

    def count_all(self) -> int:
        return self._col.count_documents({})

    def purge_expired(self, retention_days: int = 30) -> int:
        cutoff_dt = datetime.now(timezone.utc) - timedelta(days=retention_days)
        cutoff_date = (date.today() - timedelta(days=retention_days)).isoformat()
        res = self._col.delete_many(
            {
                "$or": [
                    {"updated_at": {"$lt": cutoff_dt}},
                    {"important_dates.apply_end": {"$lt": cutoff_date}},
                ]
            }
        )
        return int(res.deleted_count)

    def close(self) -> None:
        self._client.close()


def build_repository() -> NoticeRepository:
    if settings.database_backend == "mongodb" and settings.mongodb_uri:
        repo: NoticeRepository = MongoNoticeRepository(
            uri=settings.mongodb_uri,
            db_name=settings.mongodb_db_name,
        )
    else:
        repo = SQLiteNoticeRepository(db_path=settings.sqlite_path)
    repo.init_schema()
    return repo
