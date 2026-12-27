# 006 — Live-Sync System Reduced Motion, Fill Missing Reduced-Motion Branches & Align Idle Aurora Throttle

- **Status**: DONE
- **Commit**: `10f3818`
- **Severity**: HIGH
- **Category**: Accessibility (Cat. 6) & Idle Performance (Cat. 5)
- **Estimated scope**: 5 files (`Theme.kt`, `ObsidianComponents.kt`, `SettingsScreen.kt`, `RescueAndGuideOverlay.kt`, `PrismaticPullToScoreBadge.kt`), ~95 lines changed

## Problem

Two system-level quality defects affect every screen of the app:

1. **`LocalReduceMotion` never updates at runtime & misses high-visibility animated surfaces (`Theme.kt:471-483` + 4 UI files)**:
   - `Theme.kt:471` reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` once inside `remember(context)` and caches it for the entire process lifetime. Toggling Android's "Remove animations" in Honor MagicOS settings and returning to the app leaves `LocalReduceMotion` permanently stale.
   - Four animated surfaces completely ignore `LocalReduceMotion`:
     - `PermanentQuickCaptureBar` (`ObsidianComponents.kt:3918-4015`): `+` button (`45°` rotation + squash) and Camera/Gallery/Attach buttons (`iconGlidePx` slide + squash) omit `reduceMotionBar`.
     - `SettingsScreen` (`SettingsScreen.kt:929-933, 2524-2527, 2898-2901`): all 7 accordion `AnimatedVisibility` panels (including `CollapsibleSettingsCard` bouncy `spring(0.86f, 460f)`) ignore `LocalReduceMotion`.
     - `RescueAndGuideOverlay` (`RescueAndGuideOverlay.kt:464-474`): `FullScreenStepGuideOverlay` `AnimatedContent` always slides `it / 3 → -it / 3` and springs `scaleIn(0.92f)` without checking `reduceMotion`.
     - `PrismaticPullToScoreBadge` (`PrismaticPullToScoreBadge.kt:96-383`): runs 120Hz infinite shimmer, `1.20x` drag scale, `10.dp` ripple, and vertical digit slides with zero `LocalReduceMotion` check.
   - Conversely, `TopViewSegmentedSwitcher` (`ObsidianComponents.kt:1543-1545`) snaps instantaneously with zero feedback when `reduceMotion` is true (violating `RULES.md` Cat. 6: *"Reduced motion means fewer and gentler animations, not zero"*).

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/theme/Theme.kt:470-480 — current */
    val context = androidx.compose.ui.platform.LocalContext.current
    val reduceMotion = androidx.compose.runtime.remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/RescueAndGuideOverlay.kt:464-474 — current */
                AnimatedContent(
                    targetState = currentSubStep?.id to currentStepText,
                    transitionSpec = {
                        (slideInVertically(spring(0.76f, 380f)) { it / 3 } +
                            scaleIn(spring(0.78f, 400f), initialScale = 0.92f) +
                            fadeIn()) togetherWith
                            (slideOutVertically(spring(0.85f, 440f)) { -it / 3 } +
                                scaleOut(targetScale = 0.95f) +
                                fadeOut())
                    },
```

2. **`TaskBrainCanvas` idle foreground redraws run at 60–72fps instead of documented ~12fps (`ObsidianComponents.kt:938, 1019-1022`)**:
   The KDoc at `L938` explicitly documents that foreground icons and cards should throttle to `~12fps` at idle to free main-thread and offscreen FBO (`CompositingStrategy.Offscreen`) cost. However, `L1019-1022` writes `iconPhaseState` and `cardBreathState` every 2nd VSync (`(frameIndex and 1L) == 0L`), running at **60fps on 120Hz / 72fps on 144Hz** continuously while completely idle, forcing fresh `Brush` allocations inside `onDrawBehind` on every visible card and icon 60 times/sec.

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt:1019-1023 — current */
                    // 前景图标与卡片同步：活跃加速态 1:1 满刷，待机水面慢波态精确整数半刷（120Hz->60fps/144Hz->72fps，零跳帧）
                    if (energyAcc > 0.08f || (frameIndex and 1L) == 0L) {
                        iconPhaseState.floatValue = hueAcc
                        cardBreathState.floatValue = 0.5f + 0.5f * sin(breathAcc)
                    }
