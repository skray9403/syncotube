# Design: Merge Syncotube Backend with Syncotube Design Lab UI

**Date:** 2026-12-02  
**Target Repository:** `skray9403/syncotube` (`/home/sumit/syncotube`, `main` @ `c5665589`)  
**Source UI Repository:** `skray9403/syncotube-design-lab` (`/home/sumit/syncotube-design-lab`, `syncotube-minimal-design` @ `7a02e30`)  

---

## 1. Intent & Why

Merge the real production backend of `syncotube` (playback, media service, Room DB, downloads, InnerTubeX search/home/library, multi-provider/word-synced lyrics, NectarCast/Chromecast, Listen Together, Last.fm/ListenBrainz/Discord, backup/restore, settings, and widgets) into the `syncotube-design-lab` (`syncotube-minimal-design`) UI—delivering the 3-preset design system (`LiteTune Editorial I`, `SOMA UI`, `BOP! UI`), modular Theme & Motion Studio, and configurable SOMA player stage on top of real data, while fixing the performance bottlenecks identified in both codebases.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
* Replace `syncotube`'s current `ui/redesign/` UI (`RedesignScreens`, `RedesignMorphingDock`, `RedesignMotionAndTheme`, `RedesignOverlays`, `SyncotubeRedesignApp`) with the Design Lab UI wired directly to `syncotube`'s real ViewModels, `AndroidPlaybackController`, `PlayerConnection`, `SongDownloadManager`, and `Settings`.
* Preserve all user-facing `syncotube` backend features: Home, Library, Search, History, Downloads, Album/Artist/Playlist detail screens, Queue, Cast/NectarCast, Sleep Timer, Lyrics (synced + plain + word-level), Login/Account, and all `SettingsPageId` screens.
* Add/remove UI options so every control in the Design Lab UI reflects real `syncotube` capabilities (no dead mock controls or fake data).
* Fix the performance hotspots from both codebases during the merge (no root recomposition on `positionMs` ticks, draw-phase-only SOMA animations, gated infinite transitions, cached custom SOMA artwork).

### Non-Goals
* Modifying `shared` KMP business logic, `opusDecoder`, `listenTogetherProto`, Room schema, or `PlayerConnection` playback policies unless strictly needed to expose `positionMs` without root recomposition.
* Re-introducing the 4 removed Design Lab presets (`MATERIAL_CLOCK`, `M3E_PLAY`, `MONOLITH_SWISS`, `KINETIC_EDITORIAL`, etc.).
* Changing desktop/iOS targets (`syncotube` is Android-only per `AGENTS.md`).

### Anti-Goals
* Keeping `MockSyncotubeData` or fake playback timers in production code.
* Letting `positionMs` updates recompose `SyncotubeRedesignApp` or the Home/Library/Mini-Player trees every tick.
* Maintaining two parallel UI shells (`RedesignScreens` + Design Lab) in `androidApp`.

---

## 3. Constraints

* **Build & Module Rules (`AGENTS.md`):** Changes stay in `androidApp` (and `shared` only if needed); user-facing strings should follow project conventions; must pass `./gradlew :androidApp:compileDebugKotlin`, `./gradlew :androidApp:assembleDebug`, and existing unit tests (`:androidApp:testDebugUnitTest`).
* **Dependencies:** `syncotube` uses Coil 3 (`AsyncImage`), Koin (`koinViewModel()`, `koinInject()`), Material 3 Expressive (`SliderState` with `trackRange`), and `LocalPlayerConnection` / `LocalMiniPlayerBottomInset` (for `AlbumScreen`, `PlaylistScreen`, `ArtistScreenHost`, `SettingsScreen`).
* **Edge-to-Edge & Predictive Back:** Must preserve `PredictiveBackHandler`, `incomingIntent` / `incomingPlaybackSong` deep-link handling, and `SyncotubeRedesignTheme` / `RedesignSystemBarsEffect` status/nav bar contrast.

---

## 4. Approaches Considered

1. **Approach 1 — Direct Replacement in `syncotube/androidApp/ui/redesign/` (Selected):**
   Port Design Lab's UI components (`DesignLanguages`, `SomaPlayerCustomization`, `DesignMotionPrimitives`, `AdaptiveNavigationChrome`, and the Design Lab screens/overlays) into `com.metrolist.android.ui.redesign`, replacing `RedesignScreens` / `RedesignMorphingDock` and wiring directly to `syncotube`'s real ViewModels/controllers.
   * *Why selected:* Cleanest single-UI architecture with zero duplicate screens to maintain, full access to `syncotube`'s multi-module backend, and a single pass to fix performance issues.
2. **Approach 2 — Side-by-Side Entrypoint in `syncotube/androidApp`:**
   Keep `RedesignScreens` and add Design Lab behind a DevTools toggle.
   * *Trade-off:* Doubles UI maintenance (~4,200 lines of old UI retained) when the goal is to merge onto Design Lab UI.
