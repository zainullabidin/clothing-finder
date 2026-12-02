from dataclasses import dataclass
from datetime import date
from decimal import Decimal, InvalidOperation, ROUND_HALF_UP
from typing import Protocol

import httpx

TARGET_CURRENCY = "PKR"
TWO_PLACES = Decimal("0.01")
FRANKFURTER_V2_RATES_URL = "https://api.frankfurter.dev/v2/rates"


class CurrencyConversionError(RuntimeError):
    """Raised when a required Frankfurter v2 exchange rate cannot be obtained."""


@dataclass(frozen=True)
class ExchangeRateQuote:
    base_currency: str
    quote_currency: str
    rate: Decimal
    rate_date: str


class RateProvider(Protocol):
    def get_rate_to_pkr(self, base_currency: str) -> ExchangeRateQuote: ...


class FrankfurterV2Client:
    """Isolated Frankfurter v2 HTTP client for dated currency rates to PKR."""

    def __init__(self, client: httpx.Client | None = None, base_url: str = FRANKFURTER_V2_RATES_URL):
        self.client = client
        self.base_url = base_url

    def get_rate_to_pkr(self, base_currency: str) -> ExchangeRateQuote:
        code = (base_currency or "").strip().upper()
        if len(code) != 3 or not code.isalpha():
            raise CurrencyConversionError(f"Unsupported currency code: '{base_currency}'.")
        if code == TARGET_CURRENCY:
            return ExchangeRateQuote(
                base_currency=TARGET_CURRENCY,
                quote_currency=TARGET_CURRENCY,
                rate=Decimal("1"),
                rate_date="",
            )

        try:
            if self.client is not None:
                response = self.client.get(
                    self.base_url,
                    params={"base": code, "quotes": TARGET_CURRENCY},
                )
            else:
                with httpx.Client(timeout=httpx.Timeout(5.0, connect=3.0)) as owned_client:
                    response = owned_client.get(
                        self.base_url,
                        params={"base": code, "quotes": TARGET_CURRENCY},
                    )
        except httpx.HTTPError as exc:
            raise CurrencyConversionError(
                f"Currency provider request failed for {code} to {TARGET_CURRENCY}."
            ) from exc

        if response.status_code != 200:
            raise CurrencyConversionError(
                f"Currency provider returned HTTP {response.status_code} for {code} to {TARGET_CURRENCY}."
            )

        try:
            payload = response.json()
        except ValueError as exc:
            raise CurrencyConversionError(
                f"Invalid JSON from currency provider for {code} to {TARGET_CURRENCY}."
            ) from exc

        entry = self._extract_rate_entry(payload, code)
        raw_rate = entry.get("rate")
        raw_date = entry.get("date")

        if not isinstance(raw_date, str) or not raw_date.strip():
            raise CurrencyConversionError(
                f"Missing exchange-rate date from currency provider for {code} to {TARGET_CURRENCY}."
            )
        try:
            date.fromisoformat(raw_date.strip())
        except ValueError as exc:
            raise CurrencyConversionError(
                f"Invalid exchange-rate date '{raw_date}' for {code} to {TARGET_CURRENCY}."
            ) from exc

        if raw_rate is None or isinstance(raw_rate, bool):
            raise CurrencyConversionError(
                f"Missing exchange rate for {code} to {TARGET_CURRENCY}."
            )
        try:
            rate = Decimal(str(raw_rate))
        except (InvalidOperation, ValueError) as exc:
            raise CurrencyConversionError(
                f"Invalid exchange rate '{raw_rate}' for {code} to {TARGET_CURRENCY}."
            ) from exc

        if not rate.is_finite() or rate <= Decimal("0"):
            raise CurrencyConversionError(
                f"Non-positive exchange rate for {code} to {TARGET_CURRENCY}."
            )

        return ExchangeRateQuote(
            base_currency=code,
            quote_currency=TARGET_CURRENCY,
            rate=rate,
            rate_date=raw_date.strip(),
        )

    @staticmethod
    def _extract_rate_entry(payload, expected_base: str) -> dict:
        if isinstance(payload, list):
            for item in payload:
                if (
                    isinstance(item, dict)
                    and str(item.get("base", "")).upper() == expected_base
                    and str(item.get("quote", "")).upper() == TARGET_CURRENCY
                ):
                    return item
            raise CurrencyConversionError(
                f"Exchange rate for {expected_base} to {TARGET_CURRENCY} not found in provider response."
            )
        raise CurrencyConversionError(
            f"Unexpected currency provider response format for {expected_base} to {TARGET_CURRENCY}."
        )


