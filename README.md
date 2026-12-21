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

## What's New in v3.6.0 — Zero-PII CSV Importer, RT Roll-Call, Cash Box POS, Commissary, ASM Deck & HMSR Bells

1. **`my.scouting` CSV Roster & Training Importer (`My 6 Units`):** Drop or paste official `my.scouting.org` *Trained Leader*, *YPT Aging*, or *Unit Roster* CSVs offline on-device to populate Adult Key-3 names, SAFEguarding/YPT expiration dates, Position-Trained flags, adult mobile/email, unit renewal target dates, and aggregate youth counts — while discarding youth rows immediately in RAM so zero youth PII is ever stored.
2. **1-Tap Adult Leader Call / Text / Email Dock & "Follow-Ups Due" Inbox (`My 6 Units`):** Optional phone & email fields on adult unit leaders with 1-tap native `tel:`, `sms:`, and `mailto:` launchers pre-filled with a supportive, editable Commissioner check-in note (never auto-sent), paired with a **Follow-Ups Due Inbox** tracking open visit action items until checked off.
3. **60-Day Unit Renewal & Key-3 SAFEguarding/YPT Expiration Radar (`My 6 Units`):** Stays quiet until real unit renewal or adult YPT expiration dates enter the `60-day` / `30-day` window, then surfaces 1-tap gentle reminder texts ready to send before registration lapses under 2027 zero-grace-period rules.
4. **Roundtable 6-Unit Roll-Call Batch Logger & "Ask Andy / Abby" DE Action Queue (`Frontier RT` → `Cadence`):** Tap which of your 6 units attended 2nd Wednesday Roundtable and log **`District Event`** Commissioner touchpoints for all attending units in **1 tap**, plus capture live unit questions into a 1-Page PDF / copyable follow-up queue for **Andy Rimby** and **Abby Wertman**.
5. **District Event FRS/GMRS Radio Net & Early 2027 Short-Term Camp Pre-Flight (`Frontier RT` → `Activities`):** Assign and check in walkie-talkie station leads (`Ch 1 HQ`, `Ch 3 Triage`, `Ch 5 Trail`, `Ch 7 Parking`) alongside an interactive 7-point **Early 2027 GTSS & 5-Year STCA Pre-Flight** checklist with 1-Page Safety & Radio PDF export.
6. **Fundraiser Delivery-Day Cash Box, Extra-Box Walk-Up POS & Treasurer Sheet (`Troop 377` → `Events & POS`):** Starts 100% at `0` for Feb 8 Krispy Kreme & Giving Bean delivery day and booth sales — tracks extra walk-up dozens/bags left, starting cash float vs. cash/Venmo/check receipts & supply reimbursements, and exports a **1-Page Troop 377 Treasurer Deposit PDF**.
7. **Court of Honor & Blue-and-Gold / Crossover Ceremony Builder (`Troop 377` → `Events & POS`):** Switchable `Court of Honor` and `Blue & Gold / Crossover` run-of-show templates (by Role & Patrol only — zero youth PII), ceremonial flag/candle/award-staging checklist, and **1-Page Printed Ceremony Program PDF**.
8. **Patrol Campout Menu, Allergy Flag Matrix & Aisle-Sorted Grocery List (`Troop 377` → `QM & Grub`):** Plan weekend meals (`Fri Cracker Barrel` → `Sun Trail Breakfast`), flag patrol-level dietary restrictions (*Peanut-Free, Gluten-Free*, etc. — zero youth names), verify `3-Tub Hot Wash` & `<40°F Ice`, and build an offline supermarket-aisle-sorted grocery checklist + **1-Page Grubmaster PDF**.
9. **ASM Scoutmaster Conference & Board of Review Prompt Deck (`Troop 377` & `2027 Policy` → `ASM Conferences`):** Rank-by-rank (`Scout` → `Eagle`) open-ended reflection prompts aligned with **GTA 8.0.1.2** (never a retest), **GTA 8.0.2.0**, and **Jan 1, 2027 GTA 7.0.4.3 Grandfathering**, with a discreet session timer and an **ephemeral RAM-only scratchpad** (`Copy for Scoutbook Plus & Clear` — never written to disk or Cloud Sync).
10. **HMSR Offline Camp Bell Clock & Campus Compass Bearing Guide (`Troop 377` → `HMSR 2027`):** Zero-signal daily camp bell tracker (*07:00 Reveille* → *22:00 Taps* with live `Next Bell in Xm` countdown) plus offline Haversine distance & 16-point compass bearings from your active GPS waypoint to 7 key HMSR campus landmarks.

