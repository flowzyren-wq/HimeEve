# React Native & Expo Native Mobile Engineering Blueprint

**Difficulty:** Intermediate -> Expert  
**Default Modality:** `[MUST]` when building React Native / Expo apps  
**Related:** [../mobile/adaptive-layouts.md](../mobile/adaptive-layouts.md), [../mobile/android.md](../mobile/android.md), [../mobile/ios.md](../mobile/ios.md)

---

## 1. Fundamental: Native Mobile Is Not HTML in Disguise

AI agents frequently port web habits into React Native that immediately feel broken on physical devices:
1. **`[MUST]` Safe Areas & Edge-to-Edge Insets:** Never hardcode `paddingTop: 44`. Wrap app root in `<SafeAreaProvider>` and apply `useSafeAreaInsets()` on scroll containers (`contentContainerStyle={{ paddingBottom: insets.bottom + 24 }}`) so content scrolls *under* translucent bars without clipping the final button behind the home indicator.
2. **`[MUST]` Touch Target & HitSlop Floor:** Interactive icons `< 44x44pt` (`48x48dp` Android) must declare `hitSlop={{ top: 10, bottom: 10, left: 10, right: 10 }}` on `<Pressable>`.
3. **`[MUST]` Platform-Native Press Feedback:**
   - **Android:** `android_ripple={{ color: 'rgba(15, 23, 42, 0.12)', borderless: false }}`
   - **iOS:** Subtle opacity/scale feedback (`style={({ pressed }) => [styles.btn, pressed && { opacity: 0.82, transform: [{ scale: 0.985 }] }]}`).

---

## 2. Intermediate: Virtualized Lists, Keyboard Avoidance & Font Scaling

- **Lists (`>= 30` items):** Never map `.map()` inside `<ScrollView>` for dynamic feeds—use `<FlashList estimatedItemSize={72}>` or `<FlatList>` with stable `keyExtractor={(item) => item.id}` to prevent memory spikes and dropped frames.
- **IME Virtual Keyboard Avoidance:** Forms inside modals or bottom sheets get covered by the soft keyboard unless wrapped in `<KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : 'height'}>` (or `KeyboardAwareScrollView` from `react-native-keyboard-controller`), with `returnKeyType="next"` advancing focus cleanly between `<TextInput>` fields and `keyboardShouldPersistTaps="handled"` so tapping *Submit* works on the first tap without dismissing the keyboard first!
- **Dynamic Type Resilience:** Users with accessibility font scaling (`200%`) break fixed `height: 48` rows. Always use `minHeight: 48` instead of fixed `height`, allow `flexWrap: 'wrap'`, and cap strictly constrained navigation badges with `maxFontSizeMultiplier={1.35}`.

---

## 3. Advanced: 60/120fps UI-Thread Animations (`Reanimated 3`)

Never drive gesture-linked sheet drags or scroll headers via React `useState` on `onScroll`—crossing the JS bridge on every frame drops 120Hz ProMotion displays to 30fps jitter:
- Use `useSharedValue`, `useAnimatedScrollHandler`, and `useAnimatedStyle` worklets running directly on the native UI thread, animating strictly `transform` and `opacity`.
- Query `useReducedMotion()` from `react-native-reanimated` to skip spring/translation choreography when OS Reduce Motion is active.
