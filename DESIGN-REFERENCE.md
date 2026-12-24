# AGAMI — Design System Reference (page by page)

Re-issued after the **Stitch "Agami Liquid Glass" redesign** pass (2026-12-16).
Every value below is the **source of truth from the live code/resources**.
To compare on your phone: `pixels = dp value × (screen dpi ÷ 160)`.
Source files (all under `app/src/main/`):

| Token type | File |
|---|---|
| Spacing / radii / sizes | `res/values/dimens.xml` |
| Light colors | `res/values/colors.xml` |
| Dark colors | `res/values-night/colors.xml` |
| Type scale, glass card, buttons, chips, sheets | `res/values/themes.xml` |
| Mesh background | `res/drawable/bg_gradient.xml` |
| Dock bar / capsule / tab | `java/.../ui/kit/GlassBottomDock.java` + `res/layout/nav_dock_item.xml` + `res/drawable/dock_pill.xml`, `dock_tab.xml` |
| Stitch mock (authoritative) | `STITCH-DESIGN-SPEC.md` (binding spec for this pass) |

The stitch web design tokens are translated to Android resources; the mesh
background is approximated with a 3-layer linear-gradient layer-list (a true
radial mesh isn't available pre-33 without custom drawables). Geist / DM Sans /
DM Mono are **not** bundled (out of scope) → the system font stack is used and
`Text.Agami.Mono` (monospace) substitutes for DM Mono on timers, dates and ₹.

---

## 1. Global type scale (system Roboto = `sans-serif`; "medium" = `sans-serif-medium`)

| Style | Size | Weight | Color | Used in |
|---|---|---|---|---|
| `Text.Agami.AppTitle` | 22sp | 700 | `text_primary` | Home "Agami" wordmark |
| `Text.Agami.PageTitle` | **22sp** | 600 medium | `text_primary` | All page titles (headline-lg-mobile) |
| `Text.Agami.Greeting` | 22sp (autosizes 18–22, 1 line) | 600 medium | `text_primary` | Home greeting |
| `Text.Agami.SectionHeading` | 16sp, -0.02 tracking | 600 medium | `text_primary` | Home, Focus, Grocery, Occasions, Routines, More |
| `Text.Agami.CardHeading` | 14sp | 500 medium | `text_primary` | Calendar, Routines, Settings rows |
| `Text.Agami.Body` | 14sp | 400 | `text_primary` | General body copy |
| `Text.Agami.Secondary` | 13sp | 400 | `text_secondary` | Subtitles, descriptions |
| `Text.Agami.Caption` | **11sp** | 400 | `text_secondary` | Meta labels, day-of-week |
| `Text.Agami.Kpi` | **28sp** (display-lg-mobile), -0.02 | 600 medium | `text_primary` | Budget / Focus hero numbers |
| `Text.Agami.Mono` (new) | 13sp monospace, 500, 1.4 | — | `text_secondary` | Timers, tabular dates, ₹ figures |
| `Text.Agami.Action` | 14sp | 500 medium | `action` | Tappable text actions ("All", "+ Add", …) |
| `Text.Agami.GroupHeading` | 13sp, 0.04 tracking | 600 medium | `text_secondary` | Section/group captions (Settings, More) |

Line spacing: 1.2× headings / 1.4× body. Page-title header helper is 22sp
(`Ui.header()`). Brand wordmark is **"Agami"**.

## 2. Spacing system (`dimens.xml`)

| Token | Value | Meaning |
|---|---|---|
| `sp_screen` | 16dp | Edge-to-content gutter on every page |
| `sp_header_h` / `sp_header_v` | 16dp / 8dp | Page header horizontal / vertical padding |
| `sp_card_gap` | 12dp | Gap between stacked cards |
| `sp_card_pad` | 16dp | Padding inside a glass card |
| `sp_inner_pad` | 12dp | Padding inside an inset panel |
| `sp_grid_gap` | 12dp | Grid cell gap (Budget 2×2 KPIs, Focus KPI row) |
| `sp_bottom_clearance` | 72dp | Bottom scroll inset tracking the dock |

## 3. Radii, sizes, glass surfaces

| Token | Value | Where |
|---|---|---|
| `radius_card` | **24dp** | Glass card corners |
| `radius_inner` | **16dp** | Inset panels inside cards |
| `radius_chip` | **9999dp (full pill)** | Filter chips |
| `radius_button` | **9999dp (full pill)** | Buttons |
| `radius_search` | 24dp | Search field pill radius |
| `radius_segment` | **9999dp** | Planner segmented view control |
| `fab_size` | **56dp** circle | Floating Add button (stitch secondary) |
| `fab_icon` | 24dp | The "+" inside the FAB |
| `fab_elevation` | 4dp | FAB shadow |
| `btn_height` / `touch_min` | 48dp | Button height / minimum touch target |

**Glass surfaces:** `glass_bg` **58% white** (light `#91FFFFFF`, dark `#99263449`),
`glass_bg_alt` 65% white nested wells (light `#A6FFFFFF`), 1dp specular
`glass_border` (light `#D9FFFFFF` = 85% white) on `glass_card`; ~2dp elevation.
**FAB / primary buttons:** solid terracotta `secondary` `#A43B2C`, white
`on_action` text, full-pill radius, 48dp tall. **Dock capsule:** ~75% white
light. **Sheets/dialogs:** top corners 24dp, glass surface. **Page animation:**
220ms slide-in / fade-out.

## 4. Colors (light ↔ dark)

| Token | Light | Dark |
|---|---|---|
| `text_primary` (on-surface) | `#041C36` | `#F1F5F9` |
| `text_secondary` (on-surface-variant) | `#41474F` | `#B2BFCE` |
| `action` (primary-container) | `#1D5A8A` | `#8DC9F0` |
| `on_action` | `#FFFFFF` | `#101C30` |
| `secondary` / `fab_action` (terracotta) | `#A43B2C` | `#D97C6C` |
| `glass_bg` (58%) | `#91FFFFFF` | `#99263449` |
| `glass_bg_alt` (65%) | `#A6FFFFFF` | `#80263449` |
| `glass_border` / `glass_highlight` | `#D9FFFFFF` / `#99FFFFFF` | `#33415268` / `#1FFFFFFF` |
| `border` | `#C1C7D0` | `#415268` |
| Mesh base / washes | base `#F8F9FF`, sky `#B9DDF7`, peach `#FDECE5`, lavender `#EEE9FE` | base `#0B1322` + muted washes |
| Note tints (sky/peach/lavender/mint/sand) | `#E3F1FD / #FDECE5 / #EEE9FE / #E4F5EC / #FDF3DE` | muted variants |
| Quadrants q1–q4 | `#B91C1C / #92400E / #166534 / #1E40AF` | `#E06E6E / #EDB25C / #6FBF8A / #7EA3E0` |
| Focus ring | track `#14041C36`, progress `#1D5A8A` | same family |
| Semantic | success `#166534` · error `#BA1A1A` · warning `#5B3700` | lighter variants |

## 5. Pages (what each page uses)

All pages share: 16dp gutter, 12dp card gaps, glass cards (24dp radius, 16dp
pad, 1dp specular edge, ~2dp elevation), PageTitle 22sp/600, bottom inset
`sp_bottom_clearance` (72dp).

| Page | File(s) | Notable elements |
|---|---|---|
| **Home** | `page_home.xml` | AppTitle 22sp "Agami"; Greeting 22sp autosized; glass widget cards + `Text.Agami.Action` "All" links; Quick-add FAB (terracotta 56dp) |
| **Notes** | `skeleton_page.xml` + Java-built | Search pill + checklist/mic quick-capture; filter chip row (**All / Pinned / Checklists / Ideas**, single-line, horizontally scrollable); 2-col pastel-tinted grid or list; terracotta FAB; empty-note guard in `NoteEditor.saveNote` |
| **Planner** | `planner_page.xml` | Segmented Grid/List/Kanban/Calendar control (full-pill track, gliding thumb); rounded search; Filter/Sort chips; 2×2 quadrant grid (q1–q4 colors; mapping preserved: top-left 1·Do First … bottom-right 4·Low); `planner_editor.xml` bottom inset 72dp |
| **Focus** | `focus_page.xml` | **240dp** glass dial (progress ring, 42sp mono time, "Tap dial to start"); mode pill (Focus/Short/Long); preset row (**− 15m 25m 45m 60m +**, horizontally scrollable so it never edge-clips); state-aware start/pause/stop; `Text.Agami.Mono` readouts |
| **Budget** | `budget_page.xml` | Month selector; 2×2 KPI grid (28sp `Text.Agami.Kpi`, 12dp gaps, ₹ in mono); "Not set" plan statuses; utilisation bar; INR transaction rows |
| **Grocery / Routines / Occasions / Calendar** | respective pages | Consistent 22sp headers, glass cards, `Text.Agami.Action` tappable text, 48dp touch targets, 72dp clearance |
| **More** | `page_more.xml` + Java-built | Lower-anchored hub — **Daily Life** tiles (3-col, 96dp, pastel icon disc + 11sp single-line label) and **Finance** cards; module groups; application-level actions (edit dock, settings) |
| **Settings** | `page_settings.xml` | Profile card; `GroupHeading` captions; theme radio + "Liquid Glass Theme" switch; hand preference; reduce-animations; dock editor; backup/restore; "About Agami" |

## 6. Bottom dock (current spec, verified)

| Property | Value |
|---|---|
| Bar | 64dp tall, 32dp radius, 12dp L/R + 8dp bottom margins, 4dp h / 6dp v padding |
| Bar fill | light ~36→30% white gradient (`dock_glass`/`dock_glass_grad`); dark `#202536` 65→48% |
| Active capsule | 48dp tall, 2dp side inset, 24dp radius, white ~75% (light) fill, 1dp border |
| Icons | 22dp outlined, 1.8dp stroke, theme-aware; active `#1D5A8A` light / `#99CBFF` dark |
| Labels | 11sp → 10sp autosize floor, single word, 3dp under icon; **Home / Note / Planner / Focus / Budget / More** |
| Content clearance above dock | 72dp (`dock_container_margin` = bar 64 + bottom 8) |
| Selection | 220ms ease-in-out glide + color blend; snaps under reduced-motion |

---
*Re-issued 2026-12-16 from the live `dimens.xml`, `values/colors.xml`,
`values-night/colors.xml`, `themes.xml`, `bg_gradient.xml`, `GlassBottomDock.java`,
`nav_dock_item.xml` and per-page layouts after the Stitch Liquid Glass
redesign. Verified on device: light + dark, 1080×1920 @480 (360dp).
Install `AGAMI-DailyPlanner-debug.apk` (project root, 02:53 build).*