---

## What's New in v3.5.1 — Clean Real-Data Baseline & Manual Schedule Manager

- **Zero Artificial Demo Numbers (`schemaVersion: 2` Automatic Migration):** Automatically strips pre-seeded sample unit contact logs, pre-seeded in-app milestone dates, guessed weeknight meeting nights, artificial 90-day sparkline offsets, sample Klondike patrol scores, and placeholder fundraiser/HMSR/outing headcounts across local storage, Cloud Sync, and Native Android — preserving **only** your real profile, 6 Frontier units & named leaders, your real 28-family outreach tally (`1 / 7 / 2 / 18`), Troop 377 team, 2027 Scouting America policy guide, and any real logs or edits you add yourself.
- **Manual-Only In-App Schedule (`+ Event` & `✕`):** Starts completely empty (`0` auto-seeded dates) with 1-tap inline `+ Event` creation and `✕` deletion so you stay in 100% manual control of your schedule.

---

## What's New in v3.5.0 — Pro Backcountry, NFC Crate Tap, 6-Unit Matrix & Campfire MC Suite

1. **Offline GPS Waypoint, USNG/UTM Topo Grid & 911/Campmaster Dispatch Card (`Troop 377` → `Trail & Campfire`):** 1-tap hardware GPS fix (`navigator.geolocation` / Android `LocationManager`), 100% offline WGS84 → UTM Zone/Band/Easting/Northing topographic grid conversion (`18T ...`), saved HMSR & Frontier trail waypoints, offline `geo:` QR pin (`geo:lat,lon?q=lat,lon(Label)`), and 1-tap **`Copy 911 / Campmaster Location Brief`**.
2. **6-Unit Executive Matrix & District Huddle Heatmap (`My 6 Units` → `Matrix`):** Side-by-side color-coded portfolio heatmap comparing **Packs 307, 333, 358, 585 & Troops 358, 585** across all 5 health pillars (`M`, `L`, `P`, `A`, `R`), Key-3 SAFEguarding/position training %, days since last contact, and `5+` contact goal — with 1-tap row jump, **1-Page Matrix PDF**, and **CSV export** for 6:15 PM District Commissioner huddles with Andy Rimby and Abby Wertman.
3. **NFC Tap-to-Checkout for Chuckboxes & Klondike Stations (`Troop 377` → `Quartermaster`):** Encode and tap waterproof `NTAG213/215` NFC stickers (`FFH1|GEAR|...` / `FFH1|STATION|...`) using dual MIME (`application/vnd.com.chadgeist.frontierfieldhouse`) + Text NDEF records so both Pixel hardware home-screen tap / foreground `NfcAdapter` and Chrome Android Web NFC (`NDEFReader`) check gear out or in instantly without aiming a camera in the dark.
4. **Campfire Program & Scoutmaster Minute Run-of-Show (`Troop 377` → `Trail & Campfire`):** Pre-seeded ~36-minute campfire energy arc (*Opening → High-Energy Song → Skits → Quiet Ember Song → Scoutmaster Minute → Vespers*) with Scout-Law/SAFEguarding skit vetting toggles, built-in 4-Minute Scoutmaster/Commissioner Minute library, 1-Page Campfire PDF, and a full-screen zero-blue-light **Red-Lantern MC Stage Teleprompter**.
5. **Season-Aware Patrol Gear Shakedown Deck (`Troop 377` → `Trail & Campfire`):** Visual tap-tile shakedown checklists for **Winter / Klondike** (including *Zero Cotton* cold-weather check), **3-Season Trail**, **HMSR Summer Week**, and **Cub Family Overnight**, with 1-tap **1-Page Parent Packing PDF**.
6. **Sunday Morning "Leave No Trace" Walk-Out & Campmaster Clearance Card (`Troop 377` → `Trail & Campfire`):** 6-point pre-departure sweep (*drowned cold-out fire ring, micro-trash line sweep, strained greywater sump, kybo/bear-line check, stake/pole count, trailer hitch pin/chains/lights*) that logs **`+2 Campout Nights` & `+4 Conservation Hours`** into Troop 377's annual counter and generates a QR-verifiable **Campmaster LNT Clearance Pass**.