```

## Target

1. **Live `reduceMotion` sync (`Theme.kt:470-484`)**:
   - Store `var reduceMotion by remember { mutableStateOf(readReduceMotion(context)) }` and attach a `DisposableEffect(lifecycleOwner, context)` with a `LifecycleEventObserver` that refreshes `reduceMotion = readReduceMotion(context)` on `Lifecycle.Event.ON_RESUME` (zero polling, updates immediately whenever the user switches back from Android System Settings).
2. **Consistent fade-only reduced motion across the 4 uncovered surfaces + gentle `TopViewSegmentedSwitcher`**:
   - `PermanentQuickCaptureBar` (`ObsidianComponents.kt:3918-4015`): when `reduceMotionBar` is true, keep `alpha` crossfade (`plusVis` / `clamped`) while setting `scaleX = 1f`, `scaleY = 1f`, `rotationZ = 0f`, `translationX = 0f`.
   - `TopViewSegmentedSwitcher` (`ObsidianComponents.kt:1543-1545`): when `reduceMotion` is true, animate text/pill highlight color with a brief `tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)` while snapping pill `slidePos` without horizontal travel.
   - `SettingsScreen` (`SettingsScreen.kt:929-933, 2524-2527, 2898-2901`): read `val reduceMotion = rememberReduceMotion()` in `SettingsScreen` & `CollapsibleSettingsCard`; when `reduceMotion`, use `fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))` / `fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))`; when `!reduceMotion`, also replace bare `tween(...)` with `easing = TaskBrainMotion.EaseOut`!
   - `RescueAndGuideOverlay` (`RescueAndGuideOverlay.kt:464-474`): read `val reduceMotion = rememberReduceMotion()`; when `reduceMotion`, use `fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)) togetherWith fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))`; otherwise add `tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)` / `tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)` to `fadeIn`/`fadeOut` instead of bare default springs.
   - `PrismaticPullToScoreBadge` (`PrismaticPullToScoreBadge.kt:96-383`): read `val reduceMotion = rememberReduceMotion()`; when `reduceMotion`: disable idle infinite shimmer (`if ((isDragging || score == maxScore) && !reduceMotion)` — also avoid continuous idle shimmer even when `!reduceMotion` by triggering shimmer only while `isDragging` or during a single `240ms` pulse on hitting `maxScore`), keep `badgeScale = 1f`, `rubberOffsetX = 0f`, and use fade-only `AnimatedContent` (`tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)`).
3. **True ~15fps idle foreground sync in `TaskBrainCanvas` (`ObsidianComponents.kt:990-1025`)**:
   - Keep the AGSL background shader (`bgFlowState`, `bgHueState`, `bgBreathState`, `bgEnergyState`) running at full native 120Hz/144Hz VSync unchanged so the liquid aurora backdrop stays 100% buttery!
   - Add `var fgSyncAcc = 0f` inside the `withFrameNanos` loop: accumulate `fgSyncAcc += dtSec`; update `iconPhaseState` & `cardBreathState` at full native rate when `energyAcc > 0.08f` (AI parsing, drag boost, card focus boost), OR once every `0.066f` sec (~15fps, where hue shifts `< 0.5%` per step — visually indistinguishable from 60fps at slow 11.5s/cycle idle wave speed, cutting idle foreground card/FBO draw invalidations by **75%**!).

## Repo conventions to follow

- `LifecycleEventObserver` + `LocalLifecycleOwner.current` is already used in `SettingsScreen.kt:112-113` and `MainActivity.kt`.
- `rememberReduceMotion()` and `TaskBrainMotion` constants live in `ObsidianComponents.kt:239-265`.
- `CustomizableTaskTicketCard` (`ObsidianComponents.kt:3275-3280`) is the reference pattern for `reduceMotion` `AnimatedVisibility` branching.

## Steps

1. In `app/src/main/java/com/hemon/taskbrain/ui/theme/Theme.kt` (`L470-484`):
   - Extract private helper `private fun isSystemReduceMotionEnabled(context: android.content.Context): Boolean` reading `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`.
   - Use `var reduceMotion by remember(context) { mutableStateOf(isSystemReduceMotionEnabled(context)) }` + `DisposableEffect(lifecycleOwner, context)` observing `Lifecycle.Event.ON_RESUME` to refresh `reduceMotion`.
2. In `app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt`:
   - In `TaskBrainCanvas` (`L990-1025`): add `var fgSyncAcc = 0f`, increment `fgSyncAcc += dtSec`, and guard `iconPhaseState`/`cardBreathState` updates with `if (energyAcc > 0.08f || fgSyncAcc >= 0.066f) { fgSyncAcc = 0f; ... }`. Update the KDoc/inline comment to accurately reflect `~15fps` idle / full native VSync when active.
   - In `TopViewSegmentedSwitcher` (`L1543-1555`): animate text color with `animateColorAsState(..., tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut))` so reduced-motion switches have gentle opacity/color feedback instead of a 0ms hard snap.
   - In `PermanentQuickCaptureBar` (`L3918-4015`): branch on `reduceMotionBar` inside all 4 tool button `graphicsLayer` blocks (`+`, Camera, Gallery, Attach) to keep `alpha` only (`scaleX = 1f`, `scaleY = 1f`, `rotationZ = 0f`, `translationX = 0f`).
3. In `app/src/main/java/com/hemon/taskbrain/ui/screens/SettingsScreen.kt`:
   - Read `val reduceMotion = rememberReduceMotion()` in `SettingsScreen` (`L190`) and `CollapsibleSettingsCard` (`L2870`).
   - Update all 3 `AnimatedVisibility` blocks (`L929-933`, `L2524-2527`, `L2898-2901`) to fade-only under `reduceMotion`, and apply `TaskBrainMotion.EaseOut` on the normal `tween`s.
4. In `app/src/main/java/com/hemon/taskbrain/ui/screens/RescueAndGuideOverlay.kt` (`L464-474`):
   - Import/read `val reduceMotion = rememberReduceMotion()` and add the fade-only `reduceMotion` branch plus explicit `TaskBrainMotion.EaseOut` durations for `fadeIn`/`fadeOut`.
5. In `app/src/main/java/com/hemon/taskbrain/ui/components/PrismaticPullToScoreBadge.kt` (`L96-383`):
   - Read `val reduceMotion = rememberReduceMotion()`, disable infinite shimmer / scale / horizontal slide / vertical digit slide under `reduceMotion` (fade-only `AnimatedContent`), and also gate shimmer to active drag only (not continuous idle looping at rest).

## Boundaries

- Do NOT alter the AGSL aurora background shader (`AuroraShaderBackdrop`) speed, colors, or native 120Hz VSync frame rate.
- Do NOT change the visual layout or text copy of `SettingsScreen`, `RescueAndGuideOverlay`, or `PermanentQuickCaptureBar`.
- Do NOT add new dependencies.
- If lines have drifted since commit `10f3818`, STOP and report.

## Verification

- **Mechanical**:
  ```powershell
  python "C:/Users/hemon/.gemini/antigravity/brain/fe279570-4e2f-448d-9321-492f2ccd6bbf/scratch/verify_weight_and_compile.py"
  ```
  Expected: `ALL CHECKS PASSED WITH 0 ERRORS!`.
- **Feel check** (Honor MagicOS 120Hz device):
  - With the app already open, switch to Honor Settings → Accessibility → enable "Remove animations", then switch straight back to the app (without killing it): confirm reduced motion activates immediately on resume.
  - Under reduced motion, test: tapping input bar (tools fade cleanly with no rotation/slide), toggling Settings accordions (fade cleanly with no vertical expand), stepping through `FullScreenStepGuideOverlay` (fade cleanly with no slide/scale), dragging `PrismaticPullToScoreBadge` (color/number feedback works with zero shimmer/scale), and switching `清单 ↔ 日历` (gentle text color fade, no hard blink).
  - Turn "Remove animations" back off and return to the app: confirm full liquid-glass animations immediately resume, the AGSL aurora backdrop remains silky 120Hz, and idle scrolling/battery feels smoother with ~75% fewer foreground FBO redraws.
- **Done when**: `Theme.kt` refreshes `reduceMotion` on `ON_RESUME`, all 5 surfaces respect `LocalReduceMotion`, `TaskBrainCanvas` throttles idle foreground sync to `~15fps` while keeping AGSL backdrop at native VSync, and static checks pass with 0 errors.
