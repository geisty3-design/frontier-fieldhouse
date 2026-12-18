# Frontier Fieldhouse

**Offline-first Scouting America Field-Operations Progressive Web App (PWA) & Native Kotlin + Jetpack Compose Android App**

Built for **Chad D. Geist** (`BSA ID: 14690091`) • **Frontier District, Hawk Mountain Council**

> **Role & Privacy Guardrails:** Covers non-merit-badge Scouting America field operations (Merit Badge Counselor tracking lives in a separate dashboard). Strictly zero youth PII — all outreach and health-form counters track aggregate counts and adult leader notes only.

---

## Active Field Roles Covered

1. **Unit Commissioner (6 Frontier Units):** Pack 307, Pack 333, Pack 358, Troop 358, Pack 585, and Troop 585
2. **Frontier District Roundtable Contributor & District Activities Lead:** Working alongside District/Roundtable Commissioner **Andy Rimby** and Frontier DE **Abby Wertman**
3. **Troop 377 Assistant Scoutmaster & Special Events Chair:** Working alongside **Jenna Savitsky**, **Caryn**, **Lauren Brensinger**, and **Ryan Parsons**

---

## Core Modules (4 Mobile-First Tabs)

### 1. `My 6 Units` — 6-Unit Commissioner Hub
- **Portfolio Filter Bar:** `All (6)`, `Packs (4)`, `Troops (2)`, and `Needs Visit (25+ Days)`.
- **6 Unit Health Cards:** Days since last logged contact (`<25d` green, `25–34d` amber, `35+d` red), `5+` Annual Contact Progress toward Commissioner Award of Excellence / Arrowhead Honor, interactive `1–5` Unit Health Pulse (Membership, Leadership, Program, Advancement, Renewal Readiness), and inline editable Key Leader Rosters & Meeting Nights/Locations.
- **30-Second Contact Logger:** Single-unit or **Paired Pack+Troop Visit** (`358` or `585`) logging, my.scouting sync tracking, and one-tap **Copy for Commissioner Tools** plain-text formatting.
- **Frontier Dropped-Youth Outreach Tracker:** Pre-seeded 28-family aggregate rollup across Packs 307, 333, 358 & 585 (`1` paid renewal needing council sync, `7` confirmed stepping back/moved, `2` bounced emails queued for phone/text, `18` awaiting reply) with `+/-` counters and **Copy Summary for Andy & Abby**.
- **2027 Renewal & Bridging Checklist:** Dec 31, 2026 grace-period end (active registration required Jan 1, 2027), transition toward common February 2028 renewal cycle, AOL-to-Troop bridging fit options, and adult YPT/SAFEguarding currency.

### 2. `Frontier RT` — Frontier District & Roundtable
- **Persistent "Frontier Only" Filter:** Hides council-wide non-Frontier calendar listings by default unless toggled off.
- **2nd Wednesday Monthly Cadence Hub:** Dual-block interactive agenda for **6:15 PM District Commissioner Meeting** followed by **7:00 PM Frontier District Roundtable**.
- **Workshop & Breakout Planner:** Monthly theme, topic, handout checklist, and **Copy Promo Blurb** generator.
- **District Activities Board:** Pre-seeded with **Frontier Klondike Derby Station Planning** and **Frontier District First Aid Meet** template/retrospective playbooks.

### 3. `Troop 377` — Special Events & Outings
- **Special Events & Fundraisers Hub:** Active **Krispy Kreme & Giving Bean Winter Fundraiser** (**February 8, 2027** delivery logistics) + archived **Christmas Trivia Night & Bake Sale at Raymour & Flanigan (Dec 10, 2026)**, with quick collaborator chips.
- **2027 HMSR Summer Camp Tracker:** Deposit milestones, MB signup prep notes, adult two-deep coverage roster, and aggregate **AHMR Parts A, B & C** completion counters.
- **Outing Seatbelt & Ratio Calculator:** Pre-flight check for working manufacturer seatbelts, 21+ non-MBC two-deep leadership, Early 2027 overnight female adult leader rule, and no 1-on-1 vehicle conflicts.

