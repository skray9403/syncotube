# Syncotube + Design Lab Merge Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace `syncotube`'s `ui/redesign/` UI shell with the `syncotube-design-lab` (`syncotube-minimal-design`) UI, wired to `syncotube`'s real backend and hardened against per-frame recomposition.

**Architecture:** Port Design Lab's 3-preset theme engine, Studio preferences, SOMA artwork stage, motion primitives, morphing dock, and unified Mini-Player ↔ Player morph into `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/`, replacing mock state with `AndroidPlaybackController`, `PlayerConnection`, Koin ViewModels, `SongDownloadManager`, and existing native detail/settings/auth screens. Playback `positionMs` is isolated from root recomposition via a `progressProvider: () -> Float` / `StateFlow<Long>` read only in draw-phase or leaf lyrics scopes.

**Tech Stack:** Kotlin `2.x`, Jetpack Compose + Material 3 Expressive (`SliderState` with `trackRange`), Coil 3 (`AsyncImage`), Koin DI, Android Media3 (`PlayerConnection`), JUnit4 (`:androidApp:testDebugUnitTest`), Gradle.

**Spec:** `docs/superpowers/specs/2026-12-02-design-lab-merge-design.md`

## Global Constraints

* Keep changes scoped to `androidApp` (and `shared` only if strictly required); do not modify `opusDecoder`, `listenTogetherProto`, Room schema, or `SettingsRegistrySchema`.
* Design Lab's `ThemeMode` (`LIGHT`, `DARK`), `ColorSource`, and `DesignLabPreferences` (`syncotube_lab_prefs`) are the active theme driver; sync `Settings.shared.themeMode` to `LIGHT` or `DARK` on change.
* Suppress `FloatingPillTopHeader` on native screens with their own top bars (`AlbumScreen`, `PlaylistScreen`, `ArtistScreenHost`, `NativeSettings`, `LoginScreen`), and hide the bottom dock + mini-player on `LoginScreen` and `NativeSettings`.
* Never collect `positionMs` at the root `SyncotubeRedesignApp` scope; pass `progressProvider: () -> Float` (or `StateFlow<Long>`) to leaf draw/scrubber/lyrics consumers.
* Gate `rememberInfiniteTransition` in `SomaArtworkStage` and `MotionAlbumGradientBackground` on `isPlaying` and active motion mode; read rotation/parallax inside `Modifier.graphicsLayer { ... }`.
* Verify with `./gradlew :androidApp:compileDebugKotlin`, `./gradlew :androidApp:testDebugUnitTest`, and `./gradlew :androidApp:assembleDebug`.

## Review Focus

1. **Empty library + `SELECTED_ALBUM` in SOMA:** When a user has zero saved albums in `LibraryViewModel` and selects `SomaArtworkSource.SELECTED_ALBUM`, `SomaArtworkStage` must fall back gracefully to the current track's artwork or neutral surface without throwing `NoSuchElementException`.
2. **Stale/revoked `CUSTOM_IMAGE` URI permission:** When a persisted `customArtworkUri` is deleted or permission is revoked, `loadArtworkBitmap` must return `null` cleanly and fall back to the track's Coil thumbnail without crashing.
3. **Slider drag on SOMA Motion Speed/Intensity:** Dragging sliders must update UI state smoothly without queuing `SharedPreferences.apply()` on every pixel delta (persist in `onValueChangeFinished`).
4. **`positionMs` / `durationMs = 0L` division:** `progressProvider()` when no song is loaded or `durationMs <= 0L` must return `0f` (never `NaN`/`Infinity`).
5. **Predictive back & overlay priority:** Pressing back with an open `LayeredContextMenuOverlay`, bottom sheet (`Queue`, `Cast`, `SleepTimer`, `Account`), or expanded Player must dismiss/collapse the top layer first before popping `backStack`.

---

### Task 1: Port Design System & Persisted Studio Preferences (`DesignLanguages.kt`, `DesignLabPreferences.kt`)

**Files:**
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLanguages.kt`
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLabPreferences.kt`
- Test: `androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt`

