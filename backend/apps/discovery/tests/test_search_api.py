from datetime import datetime, timezone

from django.test import override_settings
from django.urls import reverse
from rest_framework.test import APITestCase

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource


@override_settings(SERPER_API_KEY="")
class SearchApiTests(APITestCase):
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
            retailer_updated_at=datetime(2026, 11, 20, tzinfo=timezone.utc),
        )
        PurchaseRoute.objects.create(
            listing=self.kurta,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.kurta.canonical_url,
            label="Buy online",
            is_usable=True,
        )

        self.shirt = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/cotton-shirt",
            name="Fixture Cotton Shirt",
            image_url="https://images.example.pk/cotton-shirt.jpg",
            price_amount=None,
            currency=None,
            stock_status=Listing.StockStatus.UNKNOWN,
            has_conflicts=True,
        )
        PurchaseRoute.objects.create(
            listing=self.shirt,
            kind=PurchaseRoute.Kind.STORE,
            location_text="MM Alam Road, Lahore",
            label="Lahore store",
            is_usable=True,
        )

        self.usd_blazer = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/formal-blazer",
            name="Tailored Formal Blazer",
            image_url="https://images.example.pk/blazer.jpg",
            price_amount="45.00",
            currency="USD",
            stock_status=Listing.StockStatus.UNKNOWN,
        )
        PurchaseRoute.objects.create(
            listing=self.usd_blazer,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.usd_blazer.canonical_url,
            label="Buy online",
            is_usable=True,
        )

    def test_search_options_endpoint_is_public_and_excludes_removed_fr02_clarification(self):
        response = self.client.get(reverse("discovery:search-options"))
        self.assertEqual(response.status_code, 200)
        self.assertIn("Casual", response.data["predefined_styles"])
        self.assertIn("Everyday", response.data["occasions"])
        self.assertNotIn("clarification", response.data)

    def test_guest_search_with_style_alone_and_written_query(self):
        response = self.client.post(
            reverse("discovery:search"),
            {"style_query": "linen kurta"},
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["match_status"], "EXACT_MATCH")
        self.assertEqual(len(response.data["exact_matches"]), 1)
        self.assertEqual(response.data["exact_matches"][0]["name"], "Fixture Linen Kurta")
        self.assertEqual(response.data["exact_matches"][0]["match_label"], "Exact match")
        self.assertEqual(response.data["closest_alternatives"], [])
        self.assertNotIn("clarification", response.data)
        self.assertEqual(response.data["summary"]["provider_mode"], "deterministic")
        self.assertNotIn("is_mocked", response.data["summary"])

    def test_predefined_style_with_occasion_and_budget_filters_correctly(self):
        response = self.client.post(
            reverse("discovery:search"),
            {
                "predefined_style": "Traditional / Ethnic",
                "occasion": "Everyday",
                "budget_pkr": "3000.00",
            },
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["match_status"], "EXACT_MATCH")
        self.assertEqual(
            [item["name"] for item in response.data["exact_matches"]],
            ["Fixture Linen Kurta"],
        )

    def test_budget_conflict_preserves_criteria_names_conflict_and_labels_closest_alternative(self):
        response = self.client.post(
            reverse("discovery:search"),
            {
                "style_query": "linen kurta",
                "occasion": "Everyday",
                "budget_pkr": "1500.00",
            },
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["match_status"], "CLOSEST_ALTERNATIVES")
        self.assertEqual(response.data["exact_matches"], [])
        self.assertEqual(response.data["criteria"]["budget_pkr"], "1500.00")
        self.assertEqual(response.data["criteria"]["style_query"], "linen kurta")
        self.assertEqual(response.data["criteria"]["occasion"], "Everyday")
        self.assertGreaterEqual(len(response.data["conflicts"]), 1)
        self.assertIn("budget_pkr", response.data["conflicts"][0]["conflicting_fields"])
        self.assertEqual(len(response.data["closest_alternatives"]), 1)
        alt = response.data["closest_alternatives"][0]
        self.assertEqual(alt["match_label"], "Closest alternative")
        self.assertTrue(any("budget" in reason.lower() for reason in alt["unmet_criteria"]))

    def test_foreign_currency_is_not_treated_as_pkr_budget_match(self):
        response = self.client.post(
            reverse("discovery:search"),
            {
                "predefined_style": "Formal",
                "style_query": "blazer",
                "budget_pkr": "1000.00",
            },
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["exact_matches"], [])
        self.assertEqual(len(response.data["closest_alternatives"]), 1)
        alt = response.data["closest_alternatives"][0]
        self.assertEqual(alt["price"], {"amount": "45.00", "currency": "USD"})
        self.assertTrue(any("USD" in reason for reason in alt["unmet_criteria"]))

    def test_conflicting_style_and_occasion_inputs_are_named_and_preserved(self):
        response = self.client.post(
            reverse("discovery:search"),
            {
                "predefined_style": "Formal",
                "style_query": "casual cotton shirt",
                "occasion": "Wedding / Festive",
            },
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["criteria"]["predefined_style"], "Formal")
        self.assertEqual(response.data["criteria"]["style_query"], "casual cotton shirt")
        self.assertTrue(
            any("predefined_style" in c["conflicting_fields"] for c in response.data["conflicts"])
        )

    def test_no_suitable_results_does_not_fabricate_alternatives(self):
        response = self.client.post(
            reverse("discovery:search"),
            {"style_query": "velvet winter parka"},
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["match_status"], "NO_RESULTS")
        self.assertEqual(response.data["exact_matches"], [])
        self.assertEqual(response.data["closest_alternatives"], [])
        self.assertIn("No suitable results", response.data["explanation"])

    def test_excluded_non_clothing_terms_do_not_return_shoes(self):
        response = self.client.post(
            reverse("discovery:search"),
            {"style_query": "leather shoes"},
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["match_status"], "NO_RESULTS")
        self.assertIn("excluded", response.data["explanation"].lower())

    def test_validation_rejects_empty_style_and_non_positive_budget(self):
        empty = self.client.post(reverse("discovery:search"), {}, format="json")
        self.assertEqual(empty.status_code, 400)

        bad_budget = self.client.post(
            reverse("discovery:search"),
            {"style_query": "kurta", "budget_pkr": "-50"},
            format="json",
        )
        self.assertEqual(bad_budget.status_code, 400)

    def test_city_targeting_preserves_city_without_inventing_one(self):
        response = self.client.post(
            reverse("discovery:search"),
            {"style_query": "cotton shirt", "city": "Lahore"},
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["criteria"]["city"], "Lahore")
        self.assertEqual(response.data["match_status"], "EXACT_MATCH")
        self.assertEqual(
            [item["name"] for item in response.data["exact_matches"]],
            ["Fixture Cotton Shirt"],
        )

        other_city = self.client.post(
            reverse("discovery:search"),
            {"style_query": "cotton shirt", "city": "Karachi"},
            format="json",
        )
        self.assertEqual(other_city.status_code, 200)
        self.assertEqual(other_city.data["match_status"], "CLOSEST_ALTERNATIVES")
        self.assertEqual(other_city.data["exact_matches"], [])
        self.assertTrue(
            any("Karachi" in reason for reason in other_city.data["closest_alternatives"][0]["unmet_criteria"])
        )

    def test_discovery_does_not_import_catalog_models_or_serper_directly(self):
        from pathlib import Path

        discovery_dir = Path(__file__).resolve().parents[1]
        for py_file in discovery_dir.rglob("*.py"):
            if "tests" in py_file.parts:
                continue
            content = py_file.read_text()
            self.assertNotIn("apps.catalog.models", content)
            self.assertNotIn("serper", content.lower())
            self.assertNotIn("httpx", content.lower())
