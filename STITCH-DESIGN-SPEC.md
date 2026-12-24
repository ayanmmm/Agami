# AGAMI — Stitch "Agami Liquid Glass" Redesign: Implementation Spec

Source of truth: `C:\Users\AyanMaity\Downloads\stitch_agami_design\stitch_agami_design\`
- `agami_design_system.md` — design system (read fully).
- `<screen>/code.html` — one HTML mock per screen (home, notes, planner_matrix, focus,
  budget_planner, more, settings, calendar, routines, occasions, grocery_prices,
  home_quick_add, new_task, add_note, add_routine, add_occasion, add_grocery_price,
  add_edit_budget, edit_bottom_dock).

**Rule: match the stitch mock's structure, density and token usage. Preserve ALL app
functionality, data, view ids and public Java signatures. Visual + layout changes only —
no data-layer (com.agami.dailyplanner.data.*) edits. No new dependencies.**

## 1. Color tokens (values/colors.xml) — light, from stitch
| token | value | used for |
|---|---|---|
| text_primary | `#041C36` (on-surface) | headings, titles, body |
| text_secondary | `#41474F` (on-surface-variant) | subtitles, hints, counts |
| action | `#1D5A8A` (primary-container) | active chips/tabs, links ("All", "Add task"), accent icons |
| on_action | `#FFFFFF` | text on action surfaces |
| secondary | `#A43B2C` | FAB fill, primary commit buttons (Save, Start focus, Purchase) |
| fab_action | `#A43B2C` | FAB background |
| success / warning / error | keep semantics; error `#BA1A1A` | |
| note_sky | `#E3F1FD` | note card tint 1 (stitch "sky glass") |
| note_peach | `#FDECE5` | note tint 2, Occasions tile |
| note_lavender | `#EEE9FE` | note tint 3, Budget tile |
| note_mint | `#E4F5EC` | note tint 4, Routines tile |
| note_sand | `#FDF3DE` | note tint 5, Grocery tile |
| q1_red | `#B91C1C` | Urgent & Important heading/checkbox |
| q2_amber | `#92400E` | Urgent & Unimportant |
| q3_green | `#166534` | Not Urgent & Important |
| q4_blue | `#1E40AF` | Not Urgent & Unimportant |
| glass_bg | `#91FFFFFF` (58%) | glass card surface |
| glass_bg_alt | `#A6FFFFFF` (65%) | nested wells, sheets |
| glass_border | `#D9FFFFFF` (85% specular border) | card + well + dock border |
| glass_highlight | `#99FFFFFF` | top sheen gradient start |
| border | `#C1C7D0` (outline-variant) | strokes on inputs |
| card_elevated | `#D9FFFFFF` | dialog surfaces |

