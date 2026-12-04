# Ropa

> براندات مصرية مجهولة، كلها في مكان واحد — a marketplace that aggregates
> unknown Egyptian local brands.

Android app (Kotlin, XML Views, MVVM, Hilt, Supabase) + backend SQL.

---

## 1. What is in this repository

| Path | What it is |
| --- | --- |
| `app/` | The single Android module (user app + admin app + super-admin app in one APK, routed by role). |
| `supabase/schema.sql` | Full PostgreSQL schema (profiles, brands, products, favorites, cart, orders, reviews, AI quota, consents). |
| `supabase/rls.sql` | Row Level Security for every table (role enforced in the database, not only in the UI). |
| `supabase/seed.example.sql` | Template for dev/test accounts — **copy to `seed.sql` and add your own password** (never committed). |
| `SCREENS.md` | Every screen → Figma node / flows-board node mapping. |
| `local.properties.example` | Copy to `local.properties` to configure a real backend (optional). |

**Phases:** the project is delivered in phases (0 Discovery · 1 Foundation ·
2 User app · 3 Admin app · 4 Super Admin app · 5 Cross-cutting). This build
currently contains **all five phases**: the complete shopper app, the
brand-owner (Admin) app, the platform (Super Admin) app, and consent-aware
analytics behind a free-tier-only wrapper.

---

## 2. Run it — zero cost, zero setup

The app ships with a **built-in fake backend** so it runs out of the box with
*no* Supabase project, no API keys and no paid services:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest      # 62 JVM unit tests
```

Install `app\build\outputs\apk\debug\app-debug.apk` on any device/emulator
(minSdk 24).

### Demo accounts (fake backend only)

| Role | E-mail | Password |
| --- | --- | --- |
| Shopper | `user@ropa.com` | `111222333` |
| Brand owner (Admin) | `admin@ropa.com` | `111222333` |
| Super admin | `superadmin@ropa.com` | `111222333` |

> These three logins exist **only inside the offline fake backend**
> (`FakeAuthRemoteDataSource`, compiled only when `USE_FAKE_BACKEND=true`).
> They are demo credentials, not production credentials, and they are never
> used against a real server. With a real Supabase backend they come from
> `supabase/seed.sql` instead (see §4), which is git-ignored so no password is
> ever committed in plain text.
> The OTP screen shows the demo code (`1234`) while the fake backend is active.

---

## 3. Architecture

```
UI (XML + ViewBinding, one Activity, Navigation Component)
  └── ViewModels (Hilt, StateFlow/LiveData, no Android views inside)
        └── Repositories (single source of truth, AppResult + UiMessage)
              ├── Remote: Supabase GoTrue + PostgREST  ── or ──  Fake backend
              └── Local : Room (offline cache: products/favorites/cart/orders/AI quota)
Session (DataStore) → role → nav graph:  nav_graph_auth | nav_graph_user
                                     | nav_graph_admin | nav_graph_super_admin
```

* **Roles** (`user` / `admin` / `super_admin`) always come from the backend
  (`profiles.role`) — the client never invents them, and `supabase/rls.sql`
  re-enforces them in Postgres.
* **Every screen** can render loading / empty / error / success through
  `com.ropa.app.core.ui.StatefulLayout`.
* **Every user-facing message** is a resource (`values/strings.xml` +
  `values-ar/strings.xml`) so Arabic and English are complete; layouts only use
  `start/end` so the whole app flips to RTL.
* **Money** is formatted by `EgpFormatter` (EGP, Latin numerals, 2 decimals).
* **Design system** (Figma Foundations/Typography) lives in
  `values/colors.xml`, `values/dimens.xml`, `values/themes.xml`,
  `values/styles.xml` (+ `values-ar/` twins), Inter/Cairo static fonts and
  vector icons exported from the Figma icon set. No hard-coded colors, sizes
  or strings in layouts.
* **Light theme only** — the design system defines no dark mode.

### Feature flags / BuildConfig

| Field | Default | Meaning |
| --- | --- | --- |
| `USE_FAKE_BACKEND` | `true` | Offline demo backend (auto-enabled when no `supabase.url`). |
| `SUPABASE_URL`, `SUPABASE_ANON_KEY` | empty | Real backend (free tier). |
| `SUPABASE_AI_PROXY_URL` | empty | Thin AI proxy — the API key lives **server-side only**, never in the app. |
| `CLARITY_PROJECT_ID` | empty | Microsoft Clarity (free), consent-gated — no SDK initialised until opt-in. |
| `ENABLE_FIREBASE` | `false` | Firebase Analytics — only compiled when `app/google-services.json` exists. |

Analytics is **off by default**: users see a one-off opt-in dialog after signing
in and can change their choice from Account → Privacy & analytics in all three
roles. The wrapper (`core/analytics/AnalyticsReporter`) logs only anonymous
events (screen names + non-identifying params), keeps a 50-event local log for
development, and never sends e-mail, names, tokens or order contents. Firebase
is invoked reflectively so the zero-config build needs no Google services file.

All values are read from `local.properties` (git-ignored). See
`local.properties.example`.

---

## 4. Connect a real Supabase backend (free tier)

1. Create a project at [supabase.com](https://supabase.com) (Free plan).
2. SQL editor → run `supabase/schema.sql`, then `supabase/rls.sql`.
3. `copy supabase\seed.example.sql supabase\seed.sql`, replace
   `${SEED_PASSWORD}` with your own strong password, run it, then delete the
   file or keep it out of git (it is already in `.gitignore`).
4. Authentication → Providers → Email: disable "Confirm email" for local
   testing (or keep it on; the OTP flow handles confirmation).
5. `copy local.properties.example local.properties` and fill:

   ```properties
   supabase.url=https://<project-ref>.supabase.co
   supabase.anonKey=<anon key>
   ```

6. `.\gradlew.bat assembleDebug` — `USE_FAKE_BACKEND` flips to `false`
   automatically.

RLS summary (full detail in `supabase/rls.sql`):

* `user` → own profile, favorites, cart, orders, reviews, consents.
* `admin` (brand owner) → own brand + its products, orders containing them.
* `super_admin` → everything (platform management).
* Nobody can change their own `role`; promotion happens via SQL/service role.

---

## 5. AI feature (free-tier only)

The app never holds a model API key. It calls a **thin backend proxy**
(`SUPABASE_AI_PROXY_URL`) which:

* stores the key in Supabase secrets / edge function env,
* enforces the **3 attempts per month** quota (`ai_usage` table, mirrored in
  Room for offline display),
* caches identical prompts (`ai_cache`) and rate-limits per user.

The proxy can be a Supabase Edge Function on the free plan.

---

## 6. Quality bar

* Unit tests (`app/src/test`): validators, EGP formatting, fake backend
  behaviour, Auth / Favorites / Compare / Orders / Admin / Super Admin
  ViewModels and repositories, plus consent-gating of analytics —
  **62 tests, all green**.
* Every repository call returns `AppResult` with a resource-backed
  `UiMessage` (AR + EN) — no raw server strings reach the UI.
* No business logic in Activities/Fragments: fragments only render state.
* `lint { abortOnError = false }` for now; CI can tighten it later.

---

## 7. Build environment

* AGP 9.4.1 · Gradle 9.6.0 · Kotlin 2.3.x (AGP built-in Kotlin, no
  `org.jetbrains.kotlin.android` plugin) · KSP · Hilt 2.60.1
* compileSdk 37 · targetSdk 36 · minSdk 24 · JVM target 17
* JDK 25 on PATH (no `JAVA_HOME` required on this machine)
