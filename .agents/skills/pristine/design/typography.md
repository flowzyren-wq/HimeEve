# Typography Intelligence System

Typography carries `70–80%` of an interface's perceived craft. Poor AI interfaces fail through flat scale ratios, default font monotony, wide unreadable line lengths, and jittering proportional numbers.

---

## 1. Intentional Font Selection & Pairing Matrix

Never load more than **2 font families** (`3` maximum when a dedicated monospace face is required for code, timestamps, or financial metrics).

| Product Context | Display / Heading Voice | Body / UI Face | Data / Monospace Face | Why It Works |
|---|---|---|---|---|
| **Precision SaaS / DevTools (`Operate`)** | Same as UI face (weight `600`, tight `-0.025em` tracking) or `Plus Jakarta Sans` / `Space Grotesk` | `Inter` (with `cv02, cv03, cv04, cv11` OpenType features enabled) or `IBM Plex Sans` / `DM Sans` | `JetBrains Mono` or `IBM Plex Mono` | OpenType stylistic sets transform standard grotesques into crisp technical UI type without novelty distraction. |
| **Editorial / Research / Legal (`Read`)** | `Newsreader`, `Source Serif 4`, `Fraunces` (optical size `opsz` auto), or `Instrument Serif` | `Source Sans 3`, `Public Sans`, or `Work Sans` | `IBM Plex Mono` | High-contrast optical serifs establish authority while humanist sans keeps dense UI controls legible. |
| **Swiss / Industrial / Hardware (`Persuade`)** | `Archivo`, `Syne`, or `Space Grotesk` | `IBM Plex Sans` or `Host Grotesk` | `Space Mono` or `IBM Plex Mono` | Architectural geometry reinforces physical engineering precision. |
| **Warm Consumer / Hospitality / Craft** | `Fraunces`, `Cormorant Garamond`, or `Bricolage Grotesque` | `Plus Jakarta Sans` or `DM Sans` | `DM Mono` | Humanist warmth without sacrificing mobile readability. |
| **Offline / Zero-Network / Sandboxed Preview** | System Editorial (`Iowan Old Style`, `Palatino`, `Georgia`, serif) or System Geometric (`ui-sans-serif`, `-apple-system`, `BlinkMacSystemFont`, `Segoe UI`, `Roboto`) | System UI Sans | `ui-monospace`, `SFMono-Regular`, `Menlo`, `Consolas`, monospace | **Critical Sandbox Rule:** When external font CDNs are blocked (e.g., offline iframes), tune tracking, weight, and OpenType features on native system stacks so fallback rendering remains crisp. |

---

## 2. Modular Scale & Optical Spacing Rules

Select the scale ratio from the **Surface Mode**:
- **`Operate` (Dashboards, Settings, Apps):** Compact ratio **`1.15–1.25`** (`12px` caption, `13–14px` dense UI, `16px` input/body, `18px` card title, `22–24px` page title).
- **`Read` (Docs, Articles):** Balanced ratio **`1.25–1.333`** (`14px` meta, `16–18px` body, `22px` H3, `28px` H2, `36–42px` H1).
- **`Persuade` / `Experience` (Marketing, Editorial, Media):** Expressive fluid scale **`1.333–1.500`** using `clamp()`:
  ```css
  --text-display: clamp(2.25rem, 1.5rem + 3.2vw, 4.25rem); /* 36px -> 68px */
  --text-h2:      clamp(1.625rem, 1.25rem + 1.5vw, 2.5rem); /* 26px -> 40px */
  --text-body:    1rem; /* 16px floor */
  ```

### Tracking (Letter-Spacing) & Leading (Line-Height) Law
As font size **increases**, both line-height and letter-spacing must **tighten**:

| Role | Size Range | Line-Height | Letter-Spacing | Weight |
|---|---|---|---|---|
| **Display / Hero H1** | `40px – 72px` | `1.04 – 1.12` | `-0.03em` to `-0.04em` | `600 – 700` (`400–500` for high-contrast serifs) |
| **Section H2 / Page Title** | `24px – 36px` | `1.15 – 1.24` | `-0.02em` to `-0.025em` | `600` |
| **Subheading H3 / Card Title** | `17px – 21px` | `1.28 – 1.35` | `-0.01em` | `600` |
| **Body Copy** | `15px – 18px` | `1.50 – 1.65` | `0em` | `400` |
| **Compact UI Control / Table Cell** | `13px – 14px` | `1.35 – 1.45` | `0em` to `+0.005em` | `400 – 500` |
| **Micro Label / Kbd / Index** | `11px – 12px` | `1.25 – 1.35` | `+0.04em` to `+0.06em` (only if uppercase) | `500 – 600` |

---

## 3. Mandatory Typographic Hygiene

1. **Line Length (Measure):** Constrain continuous reading blocks to `60–68ch` (`max-width: 65ch`). Never let paragraphs span `1200px` wide.
2. **Numeric Stability:** Apply `font-variant-numeric: tabular-nums lining-nums;` to every price, counter, timer, percentage, KPI card, and numeric table column so digits align vertically and never jitter during live updates.
3. **Orphan Prevention:** Apply `text-wrap: balance;` on headings (`h1, h2, h3`) and `text-wrap: pretty;` on body paragraphs.
4. **Weight Restraint:** Use `2–3` weights maximum (`400`, `500`, `600` or `400`, `600`, `700`). Avoid ultralight (`100–200`) on body or small text—it fails anti-aliasing and contrast on non-Retina monitors.
5. **Multilingual & RTL Readiness:**
   - Include clean CJK/Arabic/Devanagari system fallbacks when international content may appear.
   - Never apply negative `letter-spacing` or `text-transform: uppercase` to Arabic, Hebrew (`dir="rtl"`), or CJK scripts—increase `line-height` by `+0.1` for CJK/Arabic legibility.
   - Use CSS logical properties (`text-align: start`, `padding-inline-start`) so RTL layouts mirror cleanly.
