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

## PWA & Native Android App (`./android`)

- **Web / PWA:** React 19, Vite 6, Tailwind CSS v4, Lucide React, offline Service Worker + Web App Manifest shortcuts (`Log Unit Contact` & `Outing Rule Checker`), `localStorage` persistence, one-tap JSON Export/Import backup, and optional Google Sign-In cross-device backup.
- **Native Android App (`./android`):** Pure Kotlin + Jetpack Compose Material 3 (`com.chadgeist.frontierfieldhouse`), native Android static launcher shortcuts, 100% PWA-compatible JSON Export/Import backup, and GitHub Releases OTA update checker.

```bash
# Run PWA locally
npm install
npm run dev

# Build Native Android Release APK (JDK 21 + Gradle 8.8)
cd android
gradle testDebugUnitTest assembleRelease
```
