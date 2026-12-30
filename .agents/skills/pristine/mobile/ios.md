# Native iOS Design & SwiftUI Engineering (Apple Human Interface Guidelines)

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` when building native iOS / iPadOS SwiftUI or UIKit interfaces  
**Related:** [adaptive-layouts.md](adaptive-layouts.md), [android.md](android.md)

---

## 1. Fundamental: Apple HIG Structural Idioms

1. **`[MUST]` System Navigation & Large-Title Collapse:** Use `NavigationStack` (iPhone) or `NavigationSplitView` (iPad/Mac adaptive) with `.navigationTitle("Invoices")`—collapsing smoothly from Large Title (`34pt bold`) into inline `17pt semibold` chrome on scroll. Never build custom fake HTML-style top bars or Android-style `FloatingActionButton` circles in the bottom-right of a `TabView`!
2. **`[MUST]` `44x44pt` Hit Regions:** Apply `.contentShape(Rectangle())` and `.frame(minWidth: 44, minHeight: 44)` on custom toolbar or row icon buttons.
3. **`[MUST]` Semantic System Colors & Materials:** Use `Color(.systemBackground)`, `Color(.secondarySystemGroupedBackground)`, `.primary`, `.secondary`, and `.regularMaterial` / `.thinMaterial` so Light, Dark, and **Increase Contrast** accessibility settings adapt automatically.

---

## 2. Intermediate: Sheets, Detents, Search & Haptics

- **Bottom Sheets (`.sheet` + `.presentationDetents`):** Present contextual filters or inspectors with `.presentationDetents([.medium, .large])` and `.presentationDragIndicator(.visible)`. Always include an explicit `Done` or `Cancel` toolbar button in addition to swipe-to-dismiss for Switch Control & VoiceOver users!
- **Native Search Placement:** Attach `.searchable(text: $query, prompt: "Search customer or ID")` to the `NavigationStack` so iOS places search naturally in the collapsible navigation header / bottom reachability zone.
- **Restrained Haptics (`.sensoryFeedback` iOS 17+):** Pair `.sensoryFeedback(.success, trigger: paymentSettled)` or `.impact(weight: .light)` on physical milestones—never fire haptics on routine scrolling or tab switches!

---

## 3. Advanced: Dynamic Type (`AX1–AX5`) Reflow Without Truncation

Users with low vision enable Accessibility Larger Text sizes up to ~`310%`. Fixed horizontal rows (`HStack` with label on left + long value on right) crush both strings into `"Paym…"` / `"$1,2…"`:

```swift
struct AdaptiveKeyValueRow: View {
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    let label: String
    let value: String

    var body: some View {
        let layout = dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 4))
            : AnyLayout(HStackLayout(alignment: .firstTextBaseline, spacing: 12))

        layout {
            Text(label)
                .foregroundStyle(.secondary)
            if !dynamicTypeSize.isAccessibilitySize {
                Spacer(minLength: 8)
            }
            Text(value)
                .monospacedDigit()
                .fontWeight(.semibold)
        }
        .accessibilityElement(children: .combine)
    }
}
```
Notice `.monospacedDigit()` (SwiftUI's native equivalent of `tabular-nums`) and `AnyLayout` switching cleanly from horizontal `HStack` to vertical `VStack` as soon as `dynamicTypeSize.isAccessibilitySize` activates!