3. **Rule-outs:** Porting `syncotube`'s backend into `syncotube-design-lab` (breaks multi-module KMP/JNI/Room/Media3 setup) or reskinning `RedesignScreens` (loses Design Lab's dock, unified morphing player, and studio architecture).

---

## 5. Design & Wiring Plan

### 5.1 Module & File Layout (`androidApp/.../ui/redesign/`)
* `DesignLanguages.kt` — `DesignLanguage` (3 selectable presets: `LITETUNE_RENDITION_I`, `SOMA_UI`, `BOP_UI`), `ThemeMode` (`LIGHT`, `DARK`), `ColorSource`, `GradientMode`, `PlayerArtworkStyle`, `ProgressStyle`, `LyricsBackgroundStyle`, `LyricsTextStyle`, `LongPressBarMode`, `LanguageTokens`, `MotionProfile`, and `SyncotubeDesignLabTheme`.
* `DesignLabPreferences.kt` — Persisted UI/studio preferences (`syncotube_lab_prefs` `SharedPreferences`), replacing `SyncotubeAppState`'s mock playback fields while keeping persisted theme/studio settings.
* `SomaPlayerCustomization.kt` — `SomaArtworkSource`, `SomaArtworkPresentation`, `SomaArtworkMotion`, `SomaPlayerVisualConfigState` (`syncotube_soma_visuals`), `SomaArtworkStage`, and `SomaPlayerCustomizationPanel`.
* `DesignMotionPrimitives.kt` — Scrubber (`StraightExpressiveScrubber` / `SelectedProgressScrubber`), `MechanicalText`, `DotGridCanvasBackground`, `StaticAlbumGradientBackground`, `MotionAlbumGradientBackground`, `LayeredContextMenuOverlay`, `ContextMenuDragController`, `SystemNativeBottomSheetModal`, `Wavy12LobeRing`, `TurntablePlatterView`, `BopCassetteArtwork`, `DotMatrixLedEqualizer`.
* `AdaptiveNavigationChrome.kt` — `ZeroSum3CapsuleMorphingBar` (with directional hysteresis and equal 33.3% tabs), `FloatingPillTopHeader` (with `clockFlipEnabled`), `NavDockMode`.
* `DesignLabScreens.kt` (replacing `RedesignScreens.kt`) — Home, Library, Search, History, Downloads, Player, Lyrics, Settings Root, and `DesignLanguageStudioScreen`.
* `DesignLabOverlays.kt` (replacing `RedesignOverlays.kt`) — Real Queue sheet, Account sheet, Sleep Timer sheet, and Cast/Device Connect bridge (`PlayerDeviceConnectSheet`).
* `SyncotubeRedesignApp.kt` — Root shell hosting `HorizontalPager` (Home / Library / Settings), sub-page backstack (`Search`, `History`, `Downloads`, `Album`, `Playlist`, `Artist`, `Lyrics`, `DesignStudio`, `NativeSettings`, `Login`), unified morphing Mini-Player ↔ Full-Screen Player container, `PredictiveBackHandler`, and `incomingIntent` handling.

### 5.2 Backend-to-UI Feature Mapping (Additions & Removals)

| Area | Removed (Mock-Only) | Wired / Added (Real `syncotube` Backend) |
| :--- | :--- | :--- |
| **Playback & Mini-Player** | `60ms` `tickPlayback` loop, `MockTrack` | `AndroidPlaybackController`, `PlayerConnection`, `SongItem`, real play/pause/next/prev/seek/shuffle/repeat |
| **Artwork & Color** | `MockArtworkTile` everywhere | Coil `AsyncImage` for `SongItem`/`AlbumItem`/`ArtistItem`/`PlaylistItem` thumbnails; `PlayerColorExtractor` for `ALBUM_ART` & `DYNAMIC_WITH_ALBUM_MINIPLAYER` (`ColorSource`) |
| **SOMA Stage** | Mock `MockSyncotubeData.albums` only | `CURRENT_TRACK` renders `SongItem.thumbnail` via Coil; `SELECTED_ALBUM` picks from real `LibraryViewModel` albums (hidden/disabled if library has no albums); `CUSTOM_IMAGE` keeps Android document picker with `LruCache` |
| **Home & Library** | Hardcoded shelves & counts | `HomeViewModel` (mood chips, shelves, quick picks, retry), `LibraryViewModel` (saved items, `cachedSongIds`, Liked `LM` playlist) |
| **Search** | Local mock filter | `SearchViewModel` (online search, search history pick/remove, clickable songs/albums/playlists/artists) |
| **History & Downloads** | Mock download progress toggle | `HistoryViewModel`; `SongDownloadManager` (pause, resume, cancel, retry failed, offline `cachedSongIds` badge) |
| **Detail & Auth** | `MockRoute` stubs | Existing `AlbumScreen`, `ArtistScreenHost`, `PlaylistScreen`, `LoginScreen`, `SettingsScreen(initialPage)` |
| **Player Utility / Sheets** | Fake Cast list, fake chapters, static sleep timer toast | `PlayerDeviceConnectSheet` (Cast/NectarCast), real `queueSongs` sheet (jump/remove/reorder), real `sleepTimerState` sheet, `SongLikeState.toggleLike` |
| **Lyrics** | Mock word-timed strings | `PlayerViewModel` (`lyrics`, `isLyricsLoading`, `rawLyrics`), tap-to-seek, `DragInteraction.Start` auto-scroll pause + `Sync` button, combined with `LyricsBackgroundStyle` & `LyricsTextStyle` |
| **Context Menu** | Mock toast actions | `Play next`, `Add to queue`, `Start radio`, `Like/Unlike`, `Go to artist`, `Download / Remove download` |
| **Settings** | Mock toggles & subpages | `RedesignSettingsRootScreen` categories → real `SettingsScreen(SettingsPageId.*)` + entry card to `DesignLanguageStudioScreen` |

