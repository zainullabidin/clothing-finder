"""
Minimal Serper API verification script.
Run once to confirm key validity and Pakistan-specific discovery.
Never prints the API key. Uses only 1 Serper credit.
"""
import os
import sys

# Load .env manually (no django setup needed)
env_path = os.path.join(os.path.dirname(__file__), "..", ".env")
if os.path.exists(env_path):
    with open(env_path) as f:
        for line in f:
            line = line.strip()
            if line and not line.startswith("#") and "=" in line:
                key, _, val = line.partition("=")
                os.environ.setdefault(key.strip(), val.strip())

api_key = os.environ.get("SERPER_API_KEY", "")
if not api_key:
    print("ERROR: SERPER_API_KEY not found in environment or .env")
    sys.exit(1)

masked = api_key[:4] + "****" + api_key[-4:] if len(api_key) > 8 else "****"
print(f"SERPER_API_KEY present: {masked} (length={len(api_key)})")

import httpx

SERPER_SEARCH_URL = "https://google.serper.dev/search"
query = "women kurta Pakistan clothing"
payload = {"q": query, "gl": "pk", "num": 5, "page": 1}

print(f"\nSending 1 test request: q={query!r}, gl=pk, num=5")
try:
    r = httpx.post(
        SERPER_SEARCH_URL,
        headers={"X-API-KEY": api_key, "Content-Type": "application/json"},
        json=payload,
        timeout=8.0,
    )
    print(f"HTTP status: {r.status_code}")
    if r.status_code == 200:
        data = r.json()
        credits = data.get("credits")
        organic = data.get("organic", [])
        print(f"Credits remaining (if reported): {credits}")
        print(f"Organic results returned: {len(organic)}")
        for i, item in enumerate(organic[:5], 1):
            title = item.get("title", "")
            url = item.get("link", "")
            print(f"  {i}. {title[:60]}")
            print(f"     {url}")
    elif r.status_code in (402, 429):
        print("ERROR: Serper free allowance exhausted or rate limited (402/429)")
    elif r.status_code == 401:
        print("ERROR: API key rejected (401 Unauthorized)")
    else:
        print(f"ERROR: Unexpected status {r.status_code}: {r.text[:200]}")
except httpx.TimeoutException:
    print("ERROR: Request timed out after 8s")
except Exception as e:
    print(f"ERROR: {type(e).__name__}: {e}")