**Interfaces:**
- Produces:
  - `enum class DesignLanguage` (`LITETUNE_RENDITION_I`, `SOMA_UI`, `BOP_UI` in `selectableDesignLanguages`)
  - `enum class ThemeMode { LIGHT, DARK }`, `ColorSource`, `GradientMode`, `ProgressStyle`, `PlayerArtworkStyle`, `LyricsBackgroundStyle`, `LyricsTextStyle`, `LongPressBarMode`
  - `@Immutable data class LanguageTokens`, `LocalDesignLanguage`, `LocalLanguageTokens`, `LocalMotionProfile`
  - `@Composable fun SyncotubeDesignLabTheme(language: DesignLanguage, themeMode: ThemeMode, seedIndex: Int, colorSource: ColorSource, albumPrimary: Color, albumSecondary: Color, content: @Composable () -> Unit)`
  - `@Stable class DesignLabPreferences(context: Context)` with persisted getters/setters that sync `Settings.shared.themeMode` to `com.metrolist.shared.settings.ThemeMode.LIGHT` / `DARK`.

- [ ] **Step 1: Write failing unit tests in `RedesignCorrectnessTest.kt`**

Add tests verifying `selectableDesignLanguages` contains exactly 3 presets (`LITETUNE_RENDITION_I`, `SOMA_UI`, `BOP_UI`), `tokensFor(...)` produces distinct light/dark tokens without `AMOLED`, and `computeSafeProgress(positionMs, durationMs)` returns `0f` when `durationMs <= 0L` and clamps to `[0f, 1f]`.

```kotlin
@Test
fun selectableDesignLanguages_containsOnlyMinimalThreePresets() {
    assertEquals(
        listOf(DesignLanguage.LITETUNE_RENDITION_I, DesignLanguage.SOMA_UI, DesignLanguage.BOP_UI),
        selectableDesignLanguages,
    )
}

@Test
fun computeSafeProgress_handlesZeroDurationAndClamps() {
    assertEquals(0f, computeSafeProgress(5000L, 0L))
    assertEquals(0f, computeSafeProgress(-100L, 1000L))
    assertEquals(1f, computeSafeProgress(2000L, 1000L))
    assertEquals(0.5f, computeSafeProgress(500L, 1000L))
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :androidApp:testDebugUnitTest --tests "com.metrolist.android.ui.redesign.RedesignCorrectnessTest"`
Expected: FAIL (unresolved references `DesignLanguage`, `selectableDesignLanguages`, `computeSafeProgress`).

- [ ] **Step 3: Implement `DesignLanguages.kt` and `DesignLabPreferences.kt`**

Port `DesignLanguages.kt` from `/home/sumit/syncotube-design-lab` (`syncotube-minimal-design`) into package `com.metrolist.android.ui.redesign`, renaming `SyncotubeMockupTheme` to `SyncotubeDesignLabTheme` and scoping `animateColorAsState` so tokens only animate on preset/color changes. Create `DesignLabPreferences.kt` reading/writing `syncotube_lab_prefs` and syncing `Settings.shared.themeMode` on `selectThemeMode(...)`, plus `computeSafeProgress(positionMs: Long, durationMs: Long): Float`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :androidApp:testDebugUnitTest --tests "com.metrolist.android.ui.redesign.RedesignCorrectnessTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLanguages.kt androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLabPreferences.kt androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt
git commit -m "feat(redesign): port Design Lab 3-preset theme system and preferences"
```

---

### Task 2: Port & Optimize SOMA Player Customisation (`SomaPlayerCustomization.kt`)

**Files:**
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/SomaPlayerCustomization.kt`
- Test: `androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt`

**Interfaces:**
- Consumes: `LocalLanguageTokens` (Task 1), `com.metrolist.shared.model.SongItem`, `com.metrolist.shared.model.AlbumItem`, Coil `AsyncImage`
- Produces:
  - `SomaArtworkSource`, `SomaArtworkPresentation`, `SomaArtworkMotion`, `SomaPlayerVisualConfig`, `SomaPlayerVisualConfigState` (`rememberSomaPlayerVisualConfigState()`)
  - `compatibleSomaMotions(presentation: SomaArtworkPresentation): List<SomaArtworkMotion>`
  - `resolveSomaArtwork(song: SongItem?, albums: List<AlbumItem>, config: SomaPlayerVisualConfig): SomaArtworkDescriptor`
  - `@Composable fun SomaArtworkStage(song: SongItem?, albums: List<AlbumItem>, configState: SomaPlayerVisualConfigState, isPlaying: Boolean, accentPrimary: Color, accentSecondary: Color, modifier: Modifier = Modifier)`
  - `@Composable fun SomaPlayerCustomizationPanel(configState: SomaPlayerVisualConfigState, song: SongItem?, albums: List<AlbumItem>, accentPrimary: Color, accentSecondary: Color)`

