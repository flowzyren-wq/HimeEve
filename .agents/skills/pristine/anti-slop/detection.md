# Anti-AI-Slop Detection Taxonomy (1st & 2nd Generation)

AI slop is **not** the mere presence of a gradient, card, rounded corner, or sans-serif font. **AI slop is the unexamined co-occurrence of training-distribution defaults where no product-specific design decision was made.**

PRISTINE audits 24 concrete tells across 6 categories, covering both **1st-Generation Slop** (2023–2025 SaaS glow templates) and **2nd-Generation Slop** (2025–2026 reactionary editorial/brutalist clichés).

---

## 1. Visual & Surface Slop (`VS`)

| ID | Tell | Default Severity | Why It Fails | Legitimate Exception (`OVERRIDE`) |
|---|---|---|---|---|
| `VS-01` | **Default Indigo/Purple-to-Cyan Hero or Text Gradient** (`#6366F1 -> #A855F7 -> #EC4899` / `bg-gradient-to-r from-indigo-500 via-purple-500 to-pink-500` / `background-clip: text` headlines) | `P0` (text) / `HIGH` (surface) | Strongest statistical fingerprint of unguided LLM output; destroys headline crispness and brand distinction. | Brand guidelines or existing repo tokens explicitly define violet/indigo primary hues. |
| `VS-02` | **Unmotivated Glassmorphism Soup** (stacked `backdrop-filter: blur()` cards over floating neon blobs) | `HIGH` | Reduces contrast unpredictability, causes GPU overdraw on mobile, and mimics generic crypto templates. | Single-layer sticky navigation chrome or native iOS/macOS system materials with verified `>=4.5:1` contrast. |
| `VS-03` | **Ambient Neon / Colored Drop-Shadow Glows** (`box-shadow: 0 0 30px rgba(139,92,246,0.5)`) | `HIGH` | Replaces structural hierarchy with cheap decoration; blurs component boundaries. | Explicit gaming/cyber/synth hardware brief or subtle `<=2px` focus ring. |
| `VS-04` | **2nd-Gen Reactionary Cliché Palette** (unprompted `#F4F1EA` warm-cream + `#D97757` terracotta serif on a B2B DevOps tool, or `#0A0A0A` + `#CCFF00` acid-lime on a healthcare app) | `MEDIUM` | Swaps one generic AI cluster for another without domain alignment. | Authentic editorial publication, ceramic/hospitality brand, or motorsport/streetwear brief where palette fits subject. |
| `VS-05` | **Muddy High-Spread Black Shadows on Light Surfaces** (`0 20px 50px rgba(0,0,0,0.3)`) | `MEDIUM` | Looks dirty and physically implausible compared to crisp border hairlines + subtle layered ambient elevation. | High-elevation modal scrims (`<dialog>` backdrop). |
| `VS-06` | **Monotonous Single-Accent Saturation** (every badge, icon box, button, link, chart bar, and border painted the exact same accent hue) | `MEDIUM` | When everything is accented, nothing has focal priority. | Reserve primary accent for primary actions and active states; use neutral ink/surfaces for 85%+ of UI. |

---

## 2. Layout & Structural Slop (`LS`)

