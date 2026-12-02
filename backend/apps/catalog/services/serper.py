from dataclasses import dataclass

import httpx


SERPER_SEARCH_URL = "https://google.serper.dev/search"


class SerperConfigurationError(RuntimeError):
    pass


class SerperAllowanceError(RuntimeError):
    pass


@dataclass(frozen=True)
class DiscoveryResult:
    title: str
    url: str
    snippet: str | None = None
    position: int | None = None


def parse_organic_results(payload):
    results = []
    for item in payload.get("organic", []):
        link = item.get("link")
        if not isinstance(link, str) or not link.strip():
            continue
        results.append(
            DiscoveryResult(
                title=str(item.get("title") or ""),
                url=link.strip(),
                snippet=item.get("snippet"),
                position=item.get("position"),
            )
        )
    return results


class SerperClient:
    def __init__(self, api_key, transport=None):
        self.api_key = api_key.strip() if api_key else ""
        self.transport = transport or httpx.request

    @staticmethod
    def build_payload(query, city=None):
        payload = {"q": query.strip(), "gl": "pk", "num": 10, "page": 1}
        if city and city.strip():
            payload["location"] = city.strip()
        return payload

    def search(self, query, city=None):
        if not self.api_key:
            raise SerperConfigurationError("SERPER_API_KEY is not configured.")
        response = self.transport(
            method="POST",
            url=SERPER_SEARCH_URL,
            headers={
                "X-API-KEY": self.api_key,
                "Content-Type": "application/json",
            },
            json=self.build_payload(query, city),
            timeout=4.0,
        )
        if response.status_code in (402, 429):
            raise SerperAllowanceError("Serper free allowance is unavailable.")
        response.raise_for_status()
        return parse_organic_results(response.json())
