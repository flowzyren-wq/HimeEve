# Native Android Design & Jetpack Compose Engineering (Material 3 Expressive)

**Difficulty:** Fundamental -> Expert  
**Default Modality:** `[MUST]` when building native Android / Kotlin Jetpack Compose screens  
**Related:** [adaptive-layouts.md](adaptive-layouts.md), [ios.md](ios.md), [../frameworks/react-native-and-expo.md](../frameworks/react-native-and-expo.md)

---

## 1. Fundamental: Platform Authenticity (`Zero Web Chrome on Android`)

Never port HTML website headers, multi-column footer sitemaps, or custom `< Back` text links into an Android screen:
1. **`[MUST]` Edge-to-Edge `enableEdgeToEdge()` & `WindowInsets`:** Call `enableEdgeToEdge()` in `ComponentActivity.onCreate`. Use Material 3 `Scaffold` `innerPadding` on `LazyColumn(contentPadding = innerPadding)` so scrollable lists draw cleanly behind the translucent gesture navigation bar while keeping the final list item fully above the inset!
2. **`[MUST]` `48x48dp` Touch Target Floor:** Material 3 `IconButton`, `Checkbox`, and `FilterChip` enforce `minimumInteractiveComponentSize()` (`48.dp`) automatically—never strip padding on custom `.clickable {}` boxes below `48.dp x 48.dp`.
3. **`[MUST]` Predictive Back Gesture:** Support Android 14+ predictive back animations via `BackHandler` / Navigation Compose rather than overriding legacy `onBackPressed()`.

---

## 2. Intermediate: Material 3 Color Roles & Tonal Elevation

Material 3 replaces heavy dark-mode drop shadows with **tonal surface containers** ordered from lowest to highest emphasis:
- `MaterialTheme.colorScheme.surfaceContainerLowest` -> recessed wells
- `surface` -> base screen background
- `surfaceContainerLow` -> subtle grouped cards
- `surfaceContainer` -> standard navigation bar / card
- `surfaceContainerHigh` -> dialogs, floating sheets
- `surfaceContainerHighest` -> text field fills, switches

Always pair every surface or accent role with its exact `on*` token (`primary` + `onPrimary`, `errorContainer` + `onErrorContainer`)—never pair `primary` text directly over `primaryContainer` without checking contrast!

---

## 3. Advanced: Adaptive Navigation (`NavigationSuiteScaffold`) & IME Insets

```kotlin
@Composable
fun LedgerAdaptiveScreen(
    uiState: LedgerUiState,
    onDestinationSelect: (Dest) -> Unit,
    onQueryChange: (String) -> Unit,
) {
    // Automatically switches Bottom NavigationBar (Compact phone) ->
    // NavigationRail (Medium foldable/tablet portrait) -> PermanentDrawer (Expanded)
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            Dest.entries.forEach { dest ->
                item(
                    selected = uiState.currentDest == dest,
                    onClick = { onDestinationSelect(dest) },
                    icon = { Icon(dest.icon, contentDescription = null) },
                    label = { Text(dest.label) }
                )
            }
        }
    ) {
        Scaffold(
            modifier = Modifier.imePadding(),
            topBar = {
                TopAppBar(title = { Text("Settlements") })
            }
        ) { innerPadding ->
            LazyColumn(
                contentPadding = innerPadding,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
            ) {
                items(items = uiState.rows, key = { it.id }) { row ->
                    SettlementCard(row = row)
                }
            }
        }
    }
}
```

---

## 4. Expert: TalkBack Semantics & Recomposition Performance

- **Merge Compound Row Semantics (`mergeDescendants = true`):** On a settings row containing Title + Subtitle + trailing `Switch`, merge semantics and attach `Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = ...)` to the **entire row** so TalkBack reads *"Biometric unlock, Require fingerprint on launch, Switch, On"* as one `48dp+` target rather than 3 disconnected swipes!
- **Stable Keys & `@Immutable` Models:** Always pass `key = { it.id }` and `contentType` to `LazyColumn` `items(...)` so inserting a top item doesn't recompose every visible card.
