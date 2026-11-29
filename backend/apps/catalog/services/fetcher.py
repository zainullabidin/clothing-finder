import threading
import time
from collections import defaultdict
from dataclasses import dataclass
from urllib.parse import urljoin, urlsplit

import httpx

from .url_policy import validate_retailer_url


MAX_RESPONSE_BYTES = 2 * 1024 * 1024
MAX_REDIRECTS = 3
RETRYABLE_STATUS = {429, 502, 503, 504}


class RetailerAccessError(PermissionError):
    pass


class ResponseTooLargeError(ValueError):
    pass


class UnsupportedContentError(ValueError):
    pass


@dataclass(frozen=True)
class FetchResult:
    url: str
    text: str
    status_code: int


class SafeFetcher:
    _global_slots = threading.BoundedSemaphore(4)
    _host_slots = defaultdict(lambda: threading.BoundedSemaphore(2))

    def __init__(self, client=None, resolver=None, sleeper=time.sleep):
        timeout = httpx.Timeout(7.0, connect=3.0)
        self.client = client or httpx.Client(timeout=timeout, follow_redirects=False)
        self.resolver = resolver
        self.sleeper = sleeper

    def _validated(self, url, allowed_hosts):
        kwargs = {}
        if self.resolver is not None:
            kwargs["resolver"] = self.resolver
        return validate_retailer_url(url, allowed_hosts, **kwargs)

    def fetch(self, url, *, allowed_hosts, access_approved, worker_mode=False):
        if not access_approved:
            raise RetailerAccessError("Retailer extraction has not been approved.")
        current = self._validated(url, allowed_hosts)
        hostname = urlsplit(current).hostname
        attempts = 3 if worker_mode else 1
        backoffs = (0.5, 1.0)

        with self._global_slots, self._host_slots[hostname]:
            for attempt in range(attempts):
                try:
                    result = self._request_with_redirects(current, allowed_hosts)
                    if result.status_code in RETRYABLE_STATUS and attempt + 1 < attempts:
                        self.sleeper(backoffs[attempt])
                        continue
                    return result
                except (httpx.TimeoutException, httpx.NetworkError):
                    if attempt + 1 >= attempts:
                        raise
                    self.sleeper(backoffs[attempt])
        raise RuntimeError("Fetcher exhausted without returning a result.")

    def _request_with_redirects(self, url, allowed_hosts):
        current = url
        for redirect_count in range(MAX_REDIRECTS + 1):
            response = self.client.get(
                current,
                headers={"User-Agent": "ClothingFinder/1.0 (+local student project)"},
                follow_redirects=False,
            )
            if response.status_code in {301, 302, 303, 307, 308}:
                if redirect_count == MAX_REDIRECTS:
                    raise httpx.TooManyRedirects("Retailer redirect limit exceeded.")
                location = response.headers.get("location")
                if not location:
                    response.raise_for_status()
                current = self._validated(urljoin(current, location), allowed_hosts)
                continue
            if response.status_code in RETRYABLE_STATUS:
                return FetchResult(current, "", response.status_code)
            response.raise_for_status()
            content_type = response.headers.get("content-type", "").split(";", 1)[0].lower()
            if content_type not in {"text/html", "application/xhtml+xml"}:
                raise UnsupportedContentError("Retailer response is not HTML/XHTML.")
            content_length = response.headers.get("content-length")
            if content_length and int(content_length) > MAX_RESPONSE_BYTES:
                raise ResponseTooLargeError("Retailer response exceeds 2 MiB.")
            content = response.content
            if len(content) > MAX_RESPONSE_BYTES:
                raise ResponseTooLargeError("Retailer response exceeds 2 MiB.")
            return FetchResult(current, response.text, response.status_code)
        raise httpx.TooManyRedirects("Retailer redirect limit exceeded.")
