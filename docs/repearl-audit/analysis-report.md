# REPEARL Comprehensive Reverse Engineering & Architecture Report

- **Case ID:** `RP-CASE-AB1AAAD7EC`
- **Engine Version:** `REPEARL v3.0.0`
- **Selected Workflow:** `repository-intelligence`
- **Generated At (UTC):** `2026-12-28T10:22:43Z`
- **Confidence Breakdown:** `{'CONFIRMED': 5, 'STRONGLY_INFERRED': 1, 'POSSIBLE': 0, 'UNKNOWN': 1}`

## 1. Target Artifact Inventory & Provenance
| Path | Target Kind | Format / Workflow | Size (Bytes) | SHA-256 / Tree Fingerprint |
|---|---|---|---:|---|
| `/home/antigravity/HimeEve` | `DIRECTORY_REPOSITORY` | `repository-intelligence` | 0 | `4e7a9bd0bd0ce25156d13ddd` |

## 2. Iterative 8-Pass Execution & Tooling Transparency
> **Active Pure-Python Fallback Notes:**
> - Full AST Java statement decompiler (`jadx`) is not installed; REPEARL v2.0 uses its built-in DEX pool & Dalvik `code_item` opcode disassembler (exact signatures, `invoke-*` method call-graphs, per-method `const-string*` URL/SQL xrefs, and MASVS sinks preserved; full Java control-flow loops summarized).
> - `apktool` is not installed; REPEARL v2.0 uses its built-in Android Binary XML (`AXML`), `resources.arsc` (`@0x7f...` ID resolver), and `.aab` Protobuf `XmlNode` decoders.
> - Headless native C/C++ decompiler (`Ghidra`/`Rizin`/`Radare2`) is not installed; native `.so`/ELF/PE/Mach-O analysis uses pure-Python section headers, mitigations (PIE/NX/Canary/RELRO/ASLR/DEP/CFG), imports/exports, and strings.

| Pass | Name | Status | Summary |
|---:|---|---|---|
| 1 | **Discovery & Anti-Trap Preflight** | `COMPLETED` | Classified 1 target(s) (['repository-intelligence']); verified Zip-Bomb/Slip/symlink guards and probed 10 available CLI tools. |
| 2 | **Structural, Manifest & Resource Table Mapping** | `COMPLETED` | Selected `repository-intelligence` workflow; decoded manifests (AXML/Protobuf/Plist/ASAR), `resources.arsc` tables, modules, and separated first-party vs generated vs third-party artifacts. |
| 3 | **Bytecode Call-Graph, Native Symbol & Dependency Extraction** | `COMPLETED` | Disassembled Dalvik `code_item` call-graphs, ELF/PE/Mach-O symbol tables, and repo dependencies (APK classes=0, Call edges=0, Repo deps=29). |
| 4 | **Deep UI, Logic, API, Persistence & MASVS Tracing** | `COMPLETED` | Traced UI screens/layouts/routes, per-method URL/SQL xrefs (secrets redacted), SQLite/ORM/KV schemas, and OWASP MASVS v2 defensive posture controls. |
| 5 | **Cross-Verification, Parity & Version Diffing** | `COMPLETED` | Cross-verified framework, JNI, ARSC, call-graph, and endpoint signals across static analyzers. |
| 6 | **Evidence Scoring, MASVS Audit & Schema Validation** | `COMPLETED` | Synthesized 7 findings and 1 MASVS v2 checks; schema_errors=0. |
| 7 | **Mermaid Diagrams, CycloneDX SBOM & Clean-Room Blueprint** | `COMPLETED` | Generated 6 Mermaid diagrams, 29-component CycloneDX SBOM, and Clean-Room Blueprint. |
| 8 | **Case Bundle, Markdown & Interactive HTML Packaging** | `COMPLETED` | Validated CaseBundle against `case-bundle.schema.json` and emitted JSON, SBOM, Markdown, and offline HTML explorer. |