Background (bg_gradient.xml, both themes' base): stitch mesh = `#F8F9FF` base with 4
soft radial glows — approximated on Android with layer-list:
1. solid `#F8F9FF`
2. linear diagonal (angle 315) `#B9DDF7` → `#F8F9FF`
3. vertical (angle 0) transparent → `#B3FDECE5` (peach, right)
4. angle 225 `#00EEE9FE` → `#80EEE9FE` (lavender, bottom-left)
Values per the token table; night values already handled in values-night/colors.xml.

## 2. Dimensions (values/dimens.xml)
- `radius_card` **24dp** (lg), `radius_inner` **16dp** (md), `radius_chip` **24dp** (pill at 48dp height),
  `radius_button` **9999dp** (full pill), `radius_search` **24dp** (pill).
- `sp_card_pad` **16dp** (p-gutter-lg), `sp_screen` 16dp, `sp_card_gap` 12dp, `sp_grid_gap` 12dp.
- Dock: keep existing 64/32/4-6/48/2 tokens — matches stitch pill (p-1.5 ≈ 6dp vertical).
- FAB: keep 56dp? App currently 52dp — set `fab_size` **56dp** (stitch 14×14px = 56dp).
- `sp_bottom_clearance` / `dock_container_margin` keep 72dp.

## 3. Typography (values/themes.xml)
Bundling Geist/DM Sans is out of scope → system font stack:
- Headings/display: `sans-serif-medium`/`textFontWeight 600`, letterSpacing −0.02…−0.04, tight line spacing 1.2.
- Body: Roboto 400, 13–14sp, lineSpacing 1.2–1.4.
- Labels/captions: 11–13sp medium.
- **NEW style `Text.Agami.Mono`**: `monospace` 13sp 500 — timer readouts, ₹ figures, dates
  (`tabular-nums` equivalent). KPI large readout: `Text.Agami.Kpi` already 24sp; bump to **28sp**
  with −0.02 tracking for the "display-lg-mobile" hero (Budget "Left this month" ₹0, Focus time
  may stay larger per its dial spec).
- Greeting/page title = 22sp 600 (`Text.Agami.PageTitle`/`Greeting` already 22–24sp; set Greeting to 22sp).
- Section headings: card titles = `Text.Agami.CardHeading` (14–16sp); group labels
  ("Pinned", "Daily Life", "Preferences") = `Text.Agami.GroupHeading` (11sp 500, tracking 0.04, secondary color).

## 4. Components
- **Glass card** (`glass_card.xml`): surface 58% white + top sheen + 1dp 85% white border, 24dp radius. Done in shared pass.
- **Nested well**: `chip_glass.xml`/`bar_*` inner containers → 65% white, 16dp radius, 1dp border.
- **Chips** (filter, presets, modes): full pill; selected = solid `#1D5A8A` + white text + shadow-sm;
  unselected = 70% white glass + 1dp border + on-surface text. (stitch: bg-surface-bright/70).
- **Primary button**: full pill, bg `#A43B2C` (secondary), white 13sp medium text, 12–14sp vertical pad.
- **FAB**: 56dp circle, `#A43B2C`, white `ic_add`, tinted shadow (elevation 4dp), bottom-right,
  sits above dock with `fab_gap` (16dp) clearance.
- **Dock**: 75% white capsule, 85% white border, active tab SOLID white capsule with
  `#1D5A8A` icon (filled where stitch marks FILL=1) + 10sp semibold label; inactive = on-surface
  10sp label, outline icon. Colors: `dock_glass #BEFFFFFF`, `dock_tab_glass #FFFFFF`,
  `dock_icon_active #1D5A8A`, `dock_icon_inactive #041C36` (light). Dark: keep existing night values
  but shift `dock_icon_active` → `#99CBFF`, `dock_icon_inactive` → `#EAF1FF`, `dock_tab_glass` → `#33FFFFFF`.
- **Icons**: 20–24dp, outline style, **stroke 1.8dp**, round caps; active states use filled variants
  where the mock uses FILL=1 (dock home, sticky note, grid_view, schedule, rupee, more dots).

## 5. Screen structure (per stitch mock)
- **Home**: header "Agami" (title-lg) + calendar & settings icon buttons. Greeting glass card:
  date (11sp secondary, tabular), "Good <part>, <name>" 22sp, "Focus on what matters today" 13sp.
  Then per-section glass cards (Today's tasks / Routines / Upcoming): header row = 14sp title +
  "All" 13sp `#1D5A8A` link; body = nested well (65% white, 16dp) with 13px secondary text and
  inline accent link. FAB bottom-right.
- **Planner**: header "Matrix" 22sp + search/calendar/⋮ round icon buttons. Collapsible pill
  search bar. 3-tab segmented row: **List / Kanban / Timeline** (full pills, selected solid
  `#1D5A8A` white text). Matrix view: 2×2 grid, 12dp gap; each quadrant card 24dp glass with
  11sp colored quadrant heading (q1–q4 colors) + count right; task rows = 65% white well 12dp
  radius, 15px quadrant-colored checkbox circle, 11sp title + 10sp date subtitle.
- **Focus**: header "Focus" + "Today · Xm completed" 11sp secondary; history + tune round
  buttons. 3-mode pill (Focus / Short break / Long break) on a 55% white track. Context strip
  glass card: 32dp note-sky circle icon + "Current task" 10px + task title 14px + "N sessions"
  fire pill on right. Centered dial: **240dp** glass circle (55% white, 1dp border, 24dp shadow)
  with SVG-like progress ring drawn in code (track rgba(4,28,54,.08) 5dp, progress `#1D5A8A`
  5dp rounded cap, thumb dot), 42sp semibold tabular time centered + 10px hint. Below: minus/plus
  36dp round glass buttons + 15/25/45/60m pill presets (selected = solid `#1D5A8A`), then reset
  48dp round + full-width "Start focus" terracotta pill with play icon.
- **Budget**: header "Agami" + appearance icon; "Budget Planner" 22sp + glass "Preview" pill.
  Month selector: 40dp round glass prev/next + centered month 14sp `#1D5A8A`. Summary glass card:
  "Left this month" 13sp, ₹0 **28sp semibold tabular**, "₹0 left in your plan" 11sp; then
  divide-y rows Take-home (with chevron + "edit") / Spent / Saved (14sp titles, values 14sp).
  "Categories" 16sp heading + ⋮; Spending glass card: rows = category 14sp left; right column
  value 14sp + chevron, "Plan ₹0" 11sp below.
- **Notes**: header "Notes" + layout-toggle & label round glass buttons. Pill glass search bar
  (search + input + checklist + mic icons). Filter chips All/Pinned/Checklists/Ideas. Sections
  "Pinned" / "Others" (11px secondary) with **2-column masonry** of 24dp note cards cycled through
  the 5 pastel tints (85% opacity), 14px title, pin icon top-right (pinned), 13px body, 11px
  pill tag chips (75% white), checkbox rows for list notes, alarm chip for reminders.
- **More**: header "Agami" small + "More" 22sp + settings round button. Lower-anchored hub:
  "Daily Life" 3-col grid tiles (96dp min, peach/mint/sky icon circles: Occasions heart, Routines
  check, Calendar) each 13px label; "Finance" 2-col cards (lavender rupee / sand basket circles,
  14px title + 11px sub); "Application" glass card divide-y rows (Edit Bottom Dock, Settings)
  with chevron.
- **Settings**: back arrow + "Settings" 22sp. Profile glass card: 48dp `#1D5A8A` avatar circle
  (initial) + name 14sp + "Personal Workspace · INR (₹)" 11sp + "Edit" pill. "Preferences"
  group: glass card divide-y rows, 20px `#1D5A8A` icon + 14px title + switch. "Workspace & Data"
  group: Customize Bottom Dock / Local Backup rows with chevrons.
- **Calendar**: "Daily Life" + "Calendar" header + "Today" pill; month prev/next; glass month
  grid: 7-col, 40dp round day cells, selected = solid `#1D5A8A` white; event dots 4dp colored.
- **Routines / Occasions**: header + search/calendar/⋮; collapsible pill search; optional filter
  chips (occasions: All/Birthday/Anniversary/Holiday; grocery: All/Dairy/Produce/Pantry);
  glass card with title + count + add; empty state text.
- **Grocery**: header "Grocery prices" + subtitle; search panel with category chips; CTA row:
  full-width "Purchase" terracotta pill + glass "Search" pill.
- **Editors/sheets** (new_task, add_note, add_routine, add_occasion, add_grocery_price,
  add_edit_budget, home_quick_add, edit_bottom_dock): bottom sheets → full 24dp top radius,
  glass 65% surface; stitch `add_note` shows a full-screen note composer: 3-mode pill row
  (Note/Checklist/Idea), pastel canvas card (tint selector row of 5 dots), full-width
  terracotta "Save note". `home_quick_add` = 2-col grid of pastel-tinted action tiles
  (Task/Note/Routine/Occasion/Grocery/Budget) + "Start 15 min focus session" pill row +
  circular close. `edit_bottom_dock` = glass sheet with 6 dock rows (icon + label + toggle).

## 6. Non-negotiables
- Data layer, Room schema, backup format, reminder logic, cross-module sync: UNTOUCHED.
- All existing view ids, adapter contracts and public Java method signatures preserved.
- Light mode is the priority (stitch is light-only); dark must still render via
  values-night colors (no white-on-white).
- 48dp minimum touch targets everywhere; 10sp absolute label floor.
- Every agent MUST pass: `assembleDebug` AND `testDebugUnitTest` (28 tests) on its own
  `-PagamiBuildRoot` before reporting done.
