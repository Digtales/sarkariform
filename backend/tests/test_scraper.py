import tempfile
import unittest
from pathlib import Path

from app.db.repository import SQLiteNoticeRepository
from app.models.schemas import NoticeCategory
from app.scraper.base import (
    PortalSource,
    infer_qualifications,
    normalize_raw_item,
    parse_html_links,
    parse_rrb_chunk_notices,
    parse_rrb_notice_items,
    parse_rrb_whatsnew_json,
    parse_rss_items,
    parse_ssc_json_notices,
    parse_ssc_notice_cards,
)
from app.scraper.sync_worker import SyncWorker


SAMPLE_RSS = """<?xml version="1.0" encoding="UTF-8" ?>
<rss version="2.0">
  <channel>
    <title>UPSC Notices</title>
    <item>
      <title>UPSC Civil Services Prelims Result 2026</title>
      <link>/sites/default/files/csp-result.pdf</link>
      <description>Qualified candidates list for Civil Services Mains.</description>
    </item>
  </channel>
</rss>
"""

SAMPLE_HTML = """
<html><body>
  <a href="/notices/ssc-chsl-admit-card.pdf">Download SSC CHSL 10+2 Admit Card 2026</a>
  <a href="/about">About Us</a>
  <a href="/notices/bihar-iti-instructor-vacancy">Bihar ITI Instructor Recruitment 2026</a>
</body></html>
"""