## 3. Evidence-Backed Findings Ledger
| ID | Category | Confidence | Verification | Mode | Title & Primary Evidence |
|---|---|---|---|---|---|
| `FND-PROJ-0001` | `PROJECT` | **`CONFIRMED`** | `VERIFIED_DIRECT` | `STATIC` | **Repository Structure (168 First-Party, 1 Generated, 4665 Third-Party Files)** (`/home/antigravity/HimeEve`) — first_party=168, generated=1, third_party=4665; entrypoints=['.MainActivity'] |
| `FND-FWK-0002` | `FRAMEWORK` | **`CONFIRMED`** | `CROSS_CHECKED` | `STATIC` | **Source Framework Stack: Native Android** (`/home/antigravity/HimeEve`) — AndroidManifest.xml + JVM sources |
| `FND-UI-0003` | `UI_UX` | **`CONFIRMED`** | `VERIFIED_DIRECT` | `STATIC` | **UI/UX Screen & Navigation Inventory (19 Screens, 9 Routes)** (`app/src/main/java/com/himeeve/app/MainActivity.kt`) — screens=['MainActivity', 'TvMainActivity', 'CollectionDetailScreen', 'DetailsScreen', 'DownloadsScreen', 'FavoritesScreen', 'LoginScreen', ' |
| `FND-LOG-0004` | `BUSINESS_LOGIC` | **`CONFIRMED`** | `VERIFIED_DIRECT` | `STATIC` | **State Management & Background Execution Architecture** (`/home/antigravity/HimeEve`) — state={'React Redux/Zustand/TanStack': 1, 'Kotlin StateFlow/ViewModel': 1}; workers=['HimeEveDownloadService'] |
| `FND-DB-0005` | `DATABASE` | **`CONFIRMED`** | `VERIFIED_DIRECT` | `STATIC` | **Persistence & Data Layer (0 Tables/Entities, 14 Key-Value Stores)** (`app/src/androidTest/java/com/himeeve/app/CustomCollectionManagerTest.kt`) — kv=SharedPreferences (app/src/androidTest/java/com/himeeve/app/CustomCollectionManagerTest.kt); kv=SharedPreferences (app/src/main/java/com/ |
| `FND-DEP-0006` | `DEPENDENCY_BUILD` | **`STRONGLY_INFERRED`** | `CROSS_CHECKED` | `STATIC` | **Dependency & Build Graph (29 Declared, 23 Unused Candidates, 0 Conflicts)** (`/home/antigravity/HimeEve`) — sdk_configs={'app/build.gradle.kts': {'minSdk': '26', 'targetSdk': '36', 'namespace': 'com.himeeve.app', 'applicationId': 'com.himeeve.app'} |
| `FND-RUN-0007` | `RUNTIME` | **`UNKNOWN`** | `UNVERIFIED` | `STATIC` | **Dynamic Runtime Execution State Not Observed (Static-Only Gate)** (`STATIC_GATE`) — execution_gate=STATIC_ONLY_NO_TARGET_CODE_EXECUTED |

### Detailed Finding Records & Limitations
#### `FND-PROJ-0001` — Repository Structure (168 First-Party, 1 Generated, 4665 Third-Party Files)
- **Confidence / Verification:** `CONFIRMED` / `VERIFIED_DIRECT` (`STATIC`)
- **Location & Method:** `/home/antigravity/HimeEve`  via `multi_language_structural_walker`
- **Description:** Separated first-party source from generated/vendor trees across modules [':app', 'app', 'e2e', 'root']. Language LOC distribution: {'Kotlin': 18145, 'TypeScript': 73}.
- **Evidence:** `first_party=168, generated=1, third_party=4665; entrypoints=['.MainActivity']`
- **Limitations:** None; verified directly from primary artifact bytes/AST.

#### `FND-FWK-0002` — Source Framework Stack: Native Android
- **Confidence / Verification:** `CONFIRMED` / `CROSS_CHECKED` (`STATIC`)
- **Location & Method:** `/home/antigravity/HimeEve`  via `manifest_and_ast_entrypoint_detector`
- **Description:** Confirmed `Native Android` framework from source build manifests and entrypoint symbols.
- **Evidence:** `AndroidManifest.xml + JVM sources`
- **Limitations:** None; verified directly from primary artifact bytes/AST.

#### `FND-UI-0003` — UI/UX Screen & Navigation Inventory (19 Screens, 9 Routes)
- **Confidence / Verification:** `CONFIRMED` / `VERIFIED_DIRECT` (`STATIC`)
- **Location & Method:** `app/src/main/java/com/himeeve/app/MainActivity.kt`  via `ui_component_and_router_extractor`
- **Description:** Reconstructed screen hierarchy, navigation routes, design tokens, and UI state coverage (states=['empty_state', 'loading_state', 'error_state']).
- **Evidence:** `screens=['MainActivity', 'TvMainActivity', 'CollectionDetailScreen', 'DetailsScreen', 'DownloadsScreen', 'FavoritesScreen', 'LoginScreen', 'PlayerScreen']; routes=['Splash', 'Banner Screen', 'Home screen', 'Search screen', 'Watchlist screen', 'Downloads screen']`
- **Limitations:** None; verified directly from primary artifact bytes/AST.

#### `FND-LOG-0004` — State Management & Background Execution Architecture
- **Confidence / Verification:** `CONFIRMED` / `VERIFIED_DIRECT` (`STATIC`)
- **Location & Method:** `/home/antigravity/HimeEve`  via `state_flow_and_worker_pattern_analyzer`
- **Description:** Detected state architectures `{'React Redux/Zustand/TanStack': 1, 'Kotlin StateFlow/ViewModel': 1}` and 1 background worker/service component(s).
- **Evidence:** `state={'React Redux/Zustand/TanStack': 1, 'Kotlin StateFlow/ViewModel': 1}; workers=['HimeEveDownloadService']`
- **Limitations:** None; verified directly from primary artifact bytes/AST.

#### `FND-DB-0005` — Persistence & Data Layer (0 Tables/Entities, 14 Key-Value Stores)
- **Confidence / Verification:** `CONFIRMED` / `VERIFIED_DIRECT` (`STATIC`)
- **Location & Method:** `app/src/androidTest/java/com/himeeve/app/CustomCollectionManagerTest.kt`  via `orm_ddl_and_sqlite_schema_extractor`
- **Description:** Recovered relational/ORM schemas and local preference/secure-storage mechanisms.
- **Evidence:** `kv=SharedPreferences (app/src/androidTest/java/com/himeeve/app/CustomCollectionManagerTest.kt); kv=SharedPreferences (app/src/main/java/com/himeeve/app/downloads/HimeEveDownloadManager.kt); kv=SharedPreferences (app/src/main/java/com/himeeve/app/navigation/BannerScreen.kt); kv=SharedPreferences (app/src/main/java/com/himeeve/app/navigation/PlayerScreen.kt)`
- **Limitations:** None; verified directly from primary artifact bytes/AST.

#### `FND-DEP-0006` — Dependency & Build Graph (29 Declared, 23 Unused Candidates, 0 Conflicts)
- **Confidence / Verification:** `STRONGLY_INFERRED` / `CROSS_CHECKED` (`STATIC`)
- **Location & Method:** `/home/antigravity/HimeEve`  via `build_manifest_and_import_crossref`
- **Description:** Audited build manifests across ecosystems, identifying SDK targets, multi-module version skew, and unreferenced direct dependencies.
- **Evidence:** `sdk_configs={'app/build.gradle.kts': {'minSdk': '26', 'targetSdk': '36', 'namespace': 'com.himeeve.app', 'applicationId': 'com.himeeve.app'}}; unused_candidates=['androidx.compose.material:material-icons-extended (app/build.gradle.kts)', 'com.squareup.retrofit2:converter-gson (app/build.gradle.kts)', 'io.coil-kt:coil-compose (app/build.gradle.kts)', 'androidx.lifecycle:lifecycle-viewmodel-compose (app/build.gradle.kts)', 'androidx.navigation:navigation-compose (app/build.gradle.kts)']; conflicts=[]`
- **Limitations:** Dependencies loaded via reflection, annotation processors, or DI runtime plugins may appear unreferenced statically.

#### `FND-RUN-0007` — Dynamic Runtime Execution State Not Observed (Static-Only Gate)
- **Confidence / Verification:** `UNKNOWN` / `UNVERIFIED` (`STATIC`)
- **Location & Method:** `STATIC_GATE`  via `static_runtime_boundary_guard`
- **Description:** All findings in this case bundle were derived strictly via non-executing static analysis. Server-driven feature flags, dynamic code loading, and live memory states remain unexecuted.
- **Evidence:** `execution_gate=STATIC_ONLY_NO_TARGET_CODE_EXECUTED`
- **Limitations:** Supply authorized logcat/perfetto/OpenTelemetry traces via `--runtime-log` when runtime corroboration is required.

## 4C. Defensive Security Posture (OWASP MASVS v2)
| Control | Status | Title | Evidence | Defensive Remediation |
|---|---|---|---|---|
| `MASVS-STORAGE-1` | **`WARN`** | Plaintext SharedPreferences Usage in Source | `files=['app/src/androidTest/java/com/himeeve/app/CustomCollectionManagerTest.kt', 'app/src/main/java` | Ensure authentication tokens and PII use EncryptedSharedPreferences / Keystore-wrapped DataStore rather than plaintext X |

## 4D. Software Bill of Materials (`sbom.cdx.json`)
- **Format:** `CycloneDX 1.5` | **Total Components:** `29`
- **Sample PURLs:** `['pkg:maven/androidx.compose.material/material-icons-extended', 'pkg:maven/androidx.compose.foundation/foundation', 'pkg:maven/androidx.compose.animation/animation', 'pkg:maven/com.squareup.retrofit2/retrofit@2.9.0', 'pkg:maven/com.squareup.retrofit2/converter-gson@2.9.0', 'pkg:maven/io.coil-kt/coil-compose@2.4.0', 'pkg:maven/androidx.lifecycle/lifecycle-viewmodel-compose@2.7.0', 'pkg:maven/androidx.navigation/navigation-compose@2.7.7', 'pkg:maven/com.squareup.okhttp3/okhttp@4.12.0', 'pkg:maven/androidx.media3/media3-exoplayer@1.4.1']`

## 5. Reconstructed Architecture Diagrams (Mermaid)
### System Architecture
```mermaid
flowchart TD
  subgraph Entry["Entrypoints & Presentation"]
    E0[".MainActivity"]
  end
  subgraph Logic["Domain, State & Native Layer"]
    CORE["Native Android"]
  end
  subgraph Data["Network & Persistence Layer"]
    API["HTTP / API Transport"]
    DB["Local Persistence (SQLite / ORM / KV)"]
  end
  E0 --> CORE
  CORE --> API
  CORE --> DB
```

### Module Dependencies
```mermaid
flowchart LR
  com_himeeve_app["com.himeeve.app"] --> com_himeeve_app_models["com.himeeve.app.models"]
  com_himeeve_app["com.himeeve.app"] --> com_himeeve_app_utils["com.himeeve.app.utils"]
  com_himeeve_app["com.himeeve.app"] --> org_junit_Assert["org.junit.Assert"]
  com_himeeve_app["com.himeeve.app"] --> org_junit["org.junit"]
  com_himeeve_app["com.himeeve.app"] --> org_junit_runner["org.junit.runner"]
  com_himeeve_app["com.himeeve.app"] --> com_himeeve_app_tv["com.himeeve.app.tv"]
  com_himeeve_app_auth["com.himeeve.app.auth"] --> com_google_firebase["com.google.firebase"]
  com_himeeve_app_auth["com.himeeve.app.auth"] --> com_google_firebase_auth["com.google.firebase.auth"]
```

### Navigation Flow
```mermaid
flowchart LR
  LAUNCH(("Launch"))
  S0["MainActivity"]
  LAUNCH --> S0
  S1["TvMainActivity"]
  S0 --> S1
  S2["CollectionDetailScreen"]
  S0 --> S2
  S3["DetailsScreen"]
  S0 --> S3
  S4["DownloadsScreen"]
  S0 --> S4
  S5["FavoritesScreen"]
  S0 --> S5
  S6["LoginScreen"]
  S0 --> S6
  S7["PlayerScreen"]
  S0 --> S7
  S8["ProfileScreen"]
  S0 --> S8
  S9["SearchScreen"]
  S0 --> S9
  S10["route:Splash"]
  S0 --> S10
  S11["route:Banner Screen"]
  S0 --> S11
  S12["route:Home screen"]
  S0 --> S12
  S13["route:Search screen"]
  S0 --> S13
  S14["route:Watchlist screen"]
  S0 --> S14
  S15["route:Downloads screen"]
  S0 --> S15
  S16["route:Profile screen"]
  S0 --> S16
  S17["route:Login screen"]
  S0 --> S17
```

### Api Data Flow
```mermaid
sequenceDiagram
  participant UI as Presentation / Entry
  participant VM as State / Domain Service
  participant NET as API / Network Client
  participant STORE as Local DB / Cache
  UI->>VM: Trigger User / System Action
  VM->>STORE: Read / Persist Entity State
  VM-->>UI: Emit Updated ViewState
```

### State Flow
```mermaid
stateDiagram-v2
  [*] --> Idle
  Idle --> Loading : dispatchAction
  Loading --> ContentReady : dataResolved
  Loading --> EmptyState : zeroRecords
  Loading --> ErrorState : transportOrValidationError
  ErrorState --> Loading : retry
```

### Database Erd
```mermaid
erDiagram
  NO_RELATIONAL_SCHEMA_DETECTED {
    string status
  }
```

## 6. Clean-Room Reconstruction Blueprint
- **Detected Primary Stack:** `Native Android`
- **Recommended State Management:** `Unidirectional Data Flow (ViewModel + Kotlin Coroutines StateFlow)`
- **Recommended Dependencies:** `androidx.compose.material3, androidx.navigation:navigation-compose, com.squareup.retrofit2:retrofit, androidx.room:room-ktx, androidx.datastore:datastore-preferences`

### Clean-Room Guardrails
- Reimplement strictly from behavioral contracts, schemas, and architectural interfaces documented in this blueprint.
- Do NOT copy decompiled bytecode, proprietary visual assets, signing certificates, or commercial SDK blobs.
- Enforce TLS-only transport, parameterized SQL queries, and explicit caller authorization on all exported entrypoints.

### Clean-Room Implementation Sequence
- 1. Initialize clean-room project skeleton, build manifest, and lint/typecheck gates.
- 2. Implement domain models, database schema migrations, and encrypted local storage adapters.
- 3. Implement typed network client with environment-configured base URLs and TLS enforcement.
- 4. Implement unidirectional state holders / domain services and unit test suites.
- 5. Build presentation screens, navigation graph, and end-to-end integration tests.

## 7. Explicit Analysis Limitations & Unverified Boundaries
- Full AST Java statement decompiler (`jadx`) is not installed; REPEARL v2.0 uses its built-in DEX pool & Dalvik `code_item` opcode disassembler (exact signatures, `invoke-*` method call-graphs, per-method `const-string*` URL/SQL xrefs, and MASVS sinks preserved; full Java control-flow loops summarized).
- `apktool` is not installed; REPEARL v2.0 uses its built-in Android Binary XML (`AXML`), `resources.arsc` (`@0x7f...` ID resolver), and `.aab` Protobuf `XmlNode` decoders.
- Headless native C/C++ decompiler (`Ghidra`/`Rizin`/`Radare2`) is not installed; native `.so`/ELF/PE/Mach-O analysis uses pure-Python section headers, mitigations (PIE/NX/Canary/RELRO/ASLR/DEP/CFG), imports/exports, and strings.
- FND-RUN-0007: Supply authorized logcat/perfetto/OpenTelemetry traces via `--runtime-log` when runtime corroboration is required.
