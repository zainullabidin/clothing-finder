import re
import time
from decimal import Decimal

from apps.catalog.services.live_discovery import (
    DiscoveryExecutionResult,
    discover_and_ingest_listings,
)
from apps.catalog.services.normalizer import EXCLUDED_TERMS
from apps.catalog.services.search import CatalogListingRecord, get_eligible_listing_candidates

from .summarizer import build_summarization_input, get_search_summarizer

PREDEFINED_STYLES = (
    "Casual",
    "Formal",
    "Traditional / Ethnic",
    "Festive",
    "Smart Casual",
    "Minimalist",
)

OCCASIONS = (
    "Everyday",
    "Office / Work",
    "University",
    "Wedding / Festive",
    "Evening / Dinner",
)

STYLE_KEYWORDS = {
    "Casual": {
        "casual", "cotton", "shirt", "tee", "t-shirt", "polo",
        "chino", "denim", "jeans", "everyday", "kurta", "lawn",
    },
    "Formal": {
        "formal", "blazer", "suit", "trouser", "dress", "waistcoat",
        "sherwani", "silk", "tailored",
    },
    "Traditional / Ethnic": {
        "kurta", "shalwar", "kameez", "lawn", "khaddar", "embroidered",
        "dupatta", "sherwani", "ethnic", "traditional", "linen",
    },
    "Festive": {
        "festive", "embroidered", "silk", "velvet", "bridal",
        "wedding", "chiffon", "organza", "jacquard",
    },
    "Smart Casual": {
        "smart", "linen", "chino", "oxford", "polo", "button",
        "shirt", "kurta",
    },
    "Minimalist": {
        "minimalist", "solid", "plain", "linen", "cotton",
        "monochrome", "basic",
    },
}

OCCASION_KEYWORDS = {
    "Everyday": {"everyday", "casual", "cotton", "shirt", "kurta", "lawn", "denim", "linen"},
    "Office / Work": {"office", "work", "formal", "shirt", "trouser", "blazer", "smart", "cotton"},
    "University": {"university", "casual", "cotton", "shirt", "kurta", "denim", "linen"},
    "Wedding / Festive": {
        "wedding", "festive", "embroidered", "silk", "sherwani", "chiffon", "velvet", "formal",
    },
    "Evening / Dinner": {"evening", "dinner", "formal", "smart", "silk", "linen", "kurta"},
}

STOPWORDS = {"a", "an", "and", "for", "in", "of", "on", "or", "style", "the", "with"}


def _tokenize(text: str | None) -> list[str]:
    if not text:
        return []
    raw_tokens = re.findall(r"[a-z0-9]+", text.lower())
    return [token for token in raw_tokens if token not in STOPWORDS]


def _listing_text(record: CatalogListingRecord) -> str:
    parts = [
        record.name or "",
        record.description or "",
        record.source_name or "",
        *record.fact_texts,
        *record.store_locations,
    ]
    return " ".join(parts).lower()


def _detect_input_conflicts(
    *,
    predefined_style: str | None,
    style_query: str | None,
    occasion: str | None,
) -> list[dict]:
    conflicts: list[dict] = []
    query_tokens = set(_tokenize(style_query))

    if predefined_style == "Formal" and (query_tokens & {"casual", "loungewear", "streetwear", "hoodie"}):
        conflicts.append(
            {
                "code": "STYLE_CONFLICT",
                "conflicting_fields": ["predefined_style", "style_query"],
                "message": (
                    "Predefined style 'Formal' conflicts with your written description referencing casual wear."
                ),
                "suggested_actions": ["Change predefined style", "Edit style description"],
            }
        )
    elif predefined_style == "Casual" and (query_tokens & {"formal", "bridal", "tuxedo", "sherwani"}):
        conflicts.append(
            {
                "code": "STYLE_CONFLICT",
                "conflicting_fields": ["predefined_style", "style_query"],
                "message": (
                    "Predefined style 'Casual' conflicts with your written description referencing formal wear."
                ),
                "suggested_actions": ["Change predefined style", "Edit style description"],
            }
        )

    if predefined_style == "Casual" and occasion == "Wedding / Festive":
        conflicts.append(
            {
                "code": "STYLE_OCCASION_CONFLICT",
                "conflicting_fields": ["predefined_style", "occasion"],
                "message": (
                    "Predefined style 'Casual' may conflict with occasion 'Wedding / Festive'."
                ),
                "suggested_actions": ["Change predefined style", "Change or clear occasion"],
            }
        )
    return conflicts