### 4. `2027 Policy` — Pocket Policy & 2027 Redlines
- 100% offline searchable quick-reference cards covering **Early 2027 Guide to Safe Scouting (GTSS)** updates (activity-wide two-deep & MBC Code 42 exclusion, overnight female adult leader scope, e-scooters prohibited alongside e-bikes, no 1-on-1 transport, separate adult/youth tenting & `<2-yr` youth tenting / mixed-gender "truddy" of 3, STCA 5-year certificate) and **January 1, 2027 Advancement & Membership** updates (**GTA 7.0.4.3 & 4.0.0.1 Grandfathering Rule**, end of membership grace periods, and February 2028 common renewal roadmap).

---

## What's New in v2.0.0 — Android 18 Spatial UI & Scouting Power-Tools

- **Android 18 Material 3 Expressive Spatial Design:** Spacious `28px–30px` squircle Bento cards, borderless tonal list tiles, spring-animated floating liquid-glass spatial capsule navigation dock, and Pixel Material You dynamic wallpaper theming.
- **3 Outdoor Field Lighting Modes:** Instant top-bar toggle between **Pine OLED Dark**, **Campfire Red/Amber Night-Vision** (zero blue light for campsites & dim church basements), and **Daylight Trail** high-contrast sun mode.
- **Native Pixel 4x2 Resizable Home-Screen Widget:** Glanceable Unit Commissioner portfolio pulse (`<25d` current units, unsynced `my.scouting` count, next 14-day milestone) with 1-tap `+ Log Visit` and `Rule Checker` launcher pills.
- **Scouting Field Power-Tools:**
  - **Hands-Free Voice Dictation** (`Web Speech API` / `RecognizerIntent`) inside the 30-Second Contact Logger for dictating visit notes on the drive home.
  - **Unsynced `my.scouting` Batch Queue Tray** (`Copy All` + `Mark All Synced` in one tap).
  - **1-Tap `.ics` / Pixel Calendar Scheduling** for 14-day milestones, next unit visits, and follow-up actions.
  - **Native OS Share Sheet** (`navigator.share` / Android `ACTION_SEND`) for texting/emailing summaries to Andy Rimby, Abby Wertman, and Troop 377 leads.
  - **Smart Next-2nd-Wednesday Roundtable Rollover** & Station `% Ready` progress pills.
  - **Scouts BSA Separate Tenting & Mixed-Gender "Truddy" Estimator** + **Copy Outing Safety Plan**.
  - **Rapid Roundtable "Can We...?" 2027 Quick Verdict Cards** for instant yes/no GTSS & GTA answers.
- **Zero-Tap OTA Auto-Updates:** PWA Service Worker seamless background reload + Native Android GitHub Releases in-app APK downloader & installer (`FileProvider` + 12-hour Wi-Fi `WorkManager`).

---

## PWA & Native Android App (`./android`)

- **Web / PWA:** React 19, Vite 6, Tailwind CSS v4, Lucide React, offline Service Worker + Web App Manifest shortcuts (`Log Unit Contact` & `Outing Rule Checker`), `localStorage` persistence, one-tap JSON Export/Import backup, and optional Google Sign-In cross-device backup.
- **Native Android App (`./android`):** Pure Kotlin + Jetpack Compose Material 3 Expressive (`com.chadgeist.frontierfieldhouse`), Pixel 4x2 Home-Screen Widget, native Android static launcher shortcuts, 100% PWA-compatible JSON Export/Import backup, and GitHub Releases in-app OTA APK installer.

```bash
# Run PWA locally
npm install
npm run dev

# Build Native Android Release APK (JDK 21 + Gradle 8.8)
cd android
gradle testDebugUnitTest assembleRelease
```
