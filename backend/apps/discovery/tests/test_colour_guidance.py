from django.urls import reverse
from rest_framework.test import APITestCase

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource
from apps.discovery.services.guidance import (
    ADVISORY_NOTE,
    COLOUR_OPTIONS,
    SKIN_TONE_OPTIONS,
    evaluate_colour_guidance,
)


class ColourGuidanceServiceTests(APITestCase):
    def test_no_selection_is_valid_and_not_mandatory(self):
        result = evaluate_colour_guidance()
        self.assertIsNone(result["colour"])
        self.assertIsNone(result["skin_tone"])
        self.assertFalse(result["has_guidance"])
        self.assertEqual(result["advisories"], [])
        self.assertIsNone(result["summary_text"])
        self.assertEqual(result["advisory_note"], ADVISORY_NOTE)

    def test_colour_only_returns_brief_colour_pairing_advice(self):
        result = evaluate_colour_guidance(colour="Navy")
        self.assertEqual(result["colour"], "Navy")
        self.assertIsNone(result["skin_tone"])
        self.assertTrue(result["has_guidance"])
        self.assertEqual(len(result["advisories"]), 1)
        self.assertEqual(result["advisories"][0]["kind"], "colour")
        self.assertEqual(result["advisories"][0]["selected"], "Navy")
        self.assertTrue(len(result["advisories"][0]["advice"]) > 10)
        self.assertIn(result["advisories"][0]["advice"], result["summary_text"])

    def test_skin_tone_only_returns_brief_matching_advice(self):
        result = evaluate_colour_guidance(skin_tone="Medium / Wheatish")
        self.assertIsNone(result["colour"])
        self.assertEqual(result["skin_tone"], "Medium / Wheatish")
        self.assertTrue(result["has_guidance"])
        self.assertEqual(len(result["advisories"]), 1)
        self.assertEqual(result["advisories"][0]["kind"], "skin_tone")
        self.assertEqual(result["advisories"][0]["selected"], "Medium / Wheatish")

    def test_both_colour_and_skin_tone_preserve_both_advisories(self):
        result = evaluate_colour_guidance(colour="Emerald Green", skin_tone="Deep / Rich")
        self.assertTrue(result["has_guidance"])
        self.assertEqual(len(result["advisories"]), 2)
        kinds = [item["kind"] for item in result["advisories"]]
        self.assertEqual(kinds, ["colour", "skin_tone"])


class ColourGuidanceApiTests(APITestCase):
    def setUp(self):
        self.source = RetailerSource.objects.create(
            name="Fixture Retailer",
            domain="fixture.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        self.kurta = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/linen-kurta",
            name="Fixture Linen Kurta",
            description="Breathable everyday traditional kurta",
            image_url="https://images.example.pk/linen-kurta.jpg",
            price_amount="2499.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.kurta,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.kurta.canonical_url,
            label="Buy online",
            is_usable=True,
        )

    def test_search_options_exposes_colour_and_skin_tone_options(self):
        response = self.client.get(reverse("discovery:search-options"))
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["colour_options"], list(COLOUR_OPTIONS))
        self.assertEqual(response.data["skin_tone_options"], list(SKIN_TONE_OPTIONS))

    def test_guidance_endpoint_allows_guest_and_empty_selection(self):
        response = self.client.get(reverse("discovery:colour-guidance"))
        self.assertEqual(response.status_code, 200)
        self.assertFalse(response.data["has_guidance"])
        self.assertEqual(response.data["advisories"], [])

    def test_guidance_endpoint_returns_advice_for_colour_and_skin_tone(self):
        response = self.client.get(
            reverse("discovery:colour-guidance"),
            {"colour": "Maroon", "skin_tone": "Olive"},
        )
        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.data["has_guidance"])
        self.assertEqual(len(response.data["advisories"]), 2)
        self.assertEqual(response.data["colour"], "Maroon")
        self.assertEqual(response.data["skin_tone"], "Olive")

    def test_guidance_endpoint_rejects_unsupported_option(self):
        bad_colour = self.client.get(
            reverse("discovery:colour-guidance"), {"colour": "Neon Ultramarine"}
        )
        self.assertEqual(bad_colour.status_code, 400)

        bad_tone = self.client.get(
            reverse("discovery:colour-guidance"), {"skin_tone": "Invalid Tone"}
        )
        self.assertEqual(bad_tone.status_code, 400)

    def test_guidance_does_not_filter_or_exclude_search_results(self):
        # Search results must remain identical regardless of any guidance option selected.
        baseline = self.client.post(
            reverse("discovery:search"),
            {"style_query": "linen kurta"},
            format="json",
        )
        self.assertEqual(baseline.status_code, 200)
        self.assertEqual(len(baseline.data["exact_matches"]), 1)

        guidance = self.client.get(
            reverse("discovery:colour-guidance"),
            {"colour": "Black", "skin_tone": "Fair"},
        )
        self.assertEqual(guidance.status_code, 200)
        self.assertTrue(guidance.data["has_guidance"])

        after_guidance = self.client.post(
            reverse("discovery:search"),
            {"style_query": "linen kurta"},
            format="json",
        )
        self.assertEqual(after_guidance.status_code, 200)
        self.assertEqual(
            after_guidance.data["exact_matches"], baseline.data["exact_matches"]
        )