def _evaluate_candidate(
    record: CatalogListingRecord,
    *,
    predefined_style: str | None,
    query_tokens: list[str],
    occasion: str | None,
    budget_pkr: Decimal | None,
    city: str | None,
) -> tuple[bool, list[str], bool]:
    """Return (is_style_relevant, unmet_criteria, budget_only_miss)."""
    text = _listing_text(record)
    words = set(re.findall(r"[a-z0-9]+", text))

    unmet_criteria: list[str] = []
    style_matched_count = 0
    budget_failed = False

    if predefined_style:
        keywords = STYLE_KEYWORDS.get(predefined_style, set())
        if words & keywords:
            style_matched_count += 1
        else:
            unmet_criteria.append(f"Does not match predefined style '{predefined_style}'")

    if query_tokens:
        matched_tokens = [token for token in query_tokens if token in words]
        missing_tokens = [token for token in query_tokens if token not in words]
        style_matched_count += len(matched_tokens)
        if missing_tokens:
            unmet_criteria.append(
                f"Does not match query terms: {', '.join(missing_tokens)}"
            )

    if style_matched_count == 0:
        return False, unmet_criteria, False

    if occasion:
        occ_keywords = OCCASION_KEYWORDS.get(occasion, set())
        if not (words & occ_keywords):
            unmet_criteria.append(f"Not tagged for occasion '{occasion}'")

    if budget_pkr is not None:
        if record.price_amount is None or not record.currency:
            budget_failed = True
            unmet_criteria.append(
                f"Price unavailable to verify budget PKR {budget_pkr:.2f}"
            )
        elif record.currency != "PKR":
            budget_failed = True
            unmet_criteria.append(
                f"Price currency {record.currency} cannot be compared against budget PKR {budget_pkr:.2f} without conversion"
            )
        elif record.price_amount > budget_pkr:
            budget_failed = True
            unmet_criteria.append(
                f"Exceeds budget PKR {budget_pkr:.2f} (listed at PKR {record.price_amount:.2f})"
            )

    if city:
        city_lower = city.lower()
        city_matched = any(city_lower in loc.lower() for loc in record.store_locations)
        if not city_matched:
            unmet_criteria.append(f"No confirmed store location in {city}")

    budget_only_miss = budget_failed and all(
        ("budget" in reason.lower() or "price" in reason.lower())
        for reason in unmet_criteria
    )
    return True, unmet_criteria, budget_only_miss