| ID | Tell | Default Severity | Why It Fails | Legitimate Exception (`OVERRIDE`) |
|---|---|---|---|---|
| `LS-01` | **Cloned 3-Column Icon-Box Feature Grid** (3+ identical rounded cards, each with a `40x40` tinted icon square, 2-word title, and 2-line generic blurb) | `HIGH` | Canonical LLM landing-page filler that treats unequal product capabilities as interchangeable boxes. | Genuine 3-tier pricing comparison or uniform catalog items with distinct structured metadata. |
| `LS-02` | **Predictable Landing Page Assembly Line** (Centered Pill Eyebrow -> Gradient H1 -> 2 Centered Buttons -> Fake Logo Strip -> 3-Col Feature Cards -> 3 Fake Testimonials -> Centered CTA Box) | `HIGH` | Reads immediately as a generated wireframe rather than a product-led narrative. | Break rhythm with asymmetric product workbench, interactive preview, architectural diagram, or specification table. |
| `LS-03` | **Bento-Box / Card Over-Wrapping** (every label, stat, paragraph, and list wrapped in its own bordered `rounded-2xl` card inside another bordered card) | `HIGH` | Creates visual noise ("box-inside-box disease") and wastes 30–40% of viewport width on double padding. | Distinct dashboard widgets from independent data sources; prefer clean hairlines, whitespace, or tables inside widgets. |
| `LS-04` | **Uniform Border-Radius Flattening** (`rounded-2xl` / `16px+` applied identically to outer containers, inner inputs, buttons, badges, and avatars) | `MEDIUM` | Breaks concentric optical geometry (`inner_radius = max(0, outer_radius - padding)`) and hierarchy. | Nested radii scaled proportionally (`outer 16px -> padding 8px -> inner 8px`). |
| `LS-05` | **Desktop Layout Squeezed / Linearized Blindly on Mobile** (horizontal overflow, `min-width: 900px` tables, or 12 stacked full-height KPI cards pushing primary task 2,500px down) | `P0` (overflow) / `HIGH` (UX) | Fails real mobile ergonomics and WCAG reflow. | Responsive priority reflow, compact 2-up summary grid, or horizontal scroll container with explicit affordance on wide matrices. |
| `LS-06` | **Hero Banner Inside Operational Views** (putting a giant marketing welcome banner at the top of an everyday SaaS dashboard or settings page) | `HIGH` | Wastes prime `Operate`-mode vertical viewport space on repeat visits. | Dismissible first-run onboarding checklist with real setup actions. |

---

## 3. Typography & Copywriting Slop (`TC`)

| ID | Tell | Default Severity | Why It Fails | Legitimate Exception (`OVERRIDE`) |
|---|---|---|---|---|
| `TC-01` | **Emoji Used as Functional UI Icons** (`🚀`, `✨`, `⚡`, `🔒`, `📊` inside nav items, buttons, KPI headers, or feature icons) | `HIGH` | Renders inconsistently across OS platforms, lacks stroke/color token control, and screams prototype slop. | User-authored workspace document icons (Notion-style) or explicit casual social/kids product. |
| `TC-02` | **Gratuitous Tracked-Out Eyebrow Pill Above Every Section Heading** (`✨ FEATURES`, `🚀 WHY CHOOSE US`, `💎 PRICING` in `uppercase tracking-widest` above every `<h2>`) | `MEDIUM` | Mechanical filler when headings are too vague to stand on their own. | Meaningful structural index numbers (`01 / Architecture`) or category breadcrumbs in long-form docs. |
| `TC-03` | **Single-Word Italic/Color Gimmick in Every Headline** (*"Build *faster* with *intelligent* workflows"*) | `MEDIUM` | Overused 2nd-gen editorial cliché when repeated across sections. | Used at most once on an editorial masthead when typographically earned. |
| `TC-04` | **Fabricated Social Proof, Fake Logos, or Placeholder Slop** (`Trusted by 10,000+ teams at AcmeCorp, Globex`, `"Game-changer!" — Sarah J.`, `Lorem ipsum`, `[TODO]`) | `P0` | Dishonest/deceptive in production and immediately recognizable as hallucinated filler. | Explicitly attributed real data, or clearly marked sample datasets (`data-sample="true"` + visible sample caption). |
| `TC-05` | **AI Marketing Buzzword Soup** (*"Unleash seamless next-gen synergy", "Supercharge your workflow effortlessly", "Elevate your digital experience"*) | `MEDIUM` | Communicates zero concrete product mechanism or user outcome. | Plain, specific noun-verb product language describing exact inputs, speeds, and outputs. |
| `TC-06` | **Flat Typographic Hierarchy & Missing `tabular-nums`** (`h1`/`h2`/`body` within `4px` of each other; jittering proportional digits in tables/KPIs) | `MEDIUM` | Destroys scan path and numeric column alignment. | Establish clear scale ratio (`>=1.25` for `Operate`, `>=1.4` for `Persuade`) and `font-variant-numeric: tabular-nums`. |

---

## 4. Motion, Interaction & Functional Slop (`MF`)

