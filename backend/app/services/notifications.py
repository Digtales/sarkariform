"""Firebase Cloud Messaging (FCM) topic naming and alert dispatcher."""

from __future__ import annotations

import logging
import re
from typing import Iterable

from app.config import settings
from app.models.schemas import NoticeOut

logger = logging.getLogger(__name__)


def sanitize_topic_segment(value: str) -> str:
    cleaned = re.sub(r"[^a-z0-9]+", "_", value.strip().lower()).strip("_")
    return cleaned or "general"


def build_fcm_topics(state: str, qualifications: Iterable[str], category: str) -> list[str]:
    """Generate topic names such as topic_bihar_12th and topic_all_india_graduate."""
    state_slug = sanitize_topic_segment(state)
    cat_slug = sanitize_topic_segment(category)
    topics = {f"topic_{cat_slug}", f"topic_{state_slug}"}

    for qual in qualifications:
        qual_slug = sanitize_topic_segment(qual)
        topics.add(f"topic_{state_slug}_{qual_slug}")
        if state_slug != "all_india":
            topics.add(f"topic_all_india_{qual_slug}")

    return sorted(topics)


class FCMNotifier:
    """Sends topic-based push notifications via Firebase Admin SDK or logs in dry-run mode."""

    def __init__(self) -> None:
        self._initialized = False

    def _ensure_app(self) -> bool:
        if not settings.fcm_enabled:
            return False
        if self._initialized:
            return True
        try:
            import firebase_admin  # type: ignore
            from firebase_admin import credentials  # type: ignore

            if not firebase_admin._apps:
                cred = credentials.Certificate(settings.fcm_credentials_path)
                firebase_admin.initialize_app(cred)
            self._initialized = True
            return True
        except Exception as exc:
            logger.warning("FCM initialization failed; running in dry-run mode: %s", exc)
            return False

    def notify_new_notice(self, notice: NoticeOut) -> list[str]:
        sent_topics: list[str] = []
        title = f"{notice.organization}: {notice.title}"
        body = (
            f"Last Date: {notice.important_dates.apply_end}"
            if notice.important_dates.apply_end
            else notice.summary[:120]
        )
        for topic in notice.fcm_topics[:5]:
            if self._ensure_app():
                from firebase_admin import messaging  # type: ignore

                msg = messaging.Message(
                    notification=messaging.Notification(title=title, body=body),
                    data={"notice_id": notice.id, "category": notice.category.value},
                    topic=topic,
                )
                messaging.send(msg)
            else:
                logger.info("[FCM dry-run] topic=%s title=%s", topic, title)
            sent_topics.append(topic)
        return sent_topics

    def send_deadline_reminder(self, notice: NoticeOut) -> dict[str, str]:
        topic = f"topic_{sanitize_topic_segment(notice.state)}"
        title = f"Last Date Reminder: {notice.title}"
        body = f"Apply before {notice.important_dates.apply_end} on official portal."
        if self._ensure_app():
            from firebase_admin import messaging  # type: ignore

            msg = messaging.Message(
                notification=messaging.Notification(title=title, body=body),
                data={"notice_id": notice.id, "type": "deadline_reminder"},
                topic=topic,
            )
            messaging.send(msg)
        else:
            logger.info("[FCM deadline dry-run] topic=%s notice=%s", topic, notice.slug)
        return {"topic": topic, "title": title, "body": body}
