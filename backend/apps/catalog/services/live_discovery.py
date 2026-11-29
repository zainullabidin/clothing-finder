import threading
import time
from dataclasses import dataclass
from urllib.parse import urlsplit

import httpx
from django.conf import settings

from apps.catalog.models import RetailerSource

from .fetcher import RetailerAccessError, SafeFetcher
from .retrieval import persist_extracted_listing
from .serper import SerperAllowanceError, SerperClient, SerperConfigurationError
from .url_policy import UnsafeUrlError, validate_retailer_url

FIXTURE_SOURCE_DOMAIN = "fixture.clothingfinder.invalid"
MAX_URLS_PER_SEARCH = 5
DEFAULT_DISCOVERY_BUDGET_SECONDS = 4.0

_CACHE_LOCK = threading.Lock()
_DISCOVERY_CACHE: dict[tuple[str, str], tuple[float, "DiscoveryExecutionResult"]] = {}


def clear_discovery_cache() -> None:
    with _CACHE_LOCK:
        _DISCOVERY_CACHE.clear()


@dataclass(frozen=True)
class DiscoveryExecutionResult:
    status: str
    query: str | None = None
    discovered_count: int = 0
    ingested_count: int = 0
    rejected_unapproved_count: int = 0
    rejected_unsafe_count: int = 0
    failed_count: int = 0
    used_cache: bool = False
    notice: str | None = None

    def to_dict(self) -> dict:
        return {
            "status": self.status,
            "discovered_count": self.discovered_count,
            "ingested_count": self.ingested_count,
            "rejected_unapproved_count": self.rejected_unapproved_count,
            "rejected_unsafe_count": self.rejected_unsafe_count,
            "failed_count": self.failed_count,
            "used_cache": self.used_cache,
            "notice": self.notice,
        }


def build_discovery_query(
    *,
    predefined_style: str | None = None,
    style_query: str | None = None,
    occasion: str | None = None,
) -> str | None:
    parts = [
        part.strip()
        for part in (style_query, predefined_style, occasion)
        if part and part.strip()
    ]
    if not parts:
        return None
    query = " ".join(parts)
    if "clothing" not in query.lower():
        query = f"{query} clothing"
    return query


def _match_approved_source(
    hostname: str,
    approved_by_domain: dict[str, RetailerSource],
) -> RetailerSource | None:
    normalized = hostname.rstrip(".").lower()
    if normalized in approved_by_domain:
        return approved_by_domain[normalized]
    if normalized.startswith("www.") and normalized[4:] in approved_by_domain:
        return approved_by_domain[normalized[4:]]
    return None


def discover_and_ingest_listings(
    *,
    predefined_style: str | None = None,
    style_query: str | None = None,
    occasion: str | None = None,
    city: str | None = None,
    serper_client: SerperClient | None = None,
    fetcher: SafeFetcher | None = None,
    timeout_budget_seconds: float = DEFAULT_DISCOVERY_BUDGET_SECONDS,
    max_urls: int = MAX_URLS_PER_SEARCH,
) -> DiscoveryExecutionResult:
    query = build_discovery_query(
        predefined_style=predefined_style,
        style_query=style_query,
        occasion=occasion,
    )
    if not query:
        return DiscoveryExecutionResult(status="skipped_empty_query")

    approved_sources = list(
        RetailerSource.objects.filter(
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        ).exclude(domain=FIXTURE_SOURCE_DOMAIN)
    )
    if not approved_sources:
        return DiscoveryExecutionResult(
            status="no_approved_sources",
            query=query,
            notice="No approved clothing retailer sources are enabled for live extraction yet.",
        )

    api_key = getattr(settings, "SERPER_API_KEY", "")
    client = serper_client or (SerperClient(api_key=api_key) if api_key else None)
    if client is None:
        return DiscoveryExecutionResult(
            status="serper_not_configured",
            query=query,
            notice="Live web discovery is not configured on the server.",
        )

    ttl_seconds = getattr(settings, "LIVE_DISCOVERY_CACHE_TTL_SECONDS", 300)
    cache_key = (query.lower(), (city or "").strip().lower())
    now = time.monotonic()
    if ttl_seconds > 0 and serper_client is None and fetcher is None:
        with _CACHE_LOCK:
            cached = _DISCOVERY_CACHE.get(cache_key)
            if cached and (now - cached[0]) < ttl_seconds:
                prev = cached[1]
                return DiscoveryExecutionResult(
                    status=prev.status,
                    query=prev.query,
                    discovered_count=prev.discovered_count,
                    ingested_count=prev.ingested_count,
                    rejected_unapproved_count=prev.rejected_unapproved_count,
                    rejected_unsafe_count=prev.rejected_unsafe_count,
                    failed_count=prev.failed_count,
                    used_cache=True,
                    notice=prev.notice,
                )

    started = time.monotonic()
    try:
        discovered = client.search(query=query, city=city)
    except SerperConfigurationError:
        return DiscoveryExecutionResult(
            status="serper_not_configured",
            query=query,
            notice="Live web discovery is not configured on the server.",
        )
    except SerperAllowanceError:
        return DiscoveryExecutionResult(
            status="allowance_exhausted",
            query=query,
            notice="Live discovery quota is currently exhausted.",
        )
    except (httpx.HTTPError, httpx.TimeoutException, ValueError):
        return DiscoveryExecutionResult(
            status="network_error",
            query=query,
            notice="Live discovery could not reach the search provider.",
        )

    approved_by_domain = {
        source.domain.rstrip(".").lower(): source for source in approved_sources
    }
    active_fetcher = fetcher or SafeFetcher()

    ingested_count = 0
    rejected_unapproved_count = 0
    rejected_unsafe_count = 0
    failed_count = 0

    attempted_urls = 0

    for item in discovered:
        if attempted_urls >= max_urls:
            break
        if (time.monotonic() - started) >= timeout_budget_seconds:
            break
        parsed = urlsplit(item.url)
        hostname = (parsed.hostname or "").rstrip(".").lower()
        source = _match_approved_source(hostname, approved_by_domain)
        if source is None:
            rejected_unapproved_count += 1
            continue

        attempted_urls += 1
        allowed_hosts = [hostname]
        try:
            validated_url = validate_retailer_url(item.url, allowed_hosts)
            fetched = active_fetcher.fetch(
                validated_url,
                allowed_hosts=allowed_hosts,
                access_approved=True,
                worker_mode=False,
            )
            listing = persist_extracted_listing(
                source=source,
                page_url=fetched.url,
                html=fetched.text,
            )
            if listing is not None:
                ingested_count += 1
        except UnsafeUrlError:
            rejected_unsafe_count += 1
        except (
            RetailerAccessError,
            PermissionError,
            httpx.HTTPError,
            httpx.TimeoutException,
            ValueError,
        ):
            failed_count += 1

    result = DiscoveryExecutionResult(
        status="completed",
        query=query,
        discovered_count=len(discovered),
        ingested_count=ingested_count,
        rejected_unapproved_count=rejected_unapproved_count,
        rejected_unsafe_count=rejected_unsafe_count,
        failed_count=failed_count,
        used_cache=False,
    )
    if ttl_seconds > 0 and serper_client is None and fetcher is None:
        with _CACHE_LOCK:
            _DISCOVERY_CACHE[cache_key] = (time.monotonic(), result)
    return result