### 5.3 Studio UI & Chrome Adjustments
* **Theme & Appearance Source of Truth:** Design Lab's `ThemeMode` (`LIGHT`, `DARK`), `ColorSource` (`ANDROID_DYNAMIC`, `ALBUM_ART`, `DYNAMIC_WITH_ALBUM_MINIPLAYER`), and `DesignLabPreferences` (`syncotube_lab_prefs`) are the active theme driver for `SyncotubeDesignLabTheme`. `Settings.shared.themeMode` is kept updated to `LIGHT`/`DARK` when toggled in the Studio so system/legacy readers stay consistent, and `SettingsPageId.APPEARANCE` defers to/links with the Studio's theme controls rather than maintaining conflicting `AUTO`/`PURE_BLACK` overrides.
* **Native Sub-Screen Chrome (Builder Call):** Suppress Design Lab's `FloatingPillTopHeader` on `AlbumScreen`, `PlaylistScreen`, `ArtistScreenHost`, `NativeSettings`, and `LoginScreen` (which already render their own top bars), and hide the bottom dock/mini-player on `LoginScreen` (WebView auth) and `NativeSettings` (matching existing `syncotube` behavior).
* **SOMA + `ColorSource.DYNAMIC_WITH_ALBUM_MINIPLAYER`:** Since `SOMA_UI` has no floating mini-player, apply the album accent override to SOMA's dock play/active indicator (or note it in the Studio) so the option remains meaningful across all 3 presets.
* **Palette Seed:** Clarify `seedIndex` (`PALETTE SEED`) as the fallback/preset seed when `ColorSource` is not overridden by `ANDROID_DYNAMIC` on Android 12+.

### 5.4 Performance Architecture (Mandatory Fixes)
1. **Isolate `positionMs` from Root Recomposition:**
   * Keep `playbackController.state` (or a derived `PlaybackMetaState` excluding `positionMs`) for metadata/isPlaying/queue, OR read `playerConnection.currentPosition.value` / `duration.value` inside a stable `progressProvider: () -> Float` lambda and pass `() -> Long` / `StateFlow<Long>` only to `SelectedProgressScrubber`, `ElapsedChapterRow`, `UnifiedMiniPlayerContent`'s `Canvas` progress bar, and `RedesignLyricsScreen`.
   * Root `SyncotubeRedesignApp`, `Home`, `Library`, and `FloatingMiniPlayer` layout must **not** recompose on playback position ticks.
2. **Draw-Phase SOMA Stage (`SomaArtworkStage`):**
   * Gate `rememberInfiniteTransition` so it is only active when `isPlaying && (motion == VINYL_ROTATION || motion == MECHANICAL || motion == PARALLAX)`.
   * Read rotation and parallax values via lambda/state inside `Modifier.graphicsLayer { rotationZ = ...; translationX = ...; translationY = ... }`—zero per-frame recomposition of `SomaArtworkStage` or `SomaVinylDisc`.
   * Cache decoded `CUSTOM_IMAGE` `ImageBitmap`s in an in-memory `LruCache<String, ImageBitmap>` keyed by URI.
   * Debounce/commit `SharedPreferences` writes on `Slider` `onValueChangeFinished` instead of every drag delta.
3. **Draw-Phase `Wavy12LobeRing` & Gated `MotionAlbumGradientBackground`:**
   * Change `Wavy12LobeRing` to accept `progressProvider: () -> Float` and read it inside `Canvas`.
   * Gate `MotionAlbumGradientBackground` on `isPlaying` and avoid rendering duplicate full-screen gradient canvases underneath opaque overlays.

---

## 6. Left to the Builder
* Exact visual polish of Coil `AsyncImage` placeholders/crossfades inside `SomaArtworkImage` and `Home`/`Library` cards.
* Updating `RedesignCorrectnessTest.kt` (or adding equivalent unit tests) to cover the merged `DesignLabPreferences` and `SomaPlayerVisualConfigState` logic.
* Verifying compilation (`./gradlew :androidApp:compileDebugKotlin`, `./gradlew :androidApp:assembleDebug`) and unit tests (`:androidApp:testDebugUnitTest`).
