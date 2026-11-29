import json
from unittest.mock import patch

import httpx
from django.core.management import call_command
from django.test import override_settings
from django.urls import reverse
from rest_framework.test import APITestCase

from apps.catalog.models import Listing, RetailerSource
from apps.catalog.services.fetcher import FetchResult
from apps.catalog.services.live_discovery import (
    clear_discovery_cache,
    discover_and_ingest_listings,
)
from apps.catalog.services.serper import DiscoveryResult, SerperAllowanceError


SAMPLE_APPROVED_HTML = """
<!doctype html>
<html>
<head>
  <title>Emerald Lawn Kurta</title>
  <script type="application/ld+json">
    {
      "@context": "https://schema.org",
      "@type": "Product",
      "name": "Emerald Lawn Kurta",
      "description": "Breathable summer lawn kurta",
      "image": "https://cdn.approvedretailer.pk/kurta.jpg",
      "offers": {
        "@type": "Offer",
        "price": "3500.00",
        "priceCurrency": "PKR",
        "availability": "https://schema.org/InStock"
      }
    }
  </script>
</head>
<body></body>
</html>
"""


class LiveDiscoveryPipelineTests(APITestCase):
    def setUp(self):
        clear_discovery_cache()
        self.approved_source = RetailerSource.objects.create(
            name="Approved Retailer",
            domain="approvedretailer.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        self.candidate_source = RetailerSource.objects.create(
            name="Candidate Retailer",
            domain="candidate.pk",
            access_status=RetailerSource.AccessStatus.CANDIDATE,
            extraction_enabled=False,
        )

    def tearDown(self):
        clear_discovery_cache()

    @override_settings(SERPER_API_KEY="test-serper-key")
    def test_search_pipeline_invokes_serper_extracts_approved_and_matches(self):
        discovered = [
            DiscoveryResult(title="Emerald Lawn Kurta", url="https://approvedretailer.pk/p/emerald-kurta"),
            DiscoveryResult(title="Candidate Item", url="https://candidate.pk/p/unapproved"),
            DiscoveryResult(title="Unsafe HTTP", url="http://approvedretailer.pk/p/insecure"),
        ]
        with (
            patch("apps.catalog.services.live_discovery.SerperClient.search", return_value=discovered) as serper_mock,
            patch("apps.catalog.services.live_discovery.validate_retailer_url", side_effect=lambda u, hosts: u if u.startswith("https://") else (_ for _ in ()).throw(ValueError("HTTP"))),
            patch("apps.catalog.services.live_discovery.SafeFetcher.fetch", return_value=FetchResult(url="https://approvedretailer.pk/p/emerald-kurta", text=SAMPLE_APPROVED_HTML, status_code=200)) as fetch_mock,
        ):
            response = self.client.post(
                reverse("discovery:search"),
                {"style_query": "emerald kurta", "budget_pkr": "4000.00"},
                format="json",
            )

        self.assertEqual(response.status_code, 200)
        serper_mock.assert_called_once()
        fetch_mock.assert_called_once()
        self.assertEqual(response.data["match_status"], "EXACT_MATCH")
        self.assertEqual(len(response.data["exact_matches"]), 1)
        self.assertEqual(response.data["exact_matches"][0]["name"], "Emerald Lawn Kurta")
        self.assertEqual(response.data["discovery"]["ingested_count"], 1)
        self.assertEqual(response.data["discovery"]["rejected_unapproved_count"], 1)
        self.assertNotIn("clarification", response.data)
        self.assertNotIn("is_mocked", response.data["summary"])

    @override_settings(SERPER_API_KEY="test-serper-key")
    def test_duplicate_listing_prevention_updates_existing_listing(self):
        discovered = [
            DiscoveryResult(title="Emerald Lawn Kurta", url="https://approvedretailer.pk/p/emerald-kurta"),
        ]
        with (
            patch("apps.catalog.services.live_discovery.SerperClient.search", return_value=discovered),
            patch("apps.catalog.services.live_discovery.validate_retailer_url", side_effect=lambda u, hosts: u),
            patch("apps.catalog.services.live_discovery.SafeFetcher.fetch", return_value=FetchResult(url="https://approvedretailer.pk/p/emerald-kurta", text=SAMPLE_APPROVED_HTML, status_code=200)),
        ):
            discover_and_ingest_listings(style_query="kurta")
            clear_discovery_cache()
            discover_and_ingest_listings(style_query="kurta")

        self.assertEqual(
            Listing.objects.filter(source=self.approved_source, canonical_url="https://approvedretailer.pk/p/emerald-kurta").count(),
            1,
        )

    @override_settings(SERPER_API_KEY="test-serper-key")
    def test_unsafe_url_rejection_does_not_fetch(self):
        discovered = [
            DiscoveryResult(title="Private IP", url="https://127.0.0.1/p/secret"),
            DiscoveryResult(title="Non-HTTPS", url="http://approvedretailer.pk/p/plain"),
        ]
        with (
            patch("apps.catalog.services.live_discovery.SerperClient.search", return_value=discovered),
            patch("apps.catalog.services.live_discovery.SafeFetcher.fetch") as fetch_mock,
        ):
            result = discover_and_ingest_listings(style_query="kurta")

        fetch_mock.assert_not_called()
        self.assertGreaterEqual(result.rejected_unapproved_count + result.rejected_unsafe_count, 2)

    @override_settings(SERPER_API_KEY="test-serper-key", DEMO_FIXTURES_ENABLED=False)
    def test_allowance_exhaustion_and_network_failure_never_substitute_fixtures(self):
        call_command("seed_s02_fixtures")
        with patch("apps.catalog.services.live_discovery.SerperClient.search", side_effect=SerperAllowanceError("429")):
            response = self.client.post(
                reverse("discovery:search"),
                {"style_query": "linen kurta"},
                format="json",
            )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["match_status"], "NO_RESULTS")
        self.assertEqual(response.data["discovery"]["status"], "allowance_exhausted")
        self.assertEqual(response.data["exact_matches"], [])

        clear_discovery_cache()
        with patch("apps.catalog.services.live_discovery.SerperClient.search", side_effect=httpx.ConnectError("offline")):
            response2 = self.client.post(
                reverse("discovery:search"),
                {"style_query": "linen kurta"},
                format="json",
            )
        self.assertEqual(response2.status_code, 200)
        self.assertEqual(response2.data["match_status"], "NO_RESULTS")
        self.assertEqual(response2.data["discovery"]["status"], "network_error")

    @override_settings(DEMO_FIXTURES_ENABLED=False)
    def test_fixtures_are_isolated_from_live_listings_and_search(self):
        call_command("seed_s02_fixtures")
        list_resp = self.client.get(reverse("catalog:listing-list"))
        self.assertEqual(list_resp.status_code, 200)
        self.assertEqual(list_resp.data["results"], [])

        search_resp = self.client.post(
            reverse("discovery:search"),
            {"style_query": "linen kurta"},
            format="json",
        )
        self.assertEqual(search_resp.status_code, 200)
        self.assertEqual(search_resp.data["exact_matches"], [])

    @override_settings(DEMO_FIXTURES_ENABLED=True)
    def test_fixture_image_urls_rewrite_to_request_host_in_demo_mode(self):
        call_command("seed_s02_fixtures")
        list_resp = self.client.get(reverse("catalog:listing-list"), HTTP_HOST="192.168.18.98:8000")
        self.assertEqual(list_resp.status_code, 200)
        self.assertEqual(len(list_resp.data["results"]), 2)
        for item in list_resp.data["results"]:
            self.assertTrue(item["image_url"].startswith("http://192.168.18.98:8000/api/v1/fixture-images/"))
