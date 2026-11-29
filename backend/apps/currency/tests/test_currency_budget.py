import json
import uuid
from decimal import Decimal
from unittest.mock import patch

import httpx
from django.contrib.auth import get_user_model
from django.test import TestCase
from rest_framework.test import APIClient
from rest_framework_simplejwt.tokens import RefreshToken

from apps.catalog.models import Listing, RetailerSource
from apps.currency.services import (
    CurrencyConversionError,
    ExchangeRateQuote,
    FrankfurterV2Client,
    evaluate_outfit_budget,
)
from apps.outfit.models import Outfit, OutfitItem

User = get_user_model()


def _make_user(email=None):
    return User.objects.create_user(
        email=email or f"s10_{uuid.uuid4().hex[:8]}@example.com",
        password="Strong-S10-Password!",
    )


def _authed_client(user):
    client = APIClient()
    token = RefreshToken.for_user(user)
    client.credentials(HTTP_AUTHORIZATION=f"Bearer {token.access_token}")
    return client


def _make_source():
    return RetailerSource.objects.create(
        name="Approved Store",
        domain=f"store-{uuid.uuid4().hex[:8]}.example.pk",
        access_status=RetailerSource.AccessStatus.APPROVED,
        extraction_enabled=True,
    )


def _make_listing(source, *, name="Kurta", price_amount=Decimal("2500.00"), currency="PKR"):
    return Listing.objects.create(
        source=source,
        canonical_url=f"https://{source.domain}/p/{uuid.uuid4().hex}",
        image_url=f"https://{source.domain}/img.jpg",
        name=name,
        price_amount=price_amount,
        currency=currency,
    )


class FakeRateProvider:
    def __init__(self, quotes=None, fail_currencies=None):
        self.quotes = quotes or {}
        self.fail_currencies = set(fail_currencies or [])
        self.calls = []

    def get_rate_to_pkr(self, base_currency: str) -> ExchangeRateQuote:
        self.calls.append(base_currency)
        if base_currency in self.fail_currencies or base_currency not in self.quotes:
            raise CurrencyConversionError(
                f"Currency conversion unavailable for {base_currency} to PKR."
            )
        return self.quotes[base_currency]


class FrankfurterV2ClientTests(TestCase):
    def _client_with_handler(self, handler):
        transport = httpx.MockTransport(handler)
        return FrankfurterV2Client(client=httpx.Client(transport=transport))

    def test_valid_frankfurter_v2_response_parses_rate_and_date(self):
        def handler(request):
            self.assertEqual(request.url.params.get("base"), "USD")
            self.assertEqual(request.url.params.get("quotes"), "PKR")
            return httpx.Response(
                200,
                json=[{"date": "2026-11-27", "base": "USD", "quote": "PKR", "rate": 278.5}],
            )

        quote = self._client_with_handler(handler).get_rate_to_pkr("USD")
        self.assertEqual(quote.base_currency, "USD")
        self.assertEqual(quote.quote_currency, "PKR")
        self.assertEqual(quote.rate, Decimal("278.5"))
        self.assertEqual(quote.rate_date, "2026-11-27")

    def test_http_error_raises_conversion_error(self):
        client = self._client_with_handler(lambda _req: httpx.Response(503, text="Down"))
        with self.assertRaises(CurrencyConversionError):
            client.get_rate_to_pkr("USD")

    def test_network_exception_raises_conversion_error(self):
        def handler(_req):
            raise httpx.ConnectError("Network unreachable")

        client = self._client_with_handler(handler)
        with self.assertRaises(CurrencyConversionError):
            client.get_rate_to_pkr("USD")

    def test_invalid_json_raises_conversion_error(self):
        client = self._client_with_handler(lambda _req: httpx.Response(200, text="not-json"))
        with self.assertRaises(CurrencyConversionError):
            client.get_rate_to_pkr("USD")

    def test_missing_date_or_missing_rate_raises_conversion_error(self):
        client_no_date = self._client_with_handler(
            lambda _req: httpx.Response(
                200,
                json=[{"base": "USD", "quote": "PKR", "rate": 278.5}],
            )
        )
        with self.assertRaises(CurrencyConversionError):
            client_no_date.get_rate_to_pkr("USD")

        client_zero_rate = self._client_with_handler(
            lambda _req: httpx.Response(
                200,
                json=[{"date": "2026-11-27", "base": "USD", "quote": "PKR", "rate": 0}],
            )
        )
        with self.assertRaises(CurrencyConversionError):
            client_zero_rate.get_rate_to_pkr("USD")

    def test_unsupported_currency_code_rejected(self):
        client = self._client_with_handler(lambda _req: httpx.Response(200, json=[]))
        with self.assertRaises(CurrencyConversionError):
            client.get_rate_to_pkr("XYZ1")
        with self.assertRaises(CurrencyConversionError):
            client.get_rate_to_pkr("ZZZ")