---

## What's New in v3.4.0 — Competitive Scouting Suite (Woggle + GearLog + Troop Campfire + OnX + MyScouting Upgrades)

- **Woggle-Style Two-Leg Carpool Split (`⇄ Both` · `→ Fri` · `← Sun`):** Independent Friday Outbound and Sunday Return seatbelt, driver, and no-1-on-1 GTSS compliance gauges catch split parent drop-off/pickup shortfalls before camp breakdown.
- **`.ics` Calendar Feed Importer (Scoutbook Plus / TroopWebHost / HMC):** 1-tap `.ics` file picker or clipboard importer unfolds RFC 5545 feeds, auto-classifies Frontier District & Troop 377 events, and strips `ATTENDEE`/`ORGANIZER` lines for strictly zero youth PII.
- **National Scouting-Year (`Jun 1 – May 31`) vs. Calendar-Year (`Jan 1 – Dec 31`) Toggle:** Instant 1-tap year-window toggle on Commissioner 5+ Contact Goal tracking (#1 MyScouting Commissioner Tools forum request).
- **GearLog-Style Printable QR Chuckbox & Tent Tags (`FFH1|GEAR|...`) + Camera Scan-to-Checkout:** 1-tap Patrol assignment pills, printable multi-crate QR label sheets, and camera QR scan-to-checkout / dry check-in.
- **OnX / AllTrails-Style Live NWS Trail Weather, Wind-Chill & Offline NOAA Sunset Strip:** Live `api.weather.gov` forecast, wind-chill (`Feels X°F`), active NWS severe weather alerts, and 100% offline NOAA astronomical sunset time for **HMSR (`40.6350, -76.0280`)** and **Frontier District (`40.2640, -75.8840`)**.
- **Troop Campfire-Style 1-Page Branded PDF Handouts + Pixel Exclusive Widget & Shade Tiles:** Magazine-clean 1-page editorial PDFs with embedded scannable QR codes (native `PdfDocument` `.pdf` share sheet on Android), upgraded Pixel Home-Screen Widget (`+ Log`, `⚡ 30m`, `Red Light`), and two new Android Quick Settings notification-shade tiles (**`Red Map Lantern`** and **`30m Thunder Hold`**).

---

## What's New in v3.3.0 — Breathable 24pt/28pt Editorial Spatial Grid & Uncluttered Top Chrome

1. **Slim 1-Row Top Bar & Scroll-Away Chrome (Reclaiming 35%+ of Screen Height):** Eliminated multi-row sticky header stacking on both Mobile Web and Native Android (`SpatialTopHeader`). Consolidated secondary toggles (`Role Focus Lens`, `Tabletop Privacy Shield`, `Red Map Lantern`, `Lighting Theme`, and `District Scope`) into a sleek **`Field Tools`** popover so the top bar stays airy and uncrowded (`Search`, `Field Tools`, `Settings`), while 14-Day Milestones and Sub-Navigation scroll naturally inside the main canvas.
2. **Generous 24pt–28pt Section Rhythm & Card Breathing Room:** Upgraded page gutters (`20px–32px` / `20.dp`), section vertical gaps (`28px` / `18.dp`), `TonalListTile` internal row spacing (`13.dp` instead of `6.dp`), taller full-bleed `PhotoStageHero` / `PhotographicStageCard` headers (`244–278px` / `240.dp`), taller `PhotoBannerStrip` covers (`160–176px`), larger `68px` / `64.dp` circular ring gauges, and dedicated non-overlapping close headers on mobile slide-up sheets.

---

## What's New in v3.2.0 — Photographic Outdoor Editorial & Developer Craft Overhaul

1. **Full-Bleed Appalachian Outdoor Photography Across Every Tab (PWA & Native Android):** Custom offline-cached outdoor photography (`frontier-ridge.jpg`, `klondike-sled.jpg`, `hmsr-camp.jpg`, `compass-topo.jpg`, `trail-bridge.jpg`, and `camp-coffee.jpg`) embedded directly into both the PWA service worker (`sw.js`) and Android `res/drawable-nodpi/` resources—featuring full-bleed `PhotoStageHero` / `PhotographicStageCard` headers with multi-stop gradient scrims, frosted glass telemetry pills, photographic cover banners on Unit Dossiers, Klondike/First Aid cards, Fundraisers, Quartermaster, and HMSR 2027, plus photographic thumbnails on all 6 unit rows.
2. **Editorial Serif Display Typography (`Fraunces` + `Plus Jakarta Sans` + `JetBrains Mono`):** Elevates headlines with high-craft `Fraunces` optical-size serif display typography paired with `Plus Jakarta Sans` UI copy and `JetBrains Mono` tabular telemetry—styled after flagship outdoor apps (*AllTrails*, *OnX Backcountry*, *PeakVisor*) rather than boxed intake forms.
3. **Zero Permanently-Open Form Clutter ("Read Mode by Default, Click-to-Edit Drawers"):** Eliminates open text boxes, date pickers, and textareas on read views across Roundtable (`Date`, `Venue`, `Theme`, `Topic`, `6:15 PM Staff Notes`), Unit Coaching, AOL Pack Crossover dates, Outing & Vehicle names, Patrol lists, and Emergency hospital details—revealing inputs only when `Edit` is tapped.
4. **Visual Circular Ring Gauges & Compact `S · A · F · E` Tile Grid:** Replaces clinical spreadsheet counters and verbose multi-sentence safety paragraphs with circular SVG/Canvas `VisualRingMetric` / `VisualRingGaugeStat` gauges (HMSR Camp Readiness `Youth A & B`, `Youth Part C`, `Adult A+B+C`, Fundraiser pickups, Camp Nights, Service Hours, Roundtable progress) and a 4-tile visual `S · A · F · E` pre-flight grid.

---

## What's New in v3.1.0 — 90-Day Momentum, AOL Crossover Pipeline, Sled Inspection, Outing Budget & 2027 Wizard

1. **90-Day Unit Health Trend Sparklines & Momentum Deltas (`My 6 Units`):** Automatic historical health snapshots (`UnitHealthSnapshot`) recorded whenever a unit's 1–5 Health Pulse changes, pre-seeded with 90-day Oct–Dec baseline momentum, inline SVG/Canvas trend sparklines + `▲ +0.4` / `▼ -0.2` badges on every unit row and `Pulse` dossier tab, and 90-day momentum lines in the Monthly Frontier District Report.
2. **AOL-to-Troop Crossover Pipeline & Frontier Troop Open-House Directory (`My 6 Units` → `Outreach`):** Aggregate-only Arrow of Light bridging tracker across **Packs 307, 333, 358, and 585** (AOL den count, Troop visit completion toggle, target crossover event/date, bridged count) paired with a shareable **Frontier Troop Open-House Directory** (Troops 358, 585, 377 + linked option, inline `+ Troop` builder, and 1-tap Copy/Share for Cubmasters & Den Leaders).
3. **Klondike / First Aid Meet "Sled & Kit Inspection" (25 Pts) + Expected Patrol Dispatch (`Frontier RT` → `Station Judge`):** 1-tap `En Route` → `On Clock` (auto-starts the problem stopwatch) → `Scored` patrol rotation pills + `+ Expect Patrol` input, plus a collapsible 7-item 25-point Klondike Sled & First-Aid Kit checklist with 1-tap **Apply `<Score>/25` to Patrol Gear Score**.
4. **Troop 377 Outing Fee, Carpool Gas & Patrol Grubmaster Splitter (`Troop 377` → `Outing & Safety`):** Synced live to the Outing Rule Checker headcount and vehicle fleet, calculating recommended **Per-Participant Trip Fee (`$`)**, **Per-Patrol Grubmaster Grocery Envelope (`$`)**, and **Per-Vehicle Fuel Share (`$`)**, with 1-tap **Copy Parent Outing Sign-Up Brief**.
5. **Interactive "Is This Legal in 2027?" 3-Tap Scenario Decision Wizard (`2027 Policy`):** Segmented decision tree covering 4 gray-area field scenarios (`Two-Deep & Overnight Female 21+` incl. Code 42 MBC exclusion, `Carpool & 1-on-1`, `Tenting & 3-Scout Truddy`, and `Jan 1 GTA 7.0.4.3 Grandfathering & Grace Sunset`) with live `PASS` / `STOP` verdicts, citations, and 1-tap Copy Verdict.
6. **Adult Key-3 Training Matrix & "New Leader Welcome Kit" (`My 6 Units` → `Roster`):** 1-tap `✓ YPT Current`, `✓ Position Trained`, and `✓ Weather SCO_800` readiness chips on assigned unit leaders + 1-tap **Welcome Kit** button generating a warm Frontier onboarding note (`my.scouting.org` essentials, 2nd Wed 7:00 PM Roundtable invite, Andy Rimby & Abby Wertman intros).
7. **1-Tap "Tabletop Privacy Shield" (`👁️`) & Rolling 5-Slot Offline Snapshot Vault (`Header & Settings`):** Top-bar eye toggle masking confidential Commissioner coaching notes, contact log goals, and 6:15 PM private staff notes when handing a device across a table, plus a 5-slot offline checkpoint vault (`+ Save Slot` + 30-minute auto-checkpoints + 1-tap `Restore`).

---

## What's New in v3.0.0 — Pro Flagship Design & Architecture Overhaul

1. **Progressive Disclosure & Single-Screen 6-Unit Roster (`My 6 Units`, `Frontier RT`, `Troop 377`):** Eliminates vertical wall-of-cards scroll fatigue. View all 6 Frontier units (**Packs 307, 333, 358, 585 & Troops 358, 585**) on one scannable screen with radial Health Rings, status dots, and touch swipe gestures (swipe right to `+ Log Visit`, swipe left for `Maps`). Tap any unit to open a focused 4-tab **Unit Dossier** (`Pulse` · `Roster & COR` · `Coaching` · `Logs`), plus segmented sub-views across `My 6 Units`, `Frontier RT`, and `Troop 377`.
2. **True Adaptive 2-Pane Desktop & Tablet Cockpit:** Responsive Left Navigation Rail + wide `12-column` master-detail grids on Web/Desktop and `BoxWithConstraints` (`840dp+`) split master-detail layout on Android tablets/foldables alongside mobile slide-up bottom sheets.
3. **"1 Primary CTA + `⋯` Overflow" Diet & Crisp Microcopy:** Replaces multi-row pill clutter with a single primary action + `⋯` overflow menu, strips parenthetical spec-sheet/placeholder microcopy, renders unassigned leader slots as `+ Assign Cubmaster` / `+ Assign Committee Chair` action chips, and automatically normalizes legacy saved JSON states.
4. **Role "Focus Lens" Switcher & Today Cockpit:** One-tap `All Roles` · `Commissioner` · `Roundtable` · `Campout` lens bar highlighting tonight's unit meetings, active GTSS lightning holds, or 2nd Wednesday Roundtable prep.
5. **5-Spoke Instrument Radar Chart, 8-Step Undo (`Ctrl/Cmd+Z`) & Global `⌘K` Quick-Jump Palette:** Replaces raw 25-button `1–5` grids with a custom 5-spoke SVG/Canvas pentagon Radar Chart + tactile sliders, adds topographic pine-contour hero headers and `tabular-nums`, provides an 8-step Undo history stack, and adds instant global `⌘K` search across units, policies, and tools.
6. **Conflict-Free Entity-Level Cloud Merge & In-App Camera QR Scanner / Mayor Tabulator:** Upgrades Google Cloud Firestore sync from whole-blob last-write-wins to per-entity timestamp merging (`units`, `contacts`, `checklists`, `stationJudge`), and adds structured `FFH1|STATION|...` QR encoding + live Camera QR Scanner (`BarcodeDetector` + clipboard/photo import) to aggregate multiple Klondike/First Aid station QR sheets into **District Overall Multi-Station Standings**.

---

## What's New in v2.2.0 — Event Judge, GTSS Lightning Command, Quartermaster & Rumor-Busters

1. **Live Klondike Derby & First Aid Meet "Station Judge & Stopwatch Mode" (`Frontier RT`):** Built-in problem countdown clock with 2-minute warning & haptic alerts, patrol-level 100-point rubric (`Patrol Method`, `Technical Skill`, `Scout Spirit`, `Safety & Gear`), live auto-ranked leaderboard, offline QR/1-page print sheet, and CSV export — strictly Unit # & Patrol Name only (zero youth PII).
2. **Scouting America `SAFE` Pre-Flight, 30-Minute GTSS Lightning Reset Clock & Emergency Card (`Troop 377`):** 1-tap **`⚡ Thunder Heard — Reset 30:00`** shelter timer calculating exact All-Clear time, interactive `SAFE` + Hazardous Weather checklist, editable nearest ER/Urgent Care (`Maps` link) & Hawk Mountain Council emergency escalation card, and Incident vs. Near-Miss vs. Youth Protection reporting protocol.
3. **`my.scouting` Detailed Unit Assessment Wizard & Charter Partner (COR) Relationship Tracker (`My 6 Units`):** Track COR name, last check-in date, facility status, shared annual calendar, and unit budget readiness on all 6 Frontier units, plus generate a 1-tap **Detailed Unit Assessment & Collaborative 30/60/90-Day Action Plan**.
4. **Troop 377 Quartermaster Trailer/Chuckbox Check-Out & 1-Page Patrol Duty Roster Matrix (`Troop 377`):** Tap any gear group (`Tents #1–#8`, `Chuckboxes & 3-Tub Wash`, `Propane Stoves`, `First-Aid & AHMR Lockbox`, `Water Coolers & Dining Flies`) to cycle `Packed Ready → Checked Out → Returned Dry → Needs Repair / Wet`, paired with a 1-tap rotating weekend Patrol Duty Matrix (by Patrol Name only) and dining-fly QR/print sheet.
5. **"2026 → 2027 What Changed" Rumor-Buster Rule Cards & `1080x1080` PNG Share (`2027 Policy`):** Side-by-side `Prior Rule / Common Rumor` vs. `Official 2027 Scouting America Redline` comparison on every policy card, plus 1-tap **`PNG Card`** rendering to download/share a crisp branded `1080x1080` graphic card in leader chats or slides.
6. **Tent-Safe Full-Screen Zero-Blue-Light Red Map Lantern & Aggregate Camping/Service Log:** Dimmable `15%–100%` pure crimson `#D20C0C` on `#000000` OLED map light accessible in 1 tap from the top header or `Troop 377`, plus aggregate annual Troop 377 campout nights and Good Turn service hours counters.
7. **Editable Scouter Profile & "Export Sanitized Starter Template" (`Settings`):** Defaults to Chad D. Geist (`#14690091`), editable inline, with a 1-tap sanitized `.json` starter template exporter (stripping all private visit logs and unit notes) so fellow Frontier Commissioners or ASMs can adopt the app in seconds.

---

## What's New in v2.1.0 — Full Field Command Suite

1. **Live Two-Way Google Cloud Sync Inside Native Android (`CloudSyncManager`):** Link Google Sign-In once via deep-link bridge (`frontierfieldhouse://auth`) so parking-lot voice visit logs and outreach counts sync automatically between your Pixel APK and desktop web app.
2. **Commissioner Award of Excellence & Arrowhead Honor Tracker:** Tracks `5+` unit contacts, `2x/year` Collaborative Unit Service Plan (USP) reviews per unit, `9+` Roundtables, Annual Continuing Ed (CED/CCS), and SAFEguarding/YPT expiration countdown.
3. **"Who Meets Tonight?" Live Radar, Smart Visit Recommender & 1-Tap Google Maps Navigation:** Automatic meeting-night detection, priority next-visit recommendation, and 1-tap Google Maps navigation across all 6 Frontier units, Roundtable, and Hawk Mountain Scout Reservation (HMSR).
4. **1-Tap Collaborative USP Coaching Playbooks:** Pre-populate the 30-Second Contact Logger or send supportive leader follow-up notes for Jan 1 renewals, AOL-to-Troop bridging, Bring-a-Buddy nights, and shared committee load.
5. **100% Offline QR Tabletop Handoff, 1-Page PDF Print Sheets & Troop 377 Fundraiser Box Calculator:** Zero-dependency offline ISO/IEC 18004 QR generator, printable 1-page station/sorting sheets, and master-case (`12 doz/case` & `16 bags/case`) + Feb 8 family pickup check-off calculator.
6. **Android 18 Quick Settings Tile + Offline Field Reminders:** Pull down Android Quick Settings from any screen to tap **`Log Unit Visit`**, plus 100% offline local reminders before 2nd Wednesday Roundtable and Day-28 unit visit nudges.
7. **1-Tap Monthly Frontier District Report & Custom `.cloud.run` Vanity Domain:** Export executive monthly district reports straight to Google Docs (`docs.new`), 1-page PDF, or Markdown (`.md`), and access on **`https://frontier-fieldhouse.cloud.run`**.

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
