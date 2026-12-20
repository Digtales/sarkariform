# SarkariForm — Sarkari Naukri, Admit Card & Built-in Form Toolkit

Full-stack project with a **Python + FastAPI** backend (`backend/`) and a **Kotlin + Jetpack Compose** Android frontend (`android/`).

> **Disclaimer**: Private informational app. Not affiliated with any Government entity. Every notice links back to its official recruitment portal.

---

## 1. Backend (`backend/`)

### Features Implemented
- **Dual Database Repository (`app/db/repository.py`)**:
  - Zero-setup **SQLite** default for local development (`DATABASE_BACKEND=sqlite`).
  - Production **MongoDB Atlas** repository (`DATABASE_BACKEND=mongodb`, `MONGODB_URI=...`) with indexes on `slug`, `content_hash`, `(category, state, qualifications)`, and `important_dates.apply_end`.
- **Official Portal Scraper & Sync Worker (`app/scraper/`)**:
  - RSS/Atom + HTML notice-board parsers (`base.py`), configured official portals (`sources.py`: SSC, UPSC, RRB, IBPS, BPSC, UPPRPB, JSSC), SHA-256 content deduplication, and automatic state/qualification tagging (`10th`, `12th`, `ITI`, `Diploma`, `Graduate`, `Engineering`).
  - Optional background cron loop (`ENABLE_BACKGROUND_SYNC=true`).
- **Push Alerts & 2-Day Deadline Reminders (`app/services/notifications.py`)**:
  - Topic naming (`topic_bihar_12th`, `topic_all_india_graduate`, etc.) and 2-day last-date reminder query (`GET /api/v1/notices/reminders/upcoming`, `POST /api/v1/sync/reminders/dispatch`).
- **Form Toolkit API (`app/routers/tools.py`, `app/services/age_calculator.py`)**:
  - `GET /api/v1/tools/photo-presets` (SSC, RRB, UPSC, IBPS exact KB & pixel presets).
  - `POST /api/v1/tools/age-check` (calendar-exact years/months/days + eligibility).

### Run Locally
```powershell
cd f:\SarkariForm\backend
f:\SarkariForm\venv\Scripts\uvicorn.exe app.main:app --reload --host 0.0.0.0 --port 8000
```
API docs: `http://127.0.0.1:8000/docs`

### Run Backend Tests
```powershell
cd f:\SarkariForm\backend
f:\SarkariForm\venv\Scripts\python.exe -m unittest discover -s tests -v
```

---

## 2. Android App (`android/`)

### Features Implemented
- **Smart Onboarding (`OnboardingScreen.kt`)**: Select State (e.g., Bihar, UP, Jharkhand, All-India) and Qualification (`10th`, `12th`, `ITI`, `Graduate`, `Engineering`).
- **Personalized Feed (`HomeFeedScreen.kt`)**: Category tabs (`Latest Jobs`, `Admit Cards`, `Results`, `Answer Keys`), search, WhatsApp/Telegram formatted sharing (`ShareFormatter.kt`), native ad slots every 4 items (`AdComponents.kt`), and Play Store compliance disclaimer.
- **Offline Caching & Bookmarks (`SarkariDatabase.kt`, `SavedExamsScreen.kt`)**: Room DB caches notices for slow/offline access and tracks exam lifecycle (`Saved` → `Form Filled` → `Admit Card` → `Exam Given` → `Result Checked`).
- **Built-in Form Toolkit (`ToolkitScreen.kt`, `ImageResizer.kt`, `AgeCalculator.kt`)**:
  - **Photo & Signature Resizer**: Exam presets + binary-search JPEG compressor hitting exact KB limits (e.g., 20–50 KB) + Gallery export to `Pictures/SarkariForm`.
  - **Age Calculator**: Exact Years, Months, Days against cut-off date with eligibility check.
- **AdMob & FCM Ready**: Test AdMob unit IDs in `AdComponents.kt` and `AndroidManifest.xml`; FCM topic builder in `TopicHelper.kt`.

### Build & Run Android Tests
```powershell
$env:JAVA_HOME = "C:\Program Files (x86)\Android\openjdk\jdk-17.0.21.1"
cd f:\SarkariForm\android
& "$env:USERPROFILE\.gradle\wrapper\dists\gradle-9.6.0-bin\42k10rwplmzkhuboz9kdazi7s\gradle-9.6.0\bin\gradle.bat" testDebugUnitTest assembleDebug
```
> Emulator connects to local FastAPI via `http://10.0.2.2:8000/` (`BuildConfig.API_BASE_URL` in `app/build.gradle.kts`).

---

## 3. Deploy Backend to Railway (with MongoDB Atlas & Free FCM)

1. **Create a Free MongoDB Atlas M0 Cluster** (`DATABASE_BACKEND=mongodb`, `MONGODB_URI=...`).
2. **Deploy `backend/` to Railway**:
   - Point Railway's **Root Directory** to `backend` — it automatically picks up `backend/Dockerfile` (with Python 3.11 + Chromium for SSC/RRB) and `backend/railway.toml` (`/health` healthcheck).
   - Set Environment Variables in Railway:
     - `ENVIRONMENT=production`
     - `ADMIN_API_KEY=<strong-random-secret>`
     - `DATABASE_BACKEND=mongodb`
     - `MONGODB_URI=<your-atlas-srv-uri>`
     - `ENABLE_BACKGROUND_SYNC=true`
     - `FCM_ENABLED=true` (optional — FCM is 100% free on Firebase Spark plan)
3. **Update Android Production URL**:
   - Set `API_BASE_URL` in `android/app/build.gradle.kts` to your Railway HTTPS URL (`https://<your-service>.up.railway.app/`) and set `usesCleartextTraffic="false"` in `AndroidManifest.xml`.
