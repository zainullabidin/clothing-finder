# Clothing Finder for Pakistan

An Android (Kotlin / Jetpack Compose) and Django REST Framework application for discovering eligible Pakistani clothing listings, comparing items, creating outfits, tracking a shopping checklist, managing personal size profiles, and saving favourites with offline support.

## Architecture & Scope

- **Backend:** Django 5 + Django REST Framework + PostgreSQL (`backend/`)
- **Android:** Kotlin + Jetpack Compose + Material 3 (`android/`)
- **Local Persistence:** SQLite (`OfflineCacheStore` for offline favourites/results; `ChecklistSqliteStore` for device-local shopping checklist) + Android Keystore AES-GCM encrypted session storage (`AuthSessionStore`)
- **External Integrations:**
  - **Serper.dev** (`gl=pk` with optional city targeting) for SERP discovery (free allowance only; credentials server-side)
  - **Frankfurter v2** for live PKR currency conversion (no API key required)
  - **Google OAuth 2.0 / OIDC** via Android Credential Manager + backend `google-auth` verification
- **Active Slices:** S-01 through S-10, S-12 through S-16 (FR-02 and FR-07 / S-11 removed due to insufficient client evidence).

---

## Prerequisites

- **Python:** 3.13+
- **PostgreSQL:** Running locally (default port `5432`)
- **Android Studio / JDK:** Java 17+ (e.g. Android Studio bundled JBR at `/Applications/Android Studio.app/Contents/jbr/Contents/Home`)
- **Android SDK:** Compile/Target SDK 35, Min SDK 26

---

## Backend Setup (`backend/`)

1. **Create and activate a virtual environment:**
   ```bash
   cd backend
   python3 -m venv .venv
   source .venv/bin/activate
   pip install -r requirements.txt
   ```

2. **Configure environment variables:**
   Copy `backend/.env.example` to `backend/.env` and fill in your local values (never commit `.env`):

   | Variable | Required | Description |
   |---|---|---|
   | `DJANGO_SECRET_KEY` | Yes | Django cryptographic secret key |
   | `DJANGO_DEBUG` | Yes | `True` for local development, `False` otherwise |
   | `DB_NAME` | Yes | PostgreSQL database name |
   | `DB_USER` | Yes | PostgreSQL username |
   | `DB_PASSWORD` | Yes | PostgreSQL password |
   | `DB_HOST` | Yes | PostgreSQL host (e.g. `localhost`) |
   | `DB_PORT` | Yes | PostgreSQL port (e.g. `5432`) |
   | `JWT_SIGNING_KEY` | Yes | Long random string for HS256 JWT signing |
   | `SERPER_API_KEY` | For live search | Serper.dev API key (keep server-side only) |
   | `GOOGLE_OIDC_CLIENT_ID` | For Google Sign-in | Google OAuth 2.0 Web Client ID |
   | `EMAIL_BACKEND` | Optional | Defaults to Django console backend in dev; set SMTP backend for real email |
   | `EMAIL_HOST`, `EMAIL_PORT`, `EMAIL_HOST_USER`, `EMAIL_HOST_PASSWORD`, `DEFAULT_FROM_EMAIL` | For SMTP | Required only when sending real verification/reset emails |

3. **Apply migrations and create an admin user (for Django Admin report review):**
   ```bash
   python manage.py migrate
   python manage.py createsuperuser
   ```

4. **Run the development server:**
   ```bash
   python manage.py runserver 0.0.0.0:8000
   ```
   Django Admin is available at `http://localhost:8000/admin/` (used to review `ListingReport` submissions).

---

## Android Setup (`android/`)

1. Open `android/` in Android Studio, or build from CLI using the Gradle wrapper.
2. **Backend API URL:** Configured in `android/app/build.gradle.kts` via `buildConfigField("String", "API_BASE_URL", ...)`.
   - For physical device on LAN, set to your machine's LAN IP (e.g. `"http://192.168.18.98:8000/"`).
   - For Android Emulator, set to `"http://10.0.2.2:8000/"`.
3. **Build debug APK:**
   ```bash
   JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
     ./android/gradlew -p android assembleDebug
   ```
   Output APK: `android/app/build/outputs/apk/debug/app-debug.apk`

---

## Running Tests

### Backend Tests
```bash
cd backend
source .venv/bin/activate
JWT_SIGNING_KEY=dummy-test-key python manage.py check
JWT_SIGNING_KEY=dummy-test-key python manage.py makemigrations --check --dry-run
JWT_SIGNING_KEY=dummy-test-key python manage.py test apps --noinput
```

### Android Unit Tests & Lint
```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./android/gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline
```
