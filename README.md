# Clothing Finder for Pakistan

**Clothing Finder for Pakistan passed its AI-Driven Development Lifecycle (AI-DLC) assessment.** Final checks are still pending. We’re tightening how the app finds clothing listings, polishing the Android UI and UX, and running another round of end-to-end checks.

## What we built

Clothing Finder is an Android app for discovering and planning clothing purchases in Pakistan.

- Search by style, view product details and listing freshness, and open purchase or store links when available.
- Compare items, build outfits, check costs in PKR, and get colour guidance.
- Save your sizes, track purchases, and report inaccurate listings.
- Save favourites, revisit cached results offline while signed in, and sync eligible favourite changes when you reconnect.

## How we built it

We worked as a four-person Software Engineering team on one shared development machine. We used Codex for focused implementation and testing tasks. The team made scope decisions, reviewed the results, and approved integration.

1. **Validate and plan.** Review the [requirements](docs/requirements/PRD.md) and [architecture](docs/architecture/architecture.md), then map the work in the [implementation plan](plan.md).
2. **Prepare supporting artefacts.** Define acceptance criteria, test cases, and decisions that need human review.
3. **Build in vertical slices.** Implement one user-visible feature at a time across the Android app and backend where needed. Test each slice, review the results, and record the decision before integration.
4. **Validate the integrated app.** Run backend regression tests, Android unit tests, a debug build, and lint. Track results in the [workflow evidence log](docs/workflow/evidence-log.md) and [plan history](docs/workflow/plan-history.md).

The four batches covered discovery and account access, favourites and offline behaviour, outfits and personalisation, and shopping tools. The final scope includes **15 active slices**. Complete outfit suggestions were removed during scope review. Users can build their own outfits.

The integration log records **179 passing backend tests**, **86 passing Android JVM unit tests**, and a successful debug build and lint run. A later password-reset fix records **45 passing account tests** and **88 passing Android JVM unit tests**. The [evidence log](docs/workflow/evidence-log.md) lists what each run covered.

## Tech stack

- **Android:** Kotlin, Jetpack Compose, and Material 3
- **Backend:** Python, Django 5, Django REST Framework, and PostgreSQL
- **Device storage:** SQLite for cached data and the shopping checklist, plus Android Keystore-backed session storage
- **Integrations:** Serper.dev for search discovery, Frankfurter v2 for currency conversion, and Google OAuth 2.0 / OIDC for sign-in

## Run locally

### Backend

You’ll need Python 3.13+ and a local PostgreSQL database.

```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
cp .env.example .env
```

Fill in `.env` with your local database settings, `DJANGO_SECRET_KEY`, and `JWT_SIGNING_KEY`. Keep `.env` out of Git. Configure provider credentials only for the integrations you need.

```bash
python manage.py migrate
DEMO_FIXTURES_ENABLED=True python manage.py runserver 0.0.0.0:8000
```

To review listing reports in Django Admin, run `python manage.py createsuperuser` and open `http://localhost:8000/admin/`.

### Android

Open `android/` in Android Studio. The project uses **SDK 37** to compile and target, with **SDK 26** as the minimum.

- **Emulator:** Use `http://10.0.2.2:8000/`.
- **Physical device:** Use your computer’s LAN IP on port `8000`. Connect both devices to the same network.
- For local HTTP, include the development host in Django’s `DJANGO_ALLOWED_HOSTS` and in the Android debug network security allowlist.

From the repository root, build the debug APK with the Gradle wrapper:

```bash
./android/gradlew -p android -PAPI_BASE_URL=http://10.0.2.2:8000/ assembleDebug
```

The APK is generated at `android/app/build/outputs/apk/debug/app-debug.apk`.

### Try the demo

With demo fixtures enabled, search for **kurta**, open **Fixture Linen Kurta**, and add it to an outfit. This flow uses demo data. The [integration handoff](LIVE_INTEGRATION_HANDOFF.md) records the status of live retailer sources.

## Run tests

Backend checks from the `backend/` directory with the virtual environment active:

```bash
python manage.py check
python manage.py makemigrations --check --dry-run
python manage.py test apps --noinput
```

Android unit tests, debug build, and lint from the repository root:

```bash
./android/gradlew -p android testDebugUnitTest assembleDebug lintDebug
```
