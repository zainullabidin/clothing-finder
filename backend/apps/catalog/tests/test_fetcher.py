import socket

import httpx
from django.test import SimpleTestCase

from apps.catalog.services.fetcher import (
    ResponseTooLargeError,
    RetailerAccessError,
    SafeFetcher,
)
from apps.catalog.services.url_policy import UnsafeUrlError


def public_resolver(*_args, **_kwargs):
    return [(socket.AF_INET, socket.SOCK_STREAM, 6, "", ("93.184.216.34", 443))]


class SafeFetcherTests(SimpleTestCase):
    def test_candidate_source_is_not_fetched(self):
        fetcher = SafeFetcher(client=httpx.Client(transport=httpx.MockTransport(lambda request: None)))
        with self.assertRaises(RetailerAccessError):
            fetcher.fetch(
                "https://shop.example.pk/p/1",
                allowed_hosts={"shop.example.pk"},
                access_approved=False,
            )

    def test_fetches_approved_html_with_honest_user_agent(self):
        seen = {}

        def handler(request):
            seen["user_agent"] = request.headers["User-Agent"]
            return httpx.Response(200, headers={"content-type": "text/html"}, text="<h1>Kurta</h1>")

        fetcher = SafeFetcher(
            client=httpx.Client(transport=httpx.MockTransport(handler)),
            resolver=public_resolver,
        )
        result = fetcher.fetch(
            "https://shop.example.pk/p/1",
            allowed_hosts={"shop.example.pk"},
            access_approved=True,
        )
        self.assertIn("ClothingFinder", seen["user_agent"])
        self.assertEqual(result.text, "<h1>Kurta</h1>")

    def test_redirect_target_is_revalidated(self):
        def handler(_request):
            return httpx.Response(302, headers={"location": "https://internal.example/p/1"})

        fetcher = SafeFetcher(
            client=httpx.Client(transport=httpx.MockTransport(handler)),
            resolver=public_resolver,
        )
        with self.assertRaises(UnsafeUrlError):
            fetcher.fetch(
                "https://shop.example.pk/p/1",
                allowed_hosts={"shop.example.pk"},
                access_approved=True,
            )

    def test_response_larger_than_two_mib_is_rejected(self):
        transport = httpx.MockTransport(
            lambda _request: httpx.Response(
                200,
                headers={"content-type": "text/html"},
                content=b"x" * (2 * 1024 * 1024 + 1),
            )
        )
        fetcher = SafeFetcher(client=httpx.Client(transport=transport), resolver=public_resolver)
        with self.assertRaises(ResponseTooLargeError):
            fetcher.fetch(
                "https://shop.example.pk/p/1",
                allowed_hosts={"shop.example.pk"},
                access_approved=True,
            )