| ID | Tell | Default Severity | Why It Fails | Legitimate Exception (`OVERRIDE`) |
|---|---|---|---|---|
| `MF-01` | **Dead / Decorative Controls (Fake Functionality)** (search inputs that don't filter, filter pills that don't switch state, `<button>` with no handler, `href="#"` dead links) | `P0` | Violates functional integrity—looks like a screenshot of an app rather than working software. | Explicitly `disabled` controls with tooltip/note explaining prerequisite state. |
| `MF-02` | **Blanket `transition: all` or Layout-Property Animation** (animating `width`, `height`, `top`, `left`, `margin` continuously) | `P0` | Causes style recalculation storms, unintended layout flashes on resize/theme switch, and 30fps jank. | Measured accordion height transition using `grid-template-rows: 0fr -> 1fr` or explicit `transform`/`opacity`. |
| `MF-03` | **Card Hover Scale-Up (`hover:scale-105`) & Uniform Bounce Everywhere** | `HIGH` | Blurs text subpixel rendering, overlaps neighboring grid items, and feels amateurish on dense UIs. | Subtle border/surface luminance shift on cards; `transform: scale(0.98)` only on `:active` button press. |
| `MF-04` | **Missing `prefers-reduced-motion` Gate** (keyframe loops, scroll reveals, or slide transitions with no reduced-motion fallback) | `P0` | Accessibility failure (WCAG 2.3.3 / vestibular discomfort). | Pure color/opacity hover states with zero spatial translation/zoom. |
| `MF-05` | **Happy-Path-Only Screens** (async lists, forms, or dashboards with zero `loading`, `empty`, `error`, or `focus-visible` states) | `HIGH` | Breaks immediately under real user input, keyboard navigation, or empty datasets. | Purely static typographic essay with no async data or interactive inputs. |
| `MF-06` | **Left-Border Accent Stripe on Every Card** (`border-left: 4px solid #8B5CF6` across KPI/info cards) | `MEDIUM` | Classic LLM dashboard tell that mimics callout boxes on non-alert content. | Reserved strictly for semantic inline warning/error callouts or active vertical nav indicators. |
| `MF-07` | **Implausible `scale(0)` Entrance, `ease-in` UI Entry, or Layout Keyframes** (`scale(0)`, entrance `ease-in`, or `@keyframes` mutating `top/left/width/height`) | `HIGH` | Violates physical motion continuity and causes per-frame layout recalculation jank. | Exit animations using fast `<=140ms ease-in`. |
| `MF-08` | **Hover-Only Critical Row Actions** (`opacity: 0` Edit/Delete buttons revealed solely on `:hover`) | `MEDIUM` | Unreachable on touch screens (`hover: none`) and invisible during keyboard `Tab` scanning. | Paired with `:focus-within` AND explicit touch action trigger. |

---

## 5. Data-Viz, Accessibility & Humanizer Cross-Pillar Slop (`DV` / `HM`)

| ID | Tell | Default Severity | Why It Fails | Legitimate Exception (`OVERRIDE`) |
|---|---|---|---|---|
| `VS-07` | **Pure `#000000` Canvas with `#FFFFFF` Halation** | `HIGH` | Causes astigmatism halation blur and loses surface elevation hierarchy. | Explicit assistive AAA high-contrast theme (`PAL-20`). |
| `VS-08` | **Un-Scrimmed Text Over Raw Photography** | `HIGH` | Contrast collapses to `<1.5:1` over bright image areas. | Multi-stop gradient scrim verified `>=4.5:1`. |
| `DV-01` | **Truncated Non-Zero Bar Chart Baseline** | `HIGH` | Distorts visual bar-length ratios (`2%` delta appears `400%` taller). | Line or dot-plot where axis bounds are explicitly labeled. |
| `DV-02` | **Red-Green Only Status/Chart Encoding** | `HIGH` | Indistinguishable for ~8% of male users with Deuteranopia/Protanopia. | Paired with `+`/`-` signs, directional icons, text labels, or dash patterns. |
| `HM-01` | **Robotic AI Openers & Sycophantic Filler** (`Certainly! Let's delve...` / `Tentu saja! Mari kita selami...`) | `HIGH` | Signals unedited LLM prose and wastes reader attention. | None. |
| `HM-04` | **Vague or Blameful UI Microcopy** (`Click here` / `Klik di sini`, `Invalid input` / `Terjadi kesalahan`) | `HIGH` | Fails screen-reader link scanning and leaves users without a recovery path. | None — use verb+object CTAs and `What + Why + Next Action` errors. |
