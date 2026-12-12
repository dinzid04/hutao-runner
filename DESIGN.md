# DESIGN.md (HuTao Runner Android App)

## Direction Source
- Requested by owner: iPhone / iOS style UI ("pengen style ui iphone yang bagus").
- Override note (R-30 / R-37): Owner explicitly requested iPhone-style UI language. The app adapts iOS Human Interface Guidelines (inset grouped lists, large titles, translucent bottom tab bar, native segmented controls) while keeping HuTao-MD's own color identity instead of generic iOS system blue.

## Design Read & Dials
Reading this as: Local Android bot runner utility for HuTao-MD owners, in an iPhone-inspired light-first grouped interface with HuTao Vermilion accent, dial ENERGY 2 / RHYTHM 2 / MOTION 2.

- **ENERGY 2 (Balanced):** Crisp, bright, tactile iOS hierarchy with generous spacing and one unmistakable brand accent.
- **RHYTHM 2 (Consistent with purposeful breaks):** Hero status/action block on the primary screen breaks from the standard inset grouped form rows below; log view shifts to a continuous readable feed with segmented filters; setup screen focuses on state clarity.
- **MOTION 2 (Purposeful transitions):** Standard iOS spring transitions on tab switch, toggle switches, and sheet presentation; no looping pulses or decorative animations (respects reduced motion).

## Palette (Verified WCAG AA via contrast-check.py)
Active palette: neutral surfaces + 1 core brand accent (HuTao Vermilion) + 1 semantic live-status green (always paired with text).

### Light Mode (Default)
- Canvas background: `#F2F2F7` (iOS system grouped surface)
- Elevated grouped surface: `#FFFFFF`
- Hairline divider / border: `#D1D1D6`
- Primary ink: `#111113` (18.86:1 on `#FFFFFF`, 16.90:1 on `#F2F2F7`)
- Secondary ink: `#57575F` (7.16:1 on `#FFFFFF`, 6.41:1 on `#F2F2F7`)
- Brand accent (HuTao Vermilion): `#C4252B` (5.76:1 on `#FFFFFF`, 5.76:1 white text on `#C4252B`, 5.16:1 on `#F2F2F7`)
- Semantic online status: `#157347` (5.87:1 on `#FFFFFF`, always paired with status label text)

### Dark Mode (Supported via Theme Switch in Atur)
- Canvas background: `#000000`
- Elevated grouped surface: `#1C1C1E`
- Primary ink: `#F5F5F7` (15.63:1 on `#1C1C1E`)
- Secondary ink: `#A1A1AA` (6.64:1 on `#1C1C1E`)
- Brand accent (Dark): `#FF6B6E` (6.14:1 on `#1C1C1E`)

## Typography
- Primary UI typeface: SF Pro Display / SF Pro Text (or system sans with iOS optical sizing) chosen directly to match the owner's iPhone UI request.
- Large Title headers: 32-34pt Bold, left-aligned, tight tracking.
- Body and list rows: 16-17pt Regular/Medium.
- Section captions and footnotes: 13pt Regular in `#57575F`.
- Monospace (`SF Mono`): restricted strictly to Pairing Code and log timestamps, never used as decorative display headings.

## Identity Motif & Visual Decisions (R-31)
- **Why light-first with theme toggle:** Most bot runners default to black hacker screens; a bright iOS grouped surface feels approachable, clear outdoors, and unmistakably iPhone-like, while dark mode remains selectable in Settings.
- **Why HuTao Vermilion (`#C4252B`) instead of iOS blue:** Anchors the app to HuTao-MD's brand identity while passing WCAG AA on white and light gray surfaces.
- **Why 3 bottom tabs (`Bot`, `Log`, `Atur`):** Every tab maps to a real core workflow with zero dead destinations (R-24).
- **Why translucent blur only on the bottom tab bar and top bar when scrolling:** Keeps iOS tactile depth within the R-10 glassmorphism dose cap (max 1-2 elements).
- **Why no invented logo graphic or fake telemetry:** Until the owner supplies an app icon, the header uses a clean typographic wordmark (`HuTao Runner`), and mockups show honest placeholders (`[REAL DATA]`, `-- MB`, `XXXX - XXXX`) instead of fabricated metrics (R-17, R-23, R-38).
- **Radius hierarchy (R-11):** 16px for grouped cards, 12px for primary full-width buttons, 10px for segmented control, 28px for floating translucent tab bar.

## Navigation & Screen Jobs
1. **Bot:** Start/stop/restart the local Node.js bot and link WhatsApp via 8-digit Pairing Code.
2. **Log:** Inspect runtime output filtered by Semua, Perintah, or Error, and send console commands directly.
3. **Atur:** Configure `settings.js`, switch theme (Terang / Gelap / Sistem), check ARM64 runtime status, update SC, and back up WA session.
4. **Persiapan (First-Run / Offline / Error State):** Download and extract pre-built ARM64 dependencies without Termux or `npm install`, request battery permission, and show explicit retry recovery on network errors (R-27).
