# Mobile-First, Cross-Platform & Adaptive Layouts

Whether building responsive mobile web, React Native / Expo, Flutter, or native adaptive apps, mobile screens have fundamentally different ergonomics than desktop monitors: **thumb reach, portrait aspect ratios, virtual keyboards, variable network states, and sunlight contrast**.

---

## 1. Thumb-Zone & One-Handed Ergonomics

```text
┌──────────────────────────┐
│  HARD REACH (Top Corners)│  <- Status, non-frequent secondary actions, title
├──────────────────────────┤
│  NATURAL SCAN ZONE       │  <- Primary content, summary metrics, key cards
│  (Upper-Middle)          │
├──────────────────────────┤
│  EASY THUMB ARC          │  <- Primary CTAs, bottom navigation, search/filter
│  (Lower 40% above inset) │     triggers, swipeable sheet handles
└──────────────────────────┘
   [ Home Indicator Safe Area ]
```

- Place high-frequency navigation and primary completion actions in the **lower reachable zone** (sticky bottom bar or bottom tab bar padded by `safe-area-inset-bottom`), while keeping destructive actions (`Delete account`) out of accidental thumb-tap zones.
- Maintain **`>= 8px` clear gap** between adjacent `44pt`/`48dp` touch targets to prevent mis-taps while walking or one-handed holding.

---

## 2. Virtual Keyboard (IME) & Scroll Discipline

One of the most common mobile failures in AI-generated apps is the on-screen keyboard covering the focused input or `Submit` button:
- **Web:** Use `100dvh` (dynamic viewport height, **never** `100vh` which ignores mobile browser URL bars!) and ensure forms scroll smoothly (`scroll-margin-bottom: 96px` on inputs).
- **React Native / Expo:** Use `react-native-keyboard-controller` or platform-tuned `KeyboardAvoidingView` (`behavior="padding"` on iOS) + `keyboardShouldPersistTaps="handled"` on `ScrollView`/`FlatList` so tapping `Submit` while the keyboard is open works on the **first tap** instead of merely dismissing the keyboard!
- **Input Font Floor:** Keep web mobile `<input>`, `<select>`, `<textarea>` at **`font-size >= 16px` (`1rem`)** so iOS Safari never hijacks viewport zoom on focus.

---

## 3. Cross-Platform React Native / Expo Craft Rules

1. **Respect Native Navigation & Gestures:** Use `expo-router` / `@react-navigation/native-stack` (native UINavigationController / Fragment transitions) rather than JS-emulated stack animations.
2. **UI-Thread 60/120fps Motion:** Run gesture-driven animations on the native UI thread via `react-native-reanimated` (`useSharedValue`, `useAnimatedStyle`) + `react-native-gesture-handler`, never `Animated` without `useNativeDriver: true` or JS `onScroll` state updates every frame.
3. **Platform-Specific Polish (`Platform.select`):** Honor iOS system blur/haptics/sheets on iOS and Material ripple (`Pressable` `android_ripple`), back handler, and edge-to-edge bars on Android—avoid uncanny "lowest-common-denominator web-in-a-webview" styling.

---

## 4. Adaptive Breakpoint Upgrade Path (Phone -> Foldable -> Tablet)

Never simply stretch a `390px` phone column across an `834px` iPad or `768px` unfolded foldable:
- **`< 600px` (Compact):** Single pane; bottom navigation; full-width sheets.
- **`600px – 839px` (Medium / Unfolded Inner Display):** Side navigation rail; `2-column` bento/grid (`max-width` constrained forms centered or split `list | detail`); posture-aware hinge avoidance on foldables.
- **`>= 840px` (Expanded Tablet / Desktop):** Persistent `List + Detail` (`360px` master list + fluid detail canvas), side-by-side comparison panes, and popover menus anchored to buttons instead of full-width bottom sheets.
