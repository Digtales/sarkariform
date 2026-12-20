import json
import socket
import tempfile
import threading
import time
import unittest
import urllib.error
import urllib.request
from dataclasses import replace
from pathlib import Path

import uvicorn

import app.config as app_config
import app.dependencies as app_deps
from app.db.repository import SQLiteNoticeRepository
from app.main import create_app


def _find_free_port() -> int:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
        s.bind(("127.0.0.1", 0))
        return int(s.getsockname()[1])


class ApiIntegrationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls) -> None:
        cls._tmpdir = tempfile.TemporaryDirectory()
        db_path = str(Path(cls._tmpdir.name) / "api_test.db")
        cls.repo = SQLiteNoticeRepository(db_path)
        app = create_app(repo=cls.repo, seed_demo_data=True, enable_scheduler=False)

        cls.port = _find_free_port()
        config = uvicorn.Config(app, host="127.0.0.1", port=cls.port, log_level="error")
        cls.server = uvicorn.Server(config)
        cls.thread = threading.Thread(target=cls.server.run, daemon=True)
        cls.thread.start()

        deadline = time.time() + 10
        while not cls.server.started:
            if time.time() > deadline:
                raise RuntimeError("Uvicorn test server failed to start")
            time.sleep(0.05)

    @classmethod
    def tearDownClass(cls) -> None:
        cls.server.should_exit = True
        cls.thread.join(timeout=5)
        cls.repo.close()
        cls._tmpdir.cleanup()

    def _get_json(self, path: str) -> dict | list:
        url = f"http://127.0.0.1:{self.port}{path}"
        with urllib.request.urlopen(url, timeout=5) as resp:
            self.assertEqual(resp.status, 200)
            return json.loads(resp.read().decode("utf-8"))

    def _post_json(self, path: str, body: dict) -> dict:
        url = f"http://127.0.0.1:{self.port}{path}"
        data = json.dumps(body).encode("utf-8")
        req = urllib.request.Request(
            url,
            data=data,
            headers={"Content-Type": "application/json"},
            method="POST",
        )
        with urllib.request.urlopen(req, timeout=5) as resp:
            self.assertIn(resp.status, (200, 201))
            return json.loads(resp.read().decode("utf-8"))

    def test_health_and_filters(self) -> None:
        health = self._get_json("/health")
        self.assertEqual(health["status"], "ok")

        meta = self._get_json("/api/v1/meta/filters")
        self.assertIn("Bihar", meta["states"])
        self.assertIn("12th", meta["qualifications"])
        self.assertIn("Not affiliated with any Government entity", meta["legal_disclaimer"])

    def test_personalized_feed_and_reminders(self) -> None:
        # Bihar + 12th should return Bihar 12th + All-India 12th vacancies
        feed = self._get_json("/api/v1/notices?state=Bihar&qualification=12th")
        self.assertGreaterEqual(feed["total"], 2)
        titles = [item["title"] for item in feed["items"]]
        self.assertTrue(any("BSSC" in t for t in titles))
        self.assertTrue(any("SSC CHSL" in t for t in titles))

        first_id = feed["items"][0]["id"]
        detail = self._get_json(f"/api/v1/notices/{first_id}")
        self.assertEqual(detail["id"], first_id)

        reminders = self._get_json("/api/v1/notices/reminders/upcoming?within_days=2")
        self.assertGreaterEqual(len(reminders), 2)

    def test_toolkit_endpoints(self) -> None:
        presets = self._get_json("/api/v1/tools/photo-presets")
        self.assertGreaterEqual(len(presets), 6)
        self.assertTrue(any(p["id"] == "ssc_photo" and p["max_kb"] == 50 for p in presets))

        age_res = self._post_json(
            "/api/v1/tools/age-check",
            {
                "date_of_birth": "2002-05-10",
                "cutoff_date": "2026-08-01",
                "min_age": 18,
                "max_age": 27,
            },
        )
        self.assertEqual(age_res["years"], 24)
        self.assertTrue(age_res["is_eligible"])

    def test_admin_key_protects_write_endpoints(self) -> None:
        original_settings = app_deps.settings
        app_deps.settings = replace(original_settings, admin_api_key="super-secret-key", environment="production")
        try:
            url = f"http://127.0.0.1:{self.port}/api/v1/sync/reminders/dispatch"
            req_no_auth = urllib.request.Request(url, data=b"", method="POST")
            with self.assertRaises(urllib.error.HTTPError) as ctx:
                urllib.request.urlopen(req_no_auth, timeout=5)
            self.assertEqual(ctx.exception.code, 401)

            req_with_auth = urllib.request.Request(
                url,
                data=b"",
                headers={"X-Admin-Key": "super-secret-key"},
                method="POST",
            )
            with urllib.request.urlopen(req_with_auth, timeout=5) as resp:
                self.assertEqual(resp.status, 200)
        finally:
            app_deps.settings = original_settings
            app_config.settings = original_settings


if __name__ == "__main__":
    unittest.main()