class OutfitCurrencyEvaluationServiceTests(TestCase):
    def setUp(self):
        self.user = _make_user()
        self.source = _make_source()
        self.outfit = Outfit.objects.create(user=self.user, name="Test Outfit")

    def test_pkr_native_items_do_not_call_external_provider(self):
        l1 = _make_listing(self.source, name="Kurta", price_amount=Decimal("2500.00"), currency="PKR")
        l2 = _make_listing(self.source, name="Trouser", price_amount=Decimal("1500.00"), currency="PKR")
        OutfitItem.objects.create(outfit=self.outfit, listing=l1, position=0)
        OutfitItem.objects.create(outfit=self.outfit, listing=l2, position=1)

        provider = FakeRateProvider()
        result = evaluate_outfit_budget(self.outfit, budget_pkr=Decimal("4000.00"), rate_provider=provider)
        self.assertEqual(provider.calls, [])
        self.assertTrue(result["is_complete"])
        self.assertEqual(result["total_pkr"], "4000.00")
        self.assertEqual(result["budget_status"], "WITHIN_BUDGET")
        self.assertEqual(result["rate_dates"], [])

    def test_single_foreign_currency_conversion_and_rounding(self):
        # 19.99 * 278.555 = 5568.31445 -> 5568.31 (ROUND_HALF_UP)
        l1 = _make_listing(self.source, name="Jacket", price_amount=Decimal("19.99"), currency="USD")
        OutfitItem.objects.create(outfit=self.outfit, listing=l1, position=0)

        provider = FakeRateProvider(
            quotes={"USD": ExchangeRateQuote("USD", "PKR", Decimal("278.555"), "2026-11-27")}
        )
        result = evaluate_outfit_budget(self.outfit, budget_pkr=Decimal("5568.30"), rate_provider=provider)
        self.assertTrue(result["is_complete"])
        self.assertEqual(result["total_pkr"], "5568.31")
        self.assertEqual(result["budget_status"], "OVER_BUDGET")
        self.assertEqual(result["rate_dates"], ["2026-11-27"])
        self.assertEqual(result["items"][0]["original_price"], {"amount": "19.99", "currency": "USD"})
        self.assertEqual(result["items"][0]["converted_pkr_amount"], "5568.31")
        self.assertEqual(result["items"][0]["rate_date"], "2026-11-27")

    def test_mixed_currency_outfit_deduplicates_within_request(self):
        l1 = _make_listing(self.source, name="Shirt", price_amount=Decimal("20.00"), currency="USD")
        l2 = _make_listing(self.source, name="Scarf", price_amount=Decimal("10.00"), currency="USD")
        l3 = _make_listing(self.source, name="Shalwar", price_amount=Decimal("3000.00"), currency="PKR")
        OutfitItem.objects.create(outfit=self.outfit, listing=l1, position=0)
        OutfitItem.objects.create(outfit=self.outfit, listing=l2, position=1)
        OutfitItem.objects.create(outfit=self.outfit, listing=l3, position=2)

        provider = FakeRateProvider(
            quotes={"USD": ExchangeRateQuote("USD", "PKR", Decimal("280.00"), "2026-11-27")}
        )
        result = evaluate_outfit_budget(self.outfit, budget_pkr=None, rate_provider=provider)
        self.assertEqual(provider.calls, ["USD"])
        self.assertTrue(result["is_complete"])
        self.assertEqual(result["total_pkr"], "11400.00")
        self.assertEqual(result["budget_status"], "NOT_PROVIDED")

    def test_missing_price_marks_incomplete_and_prevents_budget_classification(self):
        l1 = _make_listing(self.source, name="Kurta", price_amount=Decimal("2500.00"), currency="PKR")
        l2 = _make_listing(self.source, name="Mystery Coat", price_amount=None, currency=None)
        OutfitItem.objects.create(outfit=self.outfit, listing=l1, position=0)
        OutfitItem.objects.create(outfit=self.outfit, listing=l2, position=1)

        result = evaluate_outfit_budget(self.outfit, budget_pkr=Decimal("10000.00"), rate_provider=FakeRateProvider())
        self.assertFalse(result["is_complete"])
        self.assertIsNone(result["total_pkr"])
        self.assertEqual(result["budget_status"], "UNAVAILABLE")
        self.assertEqual(len(result["items"]), 2)
        self.assertEqual(result["items"][1]["conversion_status"], "MISSING_PRICE")
        self.assertTrue(result["incomplete_reasons"])

    def test_failed_conversion_marks_incomplete_and_prevents_budget_classification(self):
        l1 = _make_listing(self.source, name="Kurta", price_amount=Decimal("2500.00"), currency="PKR")
        l2 = _make_listing(self.source, name="Imported Top", price_amount=Decimal("50.00"), currency="EUR")
        OutfitItem.objects.create(outfit=self.outfit, listing=l1, position=0)
        OutfitItem.objects.create(outfit=self.outfit, listing=l2, position=1)

        provider = FakeRateProvider(fail_currencies={"EUR"})
        result = evaluate_outfit_budget(self.outfit, budget_pkr=Decimal("50000.00"), rate_provider=provider)
        self.assertFalse(result["is_complete"])
        self.assertIsNone(result["total_pkr"])
        self.assertEqual(result["budget_status"], "UNAVAILABLE")
        self.assertEqual(result["items"][1]["conversion_status"], "CONVERSION_FAILED")


