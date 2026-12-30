# PRISTINE Mobile & Cross-Viewport Systems — Index

**Purpose:** Deliver native-grade Android Material 3, iOS Human Interface Guidelines (HIG), adaptive foldables/tablets, and touch-accurate mobile web/PWA interfaces.

---

## Module Selection Matrix

| Module | Difficulty | Load When Task Involves... | Key Invariants |
|---|---|---|---|
| [adaptive-layouts.md](adaptive-layouts.md) | `Fundamental -> Advanced` | Responsive web (`320px–1440px`), foldables, bottom bar vs nav rail transitions | `0px` horizontal overflow, `100dvh`, safe-area insets, thumb-zone ergonomics |
| [android.md](android.md) | `Fundamental -> Expert` | Jetpack Compose, Material 3 Dynamic Color, Android XML/Kotlin | `48x48dp` targets, `enableEdgeToEdge()`, `WindowWidthSizeClass`, `rememberSaveable`, `PredictiveBackHandler` |
| [ios.md](ios.md) | `Fundamental -> Expert` | SwiftUI, UIKit, iOS 18 HIG, Dynamic Type | `44x44pt` targets, semantic `Color(.systemBackground)`, `ViewThatFits` for `AX1–AX5`, `SensoryFeedback` |
| [pwa-offline-and-mobile-web.md](pwa-offline-and-mobile-web.md) | `Intermediate -> Expert` | Installable PWAs, flaky mobile networks, optimistic sync queues | Honest staleness badges, `16px` mobile inputs (no iOS zoom), conflict recovery UI |

## Cross-Framework Native Companion
- React Native & Expo (`New Architecture`): [../frameworks/react-native-and-expo.md](../frameworks/react-native-and-expo.md)
- Touch & WebView Quirks Troubleshooting: [../troubleshooting/mobile-touch-and-webview-quirks.md](../troubleshooting/mobile-touch-and-webview-quirks.md)
