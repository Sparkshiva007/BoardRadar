# BoardRadar

A native Android (Kotlin + Jetpack Compose + Material 3) hardware competition discovery, free development-board tracker, and local behavioural recommendation platform designed primarily for electronics and embedded engineering students in India.

**Operating cost target: ₹0** (no paid LLM APIs, no Firebase/Supabase, no API keys). Intelligence runs deterministically on-device and in a standalone Python discovery pipeline published via GitHub Actions + GitHub Pages (subject to provider free-tier terms).

## Repository Layout

- `app/` — Native Android application (`minSdk 26`, `targetSdk 34`, Room, DataStore, Retrofit/OkHttp with ETag caching, WorkManager, Coil, GPU-cheap Liquid Glass design system).
- `backend/` — Standalone Python discovery, robots.txt-compliant fetcher, deterministic extraction, classification, duplicate/conflict detection, announcement monitoring, and JSON publishing pipeline.
- `.github/workflows/discover.yml` — Daily scheduled + manual GitHub Actions workflow that runs tests, executes the discovery engine, updates `data/`, and deploys public JSON feeds via GitHub Pages.
- `app/src/main/assets/seed_opportunities.json` — Clearly labelled initial seed candidates (marked `NEEDS_REVIEW` / `UNVERIFIED_SEED`) and development sample records.

## Running Locally

### Python Discovery Pipeline & Tests
```bash
pip install -r backend/requirements.txt
pytest backend/tests -q
python -m backend.boardradar.pipeline --config-dir backend/config --output-dir data --offline
```

### Android Unit Tests & Debug APK Build
```bash
gradle testDebugUnitTest assembleDebug
```
(Optionally set `-PBOARDRADAR_FEED_URL=https://<your-user>.github.io/<repo>/data/` or configure the feed URL inside **Settings → Data Sync & Sources**.)

### Optional Signed Release Build
Provide environment variables (never commit keystores or passwords):
`BOARDRADAR_KEYSTORE_PATH`, `BOARDRADAR_KEYSTORE_PASSWORD`, `BOARDRADAR_KEY_ALIAS`, `BOARDRADAR_KEY_PASSWORD`, then run `gradle assembleRelease`.

## Honest Limitations & Privacy

- **Public sources only**: BoardRadar cannot access private emails, login-walled portals, or private registration dashboards. Shortlist/winner checks operate strictly on public official announcements.
- **No fabricated verification**: Seed candidates remain `NEEDS_REVIEW` until verified against live official organiser pages with evidence snippets. Global contests that do not explicitly confirm India are labelled `LIKELY_UNCONFIRMED` / `UNKNOWN`.
- **Privacy separation**: Personal tracker statuses, notes, team/project/application IDs, tasks, and behavioural learning events stay strictly local on the Android device and are never pushed to GitHub Pages.