class OutfitBudgetApiTests(TestCase):
    def setUp(self):
        self.user = _make_user()
        self.client = _authed_client(self.user)
        self.source = _make_source()
        self.outfit = Outfit.objects.create(user=self.user, name="API Outfit")
        l1 = _make_listing(self.source, name="Shirt", price_amount=Decimal("10.00"), currency="USD")
        OutfitItem.objects.create(outfit=self.outfit, listing=l1, position=0)

    def test_unauthenticated_request_rejected(self):
        resp = APIClient().get(f"/api/v1/outfit/{self.outfit.id}/budget/")
        self.assertEqual(resp.status_code, 401)

    def test_other_users_outfit_returns_404(self):
        other = _authed_client(_make_user())
        resp = other.get(f"/api/v1/outfit/{self.outfit.id}/budget/")
        self.assertEqual(resp.status_code, 404)

    def test_invalid_budget_query_param_returns_400(self):
        resp = self.client.get(f"/api/v1/outfit/{self.outfit.id}/budget/?budget_pkr=-10")
        self.assertEqual(resp.status_code, 400)
        resp2 = self.client.get(f"/api/v1/outfit/{self.outfit.id}/budget/?budget_pkr=abc")
        self.assertEqual(resp2.status_code, 400)

    @patch("apps.currency.services.FrankfurterV2Client.get_rate_to_pkr")
    def test_api_returns_complete_budget_evaluation(self, mock_rate):
        mock_rate.return_value = ExchangeRateQuote("USD", "PKR", Decimal("278.00"), "2026-11-27")
        resp = self.client.get(f"/api/v1/outfit/{self.outfit.id}/budget/?budget_pkr=3000")
        self.assertEqual(resp.status_code, 200)
        data = resp.json()
        self.assertTrue(data["is_complete"])
        self.assertEqual(data["total_pkr"], "2780.00")
        self.assertEqual(data["budget_status"], "WITHIN_BUDGET")
        self.assertEqual(data["rate_dates"], ["2026-11-27"])
