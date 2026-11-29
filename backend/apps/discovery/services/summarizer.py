from abc import ABC, abstractmethod
from dataclasses import dataclass, field


@dataclass(frozen=True)
class SummarizationInput:
    """Sanitized non-personal input for search summarization."""

    criteria: dict
    match_status: str
    exact_match_count: int
    closest_alternative_count: int
    listing_facts: list[dict] = field(default_factory=list)
    conflicts: list[dict] = field(default_factory=list)


@dataclass(frozen=True)
class SearchSummary:
    text: str
    provider_mode: str
    is_mocked: bool
    clarification_active: bool = False
    limitations: list[str] = field(default_factory=list)

    def to_dict(self) -> dict:
        return {
            "text": self.text,
            "provider_mode": self.provider_mode,
            "is_mocked": self.is_mocked,
            "clarification_active": self.clarification_active,
            "limitations": list(self.limitations),
        }


class SearchSummarizer(ABC):
    """Provider-independent interface for S-01 AI-assisted search summarization."""

    @abstractmethod
    def summarize(self, payload: SummarizationInput) -> SearchSummary:
        raise NotImplementedError


def _compact_listing_fact(item: dict) -> dict:
    price = item.get("price")
    price_label = f"{price['currency']} {price['amount']}" if price else "Price unavailable"
    stock = item.get("stock") or {}
    source = item.get("source") or {}
    return {
        "name": item.get("name") or "Unnamed clothing item",
        "price": price_label,
        "stock_display": stock.get("display", "NA"),
        "source_name": source.get("name", "Unknown source"),
        "has_conflicts": bool(item.get("has_conflicts")),
        "unmet_criteria": list(item.get("unmet_criteria") or []),
    }


def build_summarization_input(
    *,
    criteria: dict,
    match_status: str,
    exact_matches: list[dict],
    closest_alternatives: list[dict],
    conflicts: list[dict],
) -> SummarizationInput:
    sanitized_criteria = {
        "predefined_style": criteria.get("predefined_style"),
        "style_query": criteria.get("style_query"),
        "occasion": criteria.get("occasion"),
        "budget_pkr": (
            f"{criteria['budget_pkr']:.2f}"
            if criteria.get("budget_pkr") is not None
            else None
        ),
        "city": criteria.get("city"),
    }
    combined = [_compact_listing_fact(item) for item in (exact_matches + closest_alternatives)[:5]]
    sanitized_conflicts = [
        {"code": c.get("code"), "message": c.get("message")}
        for c in conflicts
    ]
    return SummarizationInput(
        criteria=sanitized_criteria,
        match_status=match_status,
        exact_match_count=len(exact_matches),
        closest_alternative_count=len(closest_alternatives),
        listing_facts=combined,
        conflicts=sanitized_conflicts,
    )


class DeterministicMockSummarizer(SearchSummarizer):
    """Deterministic development/test summarizer; no external or paid AI calls."""

    PROVIDER_MODE = "deterministic_mock"

    def summarize(self, payload: SummarizationInput) -> SearchSummary:
        style_parts = [
            part
            for part in (
                payload.criteria.get("predefined_style"),
                payload.criteria.get("style_query"),
            )
            if part
        ]
        style_label = " / ".join(style_parts) if style_parts else "selected style"

        limitations = [
            "Deterministic development summary; live AI summarization provider and privacy policy remain pending approval."
        ]

        if payload.match_status == "EXACT_MATCH":
            preview = ", ".join(
                f"{fact['name']} ({fact['price']}, {fact['source_name']})"
                for fact in payload.listing_facts[:3]
            )
            text = (
                f"Found {payload.exact_match_count} eligible listing(s) matching '{style_label}'"
                + (
                    f" within PKR {payload.criteria['budget_pkr']}"
                    if payload.criteria.get("budget_pkr")
                    else ""
                )
                + (f": {preview}." if preview else ".")
            )
        elif payload.match_status == "CLOSEST_ALTERNATIVES":
            preview = ", ".join(
                f"{fact['name']} ({'; '.join(fact['unmet_criteria']) or 'closest match'})"
                for fact in payload.listing_facts[:3]
            )
            text = (
                f"No exact match was found for '{style_label}'. "
                f"Showing {payload.closest_alternative_count} closest alternative(s) without relaxing your entered criteria"
                + (f": {preview}." if preview else ".")
            )
        else:
            text = (
                f"No suitable clothing results are available for '{style_label}'. "
                "Your entered criteria were preserved and no results were fabricated."
            )

        if payload.conflicts:
            conflict_text = " ".join(c["message"] for c in payload.conflicts if c.get("message"))
            if conflict_text:
                text = f"{text} {conflict_text}"

        if any(fact.get("stock_display") == "NA" for fact in payload.listing_facts):
            limitations.append("Items with stock status NA are unverified.")
        if any(fact.get("has_conflicts") for fact in payload.listing_facts):
            limitations.append("Some listings contain conflicting source facts; check listing details.")

        return SearchSummary(
            text=text,
            provider_mode=self.PROVIDER_MODE,
            is_mocked=True,
            clarification_active=False,
            limitations=limitations,
        )


def get_search_summarizer() -> SearchSummarizer:
    """Server-side summarizer factory; uses deterministic mock until provider approval."""
    return DeterministicMockSummarizer()