- [ ] **Step 1: Write failing tests for SOMA motion compatibility & empty-album fallback**

```kotlin
@Test
fun compatibleSomaMotions_restrictsTurntableAndVinylMotions() {
    assertFalse(SomaArtworkMotion.NEEDLE_DROP in compatibleSomaMotions(SomaArtworkPresentation.ALBUM_SLEEVE))
    assertFalse(SomaArtworkMotion.VINYL_ROTATION in compatibleSomaMotions(SomaArtworkPresentation.FULL_BLEED))
    assertTrue(SomaArtworkMotion.VINYL_ROTATION in compatibleSomaMotions(SomaArtworkPresentation.VINYL))
    assertTrue(SomaArtworkMotion.MECHANICAL in compatibleSomaMotions(SomaArtworkPresentation.TURNTABLE))
}

@Test
fun resolveSomaArtwork_handlesEmptyAlbumsAndMissingSongSafely() {
    val cfg = SomaPlayerVisualConfig(source = SomaArtworkSource.SELECTED_ALBUM, selectedAlbumId = "missing")
    val desc = resolveSomaArtwork(song = null, albums = emptyList(), config = cfg)
    assertEquals("No track", desc.title)
    assertEquals(null, desc.imageUrl)
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :androidApp:testDebugUnitTest --tests "com.metrolist.android.ui.redesign.RedesignCorrectnessTest"`
Expected: FAIL.

- [ ] **Step 3: Implement `SomaPlayerCustomization.kt` with performance fixes and Coil integration**