def _quantize_pkr(amount: Decimal) -> Decimal:
    return amount.quantize(TWO_PLACES, rounding=ROUND_HALF_UP)


def evaluate_outfit_budget(
    outfit,
    *,
    budget_pkr: Decimal | None = None,
    rate_provider: RateProvider | None = None,
) -> dict:
    provider = rate_provider or FrankfurterV2Client()
    # Deduplicate identical currency lookups only within this single evaluation request
    # (no cross-request caching; exchange-rate caching remains unapproved per ADR-005).
    request_quotes: dict[str, ExchangeRateQuote | CurrencyConversionError] = {}

    item_results: list[dict] = []
    incomplete_reasons: list[str] = []
    running_total = Decimal("0.00")
    all_items_usable = True
    rate_dates: set[str] = set()

    for outfit_item in outfit.items.all():
        listing = outfit_item.listing
        label = listing.name or f"Item {outfit_item.id}"
        price_amount = listing.price_amount
        currency = (listing.currency or "").strip().upper() or None

        if price_amount is None or not currency:
            all_items_usable = False
            reason = f"'{label}' is missing a usable source price."
            incomplete_reasons.append(reason)
            item_results.append(
                {
                    "item_id": str(outfit_item.id),
                    "listing_id": str(listing.id),
                    "name": listing.name,
                    "original_price": (
                        {"amount": f"{price_amount:.2f}", "currency": currency}
                        if price_amount is not None and currency
                        else None
                    ),
                    "converted_pkr_amount": None,
                    "exchange_rate": None,
                    "rate_date": None,
                    "conversion_status": "MISSING_PRICE",
                    "unavailable_reason": reason,
                }
            )
            continue

        if currency == TARGET_CURRENCY:
            converted = _quantize_pkr(price_amount)
            running_total += converted
            item_results.append(
                {
                    "item_id": str(outfit_item.id),
                    "listing_id": str(listing.id),
                    "name": listing.name,
                    "original_price": {"amount": f"{price_amount:.2f}", "currency": currency},
                    "converted_pkr_amount": f"{converted:.2f}",
                    "exchange_rate": "1",
                    "rate_date": None,
                    "conversion_status": "NATIVE_PKR",
                    "unavailable_reason": None,
                }
            )
            continue

        if currency not in request_quotes:
            try:
                request_quotes[currency] = provider.get_rate_to_pkr(currency)
            except CurrencyConversionError as exc:
                request_quotes[currency] = exc

        outcome = request_quotes[currency]
        if isinstance(outcome, CurrencyConversionError):
            all_items_usable = False
            reason = str(outcome)
            if reason not in incomplete_reasons:
                incomplete_reasons.append(reason)
            item_results.append(
                {
                    "item_id": str(outfit_item.id),
                    "listing_id": str(listing.id),
                    "name": listing.name,
                    "original_price": {"amount": f"{price_amount:.2f}", "currency": currency},
                    "converted_pkr_amount": None,
                    "exchange_rate": None,
                    "rate_date": None,
                    "conversion_status": "CONVERSION_FAILED",
                    "unavailable_reason": reason,
                }
            )
            continue

        converted = _quantize_pkr(price_amount * outcome.rate)
        running_total += converted
        rate_dates.add(outcome.rate_date)
        item_results.append(
            {
                "item_id": str(outfit_item.id),
                "listing_id": str(listing.id),
                "name": listing.name,
                "original_price": {"amount": f"{price_amount:.2f}", "currency": currency},
                "converted_pkr_amount": f"{converted:.2f}",
                "exchange_rate": str(outcome.rate),
                "rate_date": outcome.rate_date,
                "conversion_status": "CONVERTED",
                "unavailable_reason": None,
            }
        )

    if all_items_usable:
        total_pkr_str = f"{_quantize_pkr(running_total):.2f}"
        if budget_pkr is None:
            budget_status = "NOT_PROVIDED"
        elif _quantize_pkr(running_total) <= budget_pkr:
            budget_status = "WITHIN_BUDGET"
        else:
            budget_status = "OVER_BUDGET"
    else:
        total_pkr_str = None
        budget_status = "UNAVAILABLE"

    return {
        "outfit_id": str(outfit.id),
        "outfit_name": outfit.name,
        "provider": "Frankfurter v2",
        "target_currency": TARGET_CURRENCY,
        "is_complete": all_items_usable,
        "total_pkr": total_pkr_str,
        "budget_pkr": f"{_quantize_pkr(budget_pkr):.2f}" if budget_pkr is not None else None,
        "budget_status": budget_status,
        "rate_dates": sorted(rate_dates),
        "incomplete_reasons": incomplete_reasons,
        "items": item_results,
    }
