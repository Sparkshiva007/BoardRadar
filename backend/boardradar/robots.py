"""Polite robots.txt enforcement and per-host rate limiting."""
from __future__ import annotations

import time
import urllib.parse
import urllib.robotparser
from typing import Dict

import requests

USER_AGENT = "BoardRadarBot/1.0 (+https://github.com/boardradar; polite-public-indexer)"


class PoliteFetcher:
    def __init__(self, min_interval_seconds: float = 2.0, timeout_seconds: int = 15) -> None:
        self.min_interval = min_interval_seconds
        self.timeout = timeout_seconds
        self._last_request_by_host: Dict[str, float] = {}
        self._robots_cache: Dict[str, urllib.robotparser.RobotFileParser | None] = {}
        self.session = requests.Session()
        self.session.headers.update({"User-Agent": USER_AGENT})

    def _host(self, url: str) -> str:
        return urllib.parse.urlparse(url).netloc.lower()

    def is_allowed(self, url: str) -> bool:
        parsed = urllib.parse.urlparse(url)
        if parsed.scheme not in ("http", "https"):
            return False
        base = f"{parsed.scheme}://{parsed.netloc}"
        if base not in self._robots_cache:
            rp = urllib.robotparser.RobotFileParser()
            robots_url = f"{base}/robots.txt"
            try:
                resp = self.session.get(robots_url, timeout=8)
                if resp.status_code == 200:
                    rp.parse(resp.text.splitlines())
                    self._robots_cache[base] = rp
                else:
                    # No robots.txt (404) or inaccessible -> proceed conservatively with rate limit
                    self._robots_cache[base] = None
            except requests.RequestException:
                self._robots_cache[base] = None
        rp = self._robots_cache[base]
        if rp is None:
            return True
        return rp.can_fetch(USER_AGENT, url)

    def fetch_text(self, url: str) -> tuple[int | None, str | None, str | None]:
        """Returns (status_code, text, error_reason). Never bypasses CAPTCHAs or logins."""
        if not self.is_allowed(url):
            return None, None, "Disallowed by robots.txt"

        host = self._host(url)
        elapsed = time.monotonic() - self._last_request_by_host.get(host, 0.0)
        if elapsed < self.min_interval:
            time.sleep(self.min_interval - elapsed)
        self._last_request_by_host[host] = time.monotonic()

        try:
            resp = self.session.get(url, timeout=self.timeout)
            if resp.status_code in (401, 403, 429):
                return resp.status_code, None, f"HTTP {resp.status_code} (access restricted / rate limited)"
            if resp.status_code >= 400:
                return resp.status_code, None, f"HTTP {resp.status_code}"
            body = resp.text
            # Respect anti-bot / CAPTCHA pages — never try to bypass
            lowered = body[:4000].lower()
            if any(marker in lowered for marker in ("cf-browser-verification", "captcha", "verify you are human", "challenge-platform")):
                return resp.status_code, None, "Anti-bot / CAPTCHA gate detected — skipped"
            return resp.status_code, body, None
        except requests.RequestException as exc:
            return None, None, f"Network error: {exc}"