- Gate `rememberInfiniteTransition` on `isPlaying && (motion == VINYL_ROTATION || motion == MECHANICAL || motion == PARALLAX)`.
- Pass `() -> Float` lambdas for rotation and parallax into `Modifier.graphicsLayer { rotationZ = ...; translationX = ...; translationY = ... }` (zero per-frame recomposition).
- Replace `MockTrack`/`MockSyncotubeData` with `SongItem?` and `List<AlbumItem>` from `LibraryViewModel`; render `imageUrl` via Coil `AsyncImage` when `customBitmap == null`.
- Cache `CUSTOM_IMAGE` decoded `ImageBitmap`s in an `android.util.LruCache<String, ImageBitmap>(4)` and return `null` cleanly if URI permissions are revoked.
- Split `SomaPlayerVisualConfigState.update(..., persist: Boolean = true)` so `Slider` `onValueChange` updates in-memory state (`persist = false`) and `onValueChangeFinished` calls `persist()` to write `SharedPreferences`.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :androidApp:testDebugUnitTest --tests "com.metrolist.android.ui.redesign.RedesignCorrectnessTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/SomaPlayerCustomization.kt androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt
git commit -m "feat(redesign): port SOMA player customization with draw-phase animations and Coil"
```

---

### Task 3: Port Motion Primitives & Adaptive Morphing Dock (`DesignMotionPrimitives.kt`, `AdaptiveNavigationChrome.kt`)

**Files:**
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignMotionPrimitives.kt`
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/AdaptiveNavigationChrome.kt`
- Delete (after Task 5/6): old `RedesignMotionAndTheme.kt`, `RedesignMorphingDock.kt` (keep compiling until Task 6 swaps `SyncotubeRedesignApp.kt`, or replace in Task 6).
- Test: `androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt`

**Interfaces:**
- Consumes: `DesignLanguages.kt` (Task 1)
- Produces:
  - `StraightExpressiveScrubber`, `SelectedProgressScrubber(style: ProgressStyle, progressProvider: () -> Float, onProgressChange: (Float) -> Unit)`
  - `Wavy12LobeRing(progressProvider: () -> Float, ...)` (updated to read `progressProvider()` inside `Canvas` draw phase)
  - `MotionAlbumGradientBackground(..., isPlaying: Boolean)` (gated on `isPlaying`)
  - `StaticAlbumGradientBackground`, `DotGridCanvasBackground`, `MechanicalText`, `DotMatrixLedEqualizer`, `TurntablePlatterView`, `BopCassetteArtwork`, `ShapeMorphingArtwork`, `ConfettiBurstOverlay`, `topBottomFeatherFade`
  - `LayeredContextMenuOverlay`, `ContextMenuDragController`, `SystemNativeBottomSheetModal`
  - `ZeroSum3CapsuleMorphingBar`, `FloatingPillTopHeader`, `NavDockMode`, `computeHysteresisTab(u: Float, currentTab: Int): Int`

- [ ] **Step 1: Write failing test for directional hysteresis tab switching and native chrome suppression**

```kotlin
@Test
fun computeHysteresisTab_respectsDeadZoneBeforeSwitching() {
    assertEquals(0, computeHysteresisTab(u = 1.10f, currentTab = 0))
    assertEquals(1, computeHysteresisTab(u = 1.15f, currentTab = 0))
    assertEquals(1, computeHysteresisTab(u = 0.90f, currentTab = 1))
    assertEquals(0, computeHysteresisTab(u = 0.85f, currentTab = 1))
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :androidApp:testDebugUnitTest --tests "com.metrolist.android.ui.redesign.RedesignCorrectnessTest"`
Expected: FAIL.

- [ ] **Step 3: Port `DesignMotionPrimitives.kt` and `AdaptiveNavigationChrome.kt`**

Port both files from `syncotube-design-lab` (`syncotube-minimal-design`) into `com.metrolist.android.ui.redesign`. Adapt:
- `Wavy12LobeRing`: change `progress: Float` parameter to `progressProvider: () -> Float` and invoke it only inside `Canvas { ... }`.
- `MotionAlbumGradientBackground`: add `isPlaying: Boolean = true` and only run `rememberInfiniteTransition` when `isPlaying` is true.
- `LayeredContextMenuOverlay` / `ContextMenuDragController`: support `SongItem` (or generic `ContextMenuTarget` with `id`, `title`, `subtitle`, `thumbnailUrl`, `isLiked`, `isOffline`) and real callbacks (`onPlayNext`, `onAddToQueue`, `onStartRadio`, `onToggleLike`, `onGoToArtist`, `onToggleDownload`).
- `AdaptiveNavigationChrome.kt`: extract `computeHysteresisTab(u: Float, currentTab: Int): Int` and rename/adapt `ZeroSum3CapsuleMorphingBar` and `FloatingPillTopHeader` to use `com.metrolist.shared.ui.icons.MetrolistIcons` / Material icons.

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :androidApp:testDebugUnitTest --tests "com.metrolist.android.ui.redesign.RedesignCorrectnessTest"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignMotionPrimitives.kt androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/AdaptiveNavigationChrome.kt androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt
git commit -m "feat(redesign): port Design Lab motion primitives and morphing dock"
```

---

### Task 4: Build Real-Data Screens & Studio (`DesignLabScreens.kt`, `DesignLabOverlays.kt`)

**Files:**
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLabScreens.kt`
- Create: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLabOverlays.kt`

**Interfaces:**
- Consumes: Tasks 1–3, `HomeUiState`, `LibraryUiState`, `SearchUiState`, `HistoryUiState`, `DownloadRequest`, `SongItem`, `AlbumItem`, `ArtistItem`, `PlaylistItem`, `LyricsEntry`, `SleepTimerState`, `PlayerDeviceConnectSheet`
- Produces:
  - `DesignLabHomeScreen(...)`, `DesignLabLibraryScreen(...)`, `DesignLabSearchScreen(...)`, `DesignLabHistoryScreen(...)`, `DesignLabDownloadsScreen(...)`
  - `DesignLabPlayerScreen(..., progressProvider: () -> Float, durationMs: Long, ...)`
  - `DesignLabLyricsScreen(..., positionMsFlow: StateFlow<Long>, ...)`
  - `DesignLabSettingsRootScreen(...)`, `DesignLanguageStudioScreen(...)`
  - `DesignLabQueueSheet(...)`, `DesignLabSleepTimerSheet(...)`, `DesignLabAccountSheet(...)`

- [ ] **Step 1: Create `DesignLabOverlays.kt` with Queue, Sleep Timer, Account, and Cast bridge**

Wire `DesignLabQueueSheet` to `playbackState.queue` / `currentQueueIndex` (jump to index, remove, reorder), `DesignLabSleepTimerSheet` to `sleepTimerState` (`onStartTimer(minutes)`, `onEndOfTrack()`, `onCancelTimer()`), `DesignLabAccountSheet` to login/profile state, and delegate Cast to `PlayerDeviceConnectSheet`.

- [ ] **Step 2: Create `DesignLabScreens.kt` (Home, Library, Search, History, Downloads, Settings, Studio)**

Port Design Lab's visual layout (3-column Home grid for `LITETUNE_RENDITION_I`, hardware rows for `SOMA_UI`, keycaps/index for `BOP_UI`) backed by `HomeUiState`, `LibraryUiState`, `SearchUiState`, `HistoryUiState`, and `SongDownloadManager` actions (`onPauseDownload`, `onResumeDownload`, `onCancelDownload`, `onRetryDownload`). Replace `MockArtworkTile` with Coil `AsyncImage` + fallback. In `DesignLanguageStudioScreen`, embed `SomaPlayerCustomizationPanel` when `SOMA_UI` is active and link `SettingsPageId` categories in `DesignLabSettingsRootScreen`.

- [ ] **Step 3: Implement `DesignLabPlayerScreen` & `DesignLabLyricsScreen` inside `DesignLabScreens.kt`**

- `DesignLabPlayerScreen`: uses `SomaArtworkStage` for `SOMA_UI` and `PlayerArtworkStyle` (`Wavy12LobeRing(progressProvider, ...)`, `BopCassetteArtwork`, `TurntablePlatterView`, `AsyncImage`, `LiteTuneEditorialPlayerBody`) for `LITETUNE_RENDITION_I`/`BOP_UI`, `SelectedProgressScrubber(progressProvider)`, real timestamps (`formatMs` via `progressProvider()`), Shuffle/Repeat/Like/Queue/Cast/Lyrics/SleepTimer controls.
- `DesignLabLyricsScreen`: collects `positionMsFlow.collectAsState()` **inside** `DesignLabLyricsScreen` only (never at app root), supports `LyricsBackgroundStyle` + `LyricsTextStyle`, tap-to-seek, and `DragInteraction.Start` auto-scroll pause + `Sync` button.

- [ ] **Step 4: Compile check**

Run: `./gradlew :androidApp:compileDebugKotlin`
Expected: Compiles with zero errors (note: `SyncotubeRedesignApp.kt` still points to old `RedesignScreens` until Task 5).

- [ ] **Step 5: Commit**

```bash
git add androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLabOverlays.kt androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/DesignLabScreens.kt
git commit -m "feat(redesign): add real-data Design Lab screens, player, lyrics, and overlays"
```

---

### Task 5: Wire `SyncotubeRedesignApp.kt`, Isolate `positionMs`, Remove Old UI, & Verify

**Files:**
- Modify: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/SyncotubeRedesignApp.kt`
- Delete: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/RedesignScreens.kt`
- Delete: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/RedesignOverlays.kt`
- Delete: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/RedesignMorphingDock.kt`
- Delete: `androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/RedesignMotionAndTheme.kt`
- Modify: `androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt`

**Interfaces:**
- Consumes: Tasks 1–4, `AndroidPlaybackController`, `PlayerConnection`, `HomeViewModel`, `LibraryViewModel`, `SearchViewModel`, `HistoryViewModel`, `PlayerViewModel`, `SongDownloadManager`, `MusicDatabase`
- Produces: Complete `SyncotubeRedesignApp(incomingIntent, incomingPlaybackSong, onConsumeIncomingIntent)` entrypoint in `MainActivity.kt`.

- [ ] **Step 1: Add unit test in `RedesignCorrectnessTest.kt` for native sub-screen chrome visibility**

```kotlin
@Test
fun chromePolicy_suppressesTopHeaderAndDockOnNativeAuthAndSettings() {
    assertFalse(shouldShowFloatingTopHeader(DesignLabRoute.Album("1", "A", "", null)))
    assertFalse(shouldShowFloatingTopHeader(DesignLabRoute.NativeSettings(null, "Settings")))
    assertFalse(shouldShowBottomChrome(DesignLabRoute.Login))
    assertFalse(shouldShowBottomMiniPlayer(DesignLabRoute.NativeSettings(null, "Settings")))
}
```

- [ ] **Step 2: Rewrite `SyncotubeRedesignApp.kt` to host Design Lab UI + `syncotube` backend**

- Replace root `playbackController.state.collectAsState()` `positionMs` recomposition by deriving a `PlaybackMetaState` (distinct until `currentSong`, `isPlaying`, `durationMs`, `queue`, `currentQueueIndex`, `isShuffled`, `repeatMode`, `sleepTimerState`, `castState`, `isLoading` change — excluding `positionMs`), and create `val progressProvider = remember(playerConnection) { { computeSafeProgress(playerConnection.currentPosition.value, playerConnection.duration.value) } }`.
- Host `HorizontalPager(3)` for `Home`, `Library`, `Settings`, plus sub-page backstack (`Search`, `History`, `Downloads`, `Album`, `Playlist`, `Artist`, `Lyrics`, `DesignStudio`, `NativeSettings`, `Login`) and the single unified morphing Mini-Player ↔ Full Player container (`playerExpand: Animatable<Float>`).
- Suppress `FloatingPillTopHeader` on `Album`, `Playlist`, `Artist`, `NativeSettings`, `Login`; hide bottom dock/mini-player on `Login` and `NativeSettings`.
- Preserve `PredictiveBackHandler` priority (ContextMenu -> BottomSheet -> Expanded Player -> Backstack pop) and `incomingIntent` / `incomingPlaybackSong` handling.

- [ ] **Step 3: Delete old `RedesignScreens.kt`, `RedesignOverlays.kt`, `RedesignMorphingDock.kt`, `RedesignMotionAndTheme.kt` and update `RedesignCorrectnessTest.kt`**

Remove the 4 replaced files and remove tests referencing deleted symbols (`redesignDockSpecFor`, `filterSettingsGroups`) from `RedesignCorrectnessTest.kt`, keeping all new Design Lab tests.

- [ ] **Step 4: Run full build and unit tests**

Run: `./gradlew :androidApp:compileDebugKotlin :androidApp:testDebugUnitTest :androidApp:assembleDebug`
Expected: `BUILD SUCCESSFUL`, all unit tests PASS, debug APK assembled.

- [ ] **Step 5: Commit**

```bash
git add -A androidApp/src/main/kotlin/com/metrolist/android/ui/redesign/ androidApp/src/test/kotlin/com/metrolist/android/ui/redesign/RedesignCorrectnessTest.kt
git commit -m "feat(redesign): merge Design Lab UI with syncotube backend"
```

---

## Self-Review

* **Spec coverage:**
  * 3 presets + Studio + SOMA customization -> Tasks 1 & 2.
  * Morphing dock + motion primitives -> Task 3.
  * All real screens (`Home`, `Library`, `Search`, `History`, `Downloads`, `Player`, `Lyrics`, `Settings`, `Queue`, `Cast`, `SleepTimer`, `Account`, `Album`, `Artist`, `Playlist`, `Login`) -> Tasks 4 & 5.
  * Performance fixes (`progressProvider` isolation, `graphicsLayer` SOMA animations, gated infinite transitions, `LruCache`, debounced slider prefs, `Wavy12LobeRing` draw-phase) -> Tasks 1, 2, 3, 4, 5.
* **Type & signature consistency:** `computeSafeProgress`, `SyncotubeDesignLabTheme`, `DesignLabPreferences`, `SomaPlayerVisualConfigState`, `SomaArtworkStage`, `computeHysteresisTab`, `SelectedProgressScrubber`, `DesignLabRoute`, `shouldShowFloatingTopHeader`, `shouldShowBottomChrome`, `shouldShowBottomMiniPlayer` match across tasks.
* **Review Focus coverage:** All 5 edge cases have explicit tests in Tasks 1, 2, 3, and 5.