def execute_clothing_search(
    *,
    predefined_style: str | None = None,
    style_query: str | None = None,
    occasion: str | None = None,
    budget_pkr: Decimal | None = None,
    city: str | None = None,
    page: int = 1,
    page_size: int = 20,
) -> dict:
    started = time.perf_counter()

    clean_predefined = predefined_style.strip() if predefined_style and predefined_style.strip() else None
    clean_query = style_query.strip() if style_query and style_query.strip() else None
    clean_occasion = occasion.strip() if occasion and occasion.strip() else None
    clean_city = city.strip() if city and city.strip() else None

    raw_query_tokens = _tokenize(clean_query)
    excluded_requested = sorted(set(raw_query_tokens) & EXCLUDED_TERMS)
    effective_query_tokens = [t for t in raw_query_tokens if t not in EXCLUDED_TERMS]

    only_excluded_terms = bool(
        excluded_requested and not effective_query_tokens and not clean_predefined
    )
    if only_excluded_terms:
        discovery_result = DiscoveryExecutionResult(status="skipped_excluded_terms")
    else:
        discovery_result = discover_and_ingest_listings(
            predefined_style=clean_predefined,
            style_query=clean_query,
            occasion=clean_occasion,
            city=clean_city,
        )

    candidates = get_eligible_listing_candidates()
    conflicts = _detect_input_conflicts(
        predefined_style=clean_predefined,
        style_query=clean_query,
        occasion=clean_occasion,
    )

    exact_matches: list[dict] = []
    closest_alternatives: list[dict] = []
    budget_conflict_prices: list[Decimal] = []

    has_input_style_conflict = any(
        c["code"] in {"STYLE_CONFLICT", "STYLE_OCCASION_CONFLICT"} for c in conflicts
    )

    # If user typed only excluded non-clothing terms (e.g. "shoes") and no predefined style,
    # do not match clothing items against excluded terms.
    if not (excluded_requested and not effective_query_tokens and not clean_predefined):
        for record in candidates:
            relevant, unmet_criteria, budget_only_miss = _evaluate_candidate(
                record,
                predefined_style=clean_predefined,
                query_tokens=effective_query_tokens,
                occasion=clean_occasion,
                budget_pkr=budget_pkr,
                city=clean_city,
            )
            if not relevant:
                continue

            item_payload = dict(record.serialized)
            if not unmet_criteria and not has_input_style_conflict:
                item_payload["match_label"] = "Exact match"
                item_payload["unmet_criteria"] = []
                exact_matches.append(item_payload)
            else:
                if has_input_style_conflict and not unmet_criteria:
                    unmet_criteria = ["Entered preferences contain a conflict"]
                item_payload["match_label"] = "Closest alternative"
                item_payload["unmet_criteria"] = unmet_criteria
                closest_alternatives.append(item_payload)
                if (
                    budget_only_miss
                    and budget_pkr is not None
                    and record.currency == "PKR"
                    and record.price_amount is not None
                    and record.price_amount > budget_pkr
                ):
                    budget_conflict_prices.append(record.price_amount)

    if not exact_matches and budget_conflict_prices and budget_pkr is not None:
        min_price = min(budget_conflict_prices)
        conflicts.append(
            {
                "code": "BUDGET_CONFLICT",
                "conflicting_fields": ["budget_pkr", "style"],
                "message": (
                    f"Matching items start at PKR {min_price:.2f}, which conflicts with your budget of PKR {budget_pkr:.2f}."
                ),
                "suggested_actions": ["Increase or clear budget", "Adjust style criteria"],
            }
        )

    if exact_matches:
        match_status = "EXACT_MATCH"
        explanation = f"Found {len(exact_matches)} exact match(es) satisfying your selected criteria."
    elif closest_alternatives:
        match_status = "CLOSEST_ALTERNATIVES"
        explanation = (
            "No exact match was found for your selected criteria. "
            "Showing closest alternatives without modifying your preferences."
        )
    else:
        match_status = "NO_RESULTS"
        if excluded_requested:
            explanation = (
                "No suitable results are available. Shoes and accessories are excluded from Clothing Finder."
            )
        elif discovery_result.notice:
            explanation = f"No suitable results are available. {discovery_result.notice}"
        else:
            explanation = "No suitable results are available for your selected criteria."

    if excluded_requested and (exact_matches or closest_alternatives):
        explanation = (
            f"{explanation} Note: non-clothing terms ({', '.join(excluded_requested)}) are excluded."
        )

    safe_page_size = min(max(page_size, 1), 20)
    safe_page = max(page, 1)
    start = (safe_page - 1) * safe_page_size
    end = start + safe_page_size

    criteria_echo = {
        "predefined_style": clean_predefined,
        "style_query": clean_query,
        "occasion": clean_occasion,
        "budget_pkr": f"{budget_pkr:.2f}" if budget_pkr is not None else None,
        "city": clean_city,
    }

    summarizer_input = build_summarization_input(
        criteria={**criteria_echo, "budget_pkr": budget_pkr},
        match_status=match_status,
        exact_matches=exact_matches,
        closest_alternatives=closest_alternatives,
        conflicts=conflicts,
    )
    summary = get_search_summarizer().summarize(summarizer_input)
    elapsed_ms = int((time.perf_counter() - started) * 1000)

    return {
        "criteria": criteria_echo,
        "match_status": match_status,
        "explanation": explanation,
        "conflicts": conflicts,
        "discovery": discovery_result.to_dict(),
        "summary": summary.to_dict(),
        "exact_matches": exact_matches[start:end],
        "closest_alternatives": closest_alternatives[start:end],
        "total_exact_matches": len(exact_matches),
        "total_closest_alternatives": len(closest_alternatives),
        "elapsed_ms": elapsed_ms,
    }