class ScraperTests(unittest.TestCase):
    def test_parse_rss_and_html(self) -> None:
        rss_items = parse_rss_items(SAMPLE_RSS, "https://upsc.gov.in")
        self.assertEqual(len(rss_items), 1)
        self.assertEqual(rss_items[0].url, "https://upsc.gov.in/sites/default/files/csp-result.pdf")

        html_items = parse_html_links(
            SAMPLE_HTML,
            "https://ssc.gov.in",
            keywords=("admit", "vacancy", "recruitment"),
        )
        self.assertEqual(len(html_items), 2)

    def test_sync_worker_deduplicates_on_second_run(self) -> None:
        with tempfile.TemporaryDirectory() as tmpdir:
            repo = SQLiteNoticeRepository(str(Path(tmpdir) / "test.db"))
            try:
                repo.init_schema()

                sources = [
                    PortalSource(
                        name="upsc",
                        organization="UPSC",
                        base_url="https://upsc.gov.in",
                        feed_url="https://upsc.gov.in/rss.xml",
                        source_type="rss",
                    ),
                    PortalSource(
                        name="ssc",
                        organization="SSC",
                        base_url="https://ssc.gov.in",
                        feed_url="https://ssc.gov.in/notices",
                        source_type="html",
                    ),
                ]

                def fake_fetcher(url: str) -> str:
                    return SAMPLE_RSS if "upsc" in url else SAMPLE_HTML

                worker = SyncWorker(repo=repo, sources=sources, fetcher=fake_fetcher)
                first = worker.run_once(send_notifications=False)
                self.assertEqual(first.inserted, 3)
                self.assertEqual(first.skipped_duplicates, 0)
                self.assertEqual(first.errors, [])

                second = worker.run_once(send_notifications=False)
                self.assertEqual(second.inserted, 0)
                self.assertEqual(second.skipped_duplicates, 3)

                items, total = repo.list_notices(state="Bihar")
                self.assertGreaterEqual(total, 1)
                bihar_item = next(i for i in items if i.state == "Bihar")
                self.assertIn("ITI", bihar_item.qualifications)
                self.assertEqual(bihar_item.category, NoticeCategory.LATEST_JOB)
            finally:
                repo.close()

    def test_ssc_rrb_and_hindi_slug_uniqueness(self) -> None:
        ssc_html = """
        <app-notice-board-page>
          <div><span class="year">Dec</span><span class="date">18</span><span class="year">2026</span></div>
          <p class="text">Multi Tasking (Non-Technical) Staff, and Havaldar Examination, 2025: Result</p>
        </app-notice-board-page>
        """
        ssc_items = parse_ssc_notice_cards(ssc_html, "https://ssc.gov.in")
        self.assertEqual(len(ssc_items), 1)
        self.assertIn("Multi Tasking", ssc_items[0].title)

        rrb_html = '<div class="notice-item">🔔CEN No. 09/26 - Recruitment for Isolated Categories</div>'
        rrb_items = parse_rrb_notice_items(rrb_html, "https://www.rrbapply.gov.in")
        self.assertEqual(len(rrb_items), 1)
        self.assertTrue(rrb_items[0].title.startswith("CEN No. 09/26"))

        src = PortalSource(
            name="uppbpb",
            organization="UPPRPB",
            base_url="https://uppbpb.gov.in",
            feed_url="https://uppbpb.gov.in/",
            source_type="html",
            default_state="Uttar Pradesh",
        )
        n1 = normalize_raw_item(
            parse_html_links('<a href="/a.pdf">उपनिरीक्षक भर्ती 2026 सूचना</a>', "https://uppbpb.gov.in")[0],
            src,
        )
        n2 = normalize_raw_item(
            parse_html_links('<a href="/b.pdf">आरक्षी नागरिक पुलिस भर्ती 2026</a>', "https://uppbpb.gov.in")[0],
            src,
        )
        self.assertNotEqual(n1.slug, n2.slug)

    def test_qualification_word_boundaries_avoid_false_iti_match(self) -> None:
        self.assertNotIn("ITI", infer_qualifications("BPSC Competitive Examination Result"))
        self.assertIn("10th", infer_qualifications("Engagement of Act Apprentices 2026-27"))
        self.assertIn("ITI", infer_qualifications("Engagement of Act Apprentices 2026-27"))
        self.assertIn("Diploma", infer_qualifications("Recruitment to the post of Technical Assistant"))

    def test_ssc_json_notice_parser_builds_attachment_url(self) -> None:
        sample = """{
          "statusCode": "200",
          "data": [{
            "headline": "SSC MTS Examination 2025: Declaration of Result",
            "createdAt": "2026-12-18T13:33:03.183Z",
            "attachments": [{"path": "uploads\\\\masterData\\\\NoticeBoards\\\\result_writeup.pdf"}]
          }]
        }"""
        items = parse_ssc_json_notices(sample, "https://ssc.gov.in")
        self.assertEqual(len(items), 1)
        self.assertEqual(
            items[0].url,
            "https://ssc.gov.in/api/attachment/uploads/masterData/NoticeBoards/result_writeup.pdf",
        )
        self.assertIn("2026-12-18", items[0].summary)

    def test_rrb_whatsnew_json_and_chunk_parsers(self) -> None:
        api_json = '{"success":true,"result":[{"title":"CEN 01/2027 ALP Notification","pdfUrl":"/cen01.pdf"}]}'
        api_items = parse_rrb_whatsnew_json(api_json, "https://www.rrbapply.gov.in")
        self.assertEqual(len(api_items), 1)
        self.assertEqual(api_items[0].url, "https://www.rrbapply.gov.in/cen01.pdf")

        chunk_js = 'this.notices=[{text:"\\u{1F514}CEN No. 09/26 - Recruitment for Isolated Categories",startDate:"05.11.2026",endDate:"04.12.2026"}]'
        # Normalize JS unicode brace escape or standard \\uXXXX
        chunk_js_std = 'this.notices=[{text:"CEN No. 09/26 - Recruitment for Isolated Categories",startDate:"05.11.2026",endDate:"04.12.2026"}]'
        chunk_items = parse_rrb_chunk_notices(chunk_js_std, "https://www.rrbapply.gov.in")
        self.assertEqual(len(chunk_items), 1)
        self.assertIn("CEN No. 09/26", chunk_items[0].title)

    def test_purge_expired_deletes_notices_older_than_30_days(self) -> None:
        from datetime import datetime, timedelta, timezone
        from app.models.schemas import NoticeCreate

        with tempfile.TemporaryDirectory() as tmpdir:
            repo = SQLiteNoticeRepository(str(Path(tmpdir) / "retention.db"))
            try:
                repo.init_schema()
                _, old_notice = repo.upsert_notice(
                    NoticeCreate(
                        slug="old-notice",
                        title="Old Notice 2026",
                        organization="SSC",
                        category=NoticeCategory.LATEST_JOB,
                        official_source_url="https://ssc.gov.in",
                    )
                )
                _, fresh_notice = repo.upsert_notice(
                    NoticeCreate(
                        slug="fresh-notice",
                        title="Fresh Notice 2026",
                        organization="SSC",
                        category=NoticeCategory.LATEST_JOB,
                        official_source_url="https://ssc.gov.in",
                    )
                )
                old_ts = (datetime.now(timezone.utc) - timedelta(days=35)).isoformat()
                repo._conn.execute(
                    "UPDATE notices SET updated_at = ? WHERE id = ?",
                    (old_ts, old_notice.id),
                )
                repo._conn.commit()

                purged = repo.purge_expired(retention_days=30)
                self.assertEqual(purged, 1)
                self.assertIsNone(repo.get_notice(old_notice.id))
                self.assertIsNotNone(repo.get_notice(fresh_notice.id))
            finally:
                repo.close()


if __name__ == "__main__":
    unittest.main()
