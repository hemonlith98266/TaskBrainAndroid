# 002 — Upgrade ObsidianInWindowBottomSheet Easing, 1:1 Velocity Drag & Unify TagManageSheet

- **Status**: DONE
- **Commit**: `10f3818`
- **Severity**: HIGH
- **Category**: Easing & Duration (Cat. 2), Physicality (Cat. 3), Interruptibility (Cat. 4), Accessibility (Cat. 6), Cohesion (Cat. 7)
- **Estimated scope**: 2 files (`ObsidianComponents.kt`, `TagManageSheet.kt`), ~140 lines changed

## Problem

`ObsidianInWindowBottomSheet` powers 8+ sheets across the app (`ManualTaskSheet`, `QuickCaptureSheet`, `ArchiveVaultSheet`, and 5 drawers in `SettingsScreen`), while `TagManageSheet` hand-rolls a near-duplicate sheet. Both share five verified defects:

1. **`ease-in` (`FastOutLinearInEasing`) on sheet exit (`ObsidianComponents.kt:5252-5258`, `TagManageSheet.kt:168`)**:
   `FastOutLinearInEasing` (`cubic-bezier(0.4, 0, 1, 1)`) starts slow right as the user dismisses the sheet, violating `RULES.md` Cat. 2 ("`ease-in` on UI is always a finding; entering or exiting → `ease-out`").
2. **Hardcoded `1400px` / `1200px` initial height (`ObsidianComponents.kt:5274, 5311-5317`, `TagManageSheet.kt:200, 223-227`)**:
   Before `onSizeChanged` commits, sheets shorter than 1400px start far below-screen and jump when measured. `size.height` is directly available inside `graphicsLayer` on frame 0.
3. **Broken drag-to-dismiss physics (`ObsidianComponents.kt:5340-5375`, `TagManageSheet.kt:249-266`)**:
   - `ObsidianInWindowBottomSheet` tracks downward drag at `0.72f` (trails finger instead of 1:1), hard-stops upward drag (`coerceAtLeast(0f)` instead of `TaskBrainMotion.rubberband`), checks only distance (`56.dp`) with no `VelocityTracker` (fast flicks ignored; flicking back upward after 56dp still falsely dismisses), omits `dragExtraOffsetPx.stop()` on grab, and drops `initialVelocity` on spring-back.
   - `TagManageSheet` keeps `translationY` completely frozen during drag and hard-triggers close at `42.dp`.
4. **Reduced motion still moves the entire sheet vertically (`ObsidianComponents.kt:5246-5258, 5314`, `TagManageSheet.kt:166-168, 223-227`)**:
   `ObsidianInWindowBottomSheet` only shortens duration (`100ms`/`80ms`) while still translating full height; `TagManageSheet` ignores `LocalReduceMotion` entirely.

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt:5240-5262 — current */
    LaunchedEffect(visible) {
        if (visible) {
            isRendered = true
            dragExtraOffsetPx.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 100 else 210,
                    easing = TaskBrainMotion.EaseDrawer
                )
            )
        } else if (isRendered) {
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = if (reduceMotion) 80 else 155,
                    easing = FastOutLinearInEasing
                )
            )
            dragExtraOffsetPx.snapTo(0f)
            isRendered = false
        }
    }
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt:5311-5375 — current */
                .onSizeChanged { panelHeightPx = it.height.coerceAtLeast(1) }
                .graphicsLayer {
                    val p = progress.value
                    translationY = ((1f - p) * panelHeightPx) + dragExtraOffsetPx.value
                    alpha = (p * 1.6f).coerceIn(0f, 1f)
                }
...
                                    Modifier.pointerInput(dismissThresholdPx) {
                                        var dragY = 0f
                                        detectVerticalDragGestures(
                                            onDragStart = { dragY = 0f },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragY = (dragY + dragAmount).coerceAtLeast(0f)
                                                scope.launch { dragExtraOffsetPx.snapTo(dragY * 0.72f) }
                                            },
                                            onDragEnd = {
                                                if (dragY >= dismissThresholdPx) {
                                                    dragY = 0f
                                                    latestOnDismiss()
                                                } else {
                                                    dragY = 0f
                                                    scope.launch {
                                                        dragExtraOffsetPx.animateTo(
                                                            0f,
                                                            spring(dampingRatio = 0.82f, stiffness = 520f)
                                                        )
                                                    }
                                                }
                                            },
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/TagManageSheet.kt:166-168 & 249-266 — current */
            progress.animateTo(1f, tween(durationMillis = 190, easing = TaskBrainMotion.EaseOut))
        } else if (isClosingState.value || progress.value > 0.001f) {
            progress.animateTo(0f, tween(durationMillis = 150, easing = FastOutLinearInEasing))
...
                            detectVerticalDragGestures(
                                onDragStart = { dragY = 0f },
                                onVerticalDrag = { change, dragAmount ->
                                    change.consume()
                                    dragY += dragAmount
                                    if (dragY > handleDragThresholdPx) {
                                        dragY = 0f
                                        requestCloseAction(null)
                                    }
                                },
```

## Target

1. **`ObsidianInWindowBottomSheet` enter/exit**:
   - Enter: `tween(durationMillis = if (reduceMotion) 120 else 240, easing = TaskBrainMotion.EaseDrawer)` (when `reduceMotion`, use `TaskBrainMotion.EaseOut`).
   - Exit: `tween(durationMillis = if (reduceMotion) 90 else 180, easing = TaskBrainMotion.EaseOut)` (never `FastOutLinearInEasing`; exit runs faster than enter).
   - Inside `Surface`'s `graphicsLayer`:
     - Replace `panelHeightPx` / `onSizeChanged` with `size.height`.
     - If `reduceMotion`: `translationY = 0f; alpha = p.coerceIn(0f, 1f)` (removes full-screen vertical movement, keeps clean opacity fade).
     - Else: `translationY = ((1f - p) * size.height) + dragExtraOffsetPx.value; alpha = (p * 1.6f).coerceIn(0f, 1f)`.
   - Scrim opacity: derive from `val dragFrac = if (lastSheetHeightPx > 1f) (dragExtraOffsetPx.value / lastSheetHeightPx).coerceIn(0f, 1f) else 0f; val alpha = (progress.value * (1f - dragFrac)).coerceIn(0f, 1f)` so scrim fades 1:1 with downward drag.
2. **`ObsidianInWindowBottomSheet` drag handle physics**:
   - Track with `VelocityTracker` (`androidx.compose.ui.input.pointer.util.VelocityTracker`), store `var rawDragY = 0f` initialized from `dragExtraOffsetPx.value` on `onDragStart` after `scope.launch { dragExtraOffsetPx.stop() }` so mid-spring re-grab never jumps to 0.
   - Track phase: downward (`rawDragY >= 0f`) tracks **1:1** (`visualY = rawDragY`); upward (`rawDragY < 0f`) applies rising friction via `-TaskBrainMotion.rubberband(-rawDragY, rubberDimPx, constant = 0.55f)` with `rubberDimPx = 48.dp.toPx()`.
   - Release phase: compute `vy = velocityTracker.calculateVelocity().y` (px/s). Compute `flickedUp = vy < -220f`, `fastDownFlick = vy > 110f * 10f`? Exact `RULES.md` threshold is `0.11 px/ms = 110 px/s` toward dismiss, so use `val fastDismiss = vy >= 110f && rawDragY > 12.dp.toPx()` (or `vy >= 500f`). Dismiss iff `!flickedUp && (rawDragY >= dismissThresholdPx || fastDismiss)` (where `dismissThresholdPx = 72.dp.toPx()`).
   - On dismiss: keep `dragExtraOffsetPx` where it is while `latestOnDismiss()` runs (or compute remaining progress smoothly from current `translationY` so there is no sudden downward snap!). Specifically: on `visible = false`, animate `progress` to `0f` smoothly while letting `dragExtraOffsetPx` stay pinned or smoothly scale with `p` (`translationY = ((1f - p) * size.height) + dragExtraOffsetPx.value * p` -> wait: at `p = 1` that is `dragExtra`, at `p = 0` that is `size.height` — **perfectly continuous from current drag position straight off the bottom edge with zero jump!**).
   - On snap-back / `onDragCancel`: animate `dragExtraOffsetPx.animateTo(0f, spring(dampingRatio = 0.84f, stiffness = 520f), initialVelocity = if (cancelled) 0f else vy)`.
3. **Unify `TagManageSheet` onto `ObsidianInWindowBottomSheet`**:
   - Replace `TagManageSheet`'s custom `progress`, `scrim`, `Surface`, `onSizeChanged`, `panelHeightPx`, and broken `handleDragThresholdPx` drag handle with `ObsidianInWindowBottomSheet(visible = visible, onDismiss = { requestCloseAction(null) }, maxHeightFraction = 0.78f, fillMaxHeight = true, containerColor = tokens.bgCanvas)`.
   - Keep `TagManageSheet`'s `afterDismissActionState` callback contract intact (fire any pending tag selection once `visible` transitions `true -> false` or inside an `onDismissFinished` optional callback on `ObsidianInWindowBottomSheet`).
   - Remove the now-unused `FastOutLinearInEasing` import from both `ObsidianComponents.kt` and `TagManageSheet.kt`!

## Repo conventions to follow

- Existing sheets (`ManualTaskSheet.kt:162`, `QuickCaptureSheet.kt:95`, `ArchiveVaultSheet.kt:178`) all wrap content in `ObsidianInWindowBottomSheet(...)`.
- `TaskBrainMotion.EaseDrawer` (`CubicBezierEasing(0.32f, 0.72f, 0f, 1f)`), `TaskBrainMotion.EaseOut` (`CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`), and `TaskBrainMotion.rubberband(...)` live in `ObsidianComponents.kt:239-259`.
- `VelocityTracker` is already used in `ObsidianComponents.kt` and `FocusScreen.kt`.

## Steps

1. In `app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt`:
   - Add optional callback parameter `onDismissFinished: (() -> Unit)? = null` to `ObsidianInWindowBottomSheet` (`L5220-5230`).
   - In `LaunchedEffect(visible)` (`L5240-5262`):
     - Enter: `tween(durationMillis = if (reduceMotion) 120 else 240, easing = if (reduceMotion) TaskBrainMotion.EaseOut else TaskBrainMotion.EaseDrawer)`.
     - Exit: `tween(durationMillis = if (reduceMotion) 90 else 180, easing = TaskBrainMotion.EaseOut)`. After `dragExtraOffsetPx.snapTo(0f); isRendered = false`, invoke `latestOnDismissFinished?.invoke()`.
   - Remove `var panelHeightPx by remember { mutableIntStateOf(1400) }` (`L5274`) and `.onSizeChanged { ... }` (`L5311`). Keep `val measuredHeightPx = remember { mutableFloatStateOf(0f) }` updated inside `graphicsLayer` (`measuredHeightPx.floatValue = size.height`) solely for scrim drag-fade linkage.
   - Update `Surface`'s `graphicsLayer` (`L5312-5317`) to:
     ```kotlin
     .graphicsLayer {
         val p = progress.value
         measuredHeightPx.floatValue = size.height
         if (reduceMotion) {
             translationY = 0f
             alpha = p.coerceIn(0f, 1f)
         } else {
             translationY = ((1f - p) * size.height) + dragExtraOffsetPx.value * p
             alpha = (p * 1.6f).coerceIn(0f, 1f)
         }
     }
     ```
   - Update the scrim's `drawBehind` (`L5287-5291`) to factor in `(1f - (dragExtraOffsetPx.value / measuredHeightPx.floatValue.coerceAtLeast(1f)).coerceIn(0f, 1f))` when `!reduceMotion`.
   - Upgrade the drag handle's `pointerInput` (`L5340-5375`) to use `VelocityTracker`, 1:1 downward tracking, upward `TaskBrainMotion.rubberband`, re-grab continuity (`dragExtraOffsetPx.stop(); rawDragY = dragExtraOffsetPx.value`), velocity+distance dismiss with upward flick-back cancellation (`vy < -220f`), and velocity-seeded spring-back (`dampingRatio = 0.84f, stiffness = 520f`).
   - Check whether `FastOutLinearInEasing` is referenced anywhere else in `ObsidianComponents.kt`; if not, remove its import (`L21`).
2. In `app/src/main/java/com/hemon/taskbrain/ui/screens/TagManageSheet.kt`:
   - Replace the manual `progress`, `scrim`, `Surface`, `panelHeightPx`, `BackHandler` (keep inner `BackHandler(enabled = visible && isManageMode) { isManageMode = false }`), and non-tracking drag handle (`L115-275`) with `ObsidianInWindowBottomSheet(visible = visible, onDismiss = { requestCloseAction(null) }, onDismissFinished = { ... }, containerColor = tokens.bgCanvas, fillMaxHeight = true, maxHeightFraction = 0.78f)`.
   - Remove unused imports (`Animatable`, `FastOutLinearInEasing`, `onSizeChanged`, `detectVerticalDragGestures`, `pointerInput`, `drawBehind`, `graphicsLayer`, `zIndex`, `mutableIntStateOf`, etc. — verify every import!).

## Boundaries

- Do NOT alter the inner content layout, tag CRUD logic, color picker, or `afterDismissActionState` deferred tag-selection semantics in `TagManageSheet.kt`.
- Do NOT touch `QuickCaptureSheet.kt`, `ManualTaskSheet.kt`, `ArchiveVaultSheet.kt`, or `SettingsScreen.kt` (they automatically inherit every improvement from `ObsidianInWindowBottomSheet`).
- Do NOT add new dependencies.
- If lines have drifted since commit `10f3818`, STOP and report.

## Verification

- **Mechanical**:
  ```powershell
  python "C:/Users/hemon/.gemini/antigravity/brain/fe279570-4e2f-448d-9321-492f2ccd6bbf/scratch/verify_weight_and_compile.py"
  ```
  Expected: `ALL CHECKS PASSED WITH 0 ERRORS!` and 0 occurrences of `FastOutLinearInEasing` across the entire repo.
- **Feel check** (Honor MagicOS 120Hz device):
  - Open and close `ManualTaskSheet`, `SettingsScreen` AI drawer, and `TagManageSheet`: confirm exit starts immediately brisk (zero ease-in hesitation) and shorter sheets never jump on first frame.
  - Grab the top drag handle of `TagManageSheet` and `ManualTaskSheet`: confirm 1:1 finger tracking downward, smooth progressive resistance upward (no hard wall), and scrim dims in lockstep.
  - Drag down past 72dp then flick upward before releasing: confirm the sheet cancels dismiss and springs cleanly back open.
  - Do a short fast downward flick (<56dp): confirm it dismisses smoothly from the release position straight off the bottom edge with no downward teleport.
  - Catch the sheet mid-spring-back and pull again: confirm zero jump back to top.
  - Enable Android "Remove animations": confirm sheets fade cleanly in place with zero vertical slide.
- **Done when**: Zero `FastOutLinearInEasing` remains in repo, `TagManageSheet` delegates to `ObsidianInWindowBottomSheet`, drag tracks 1:1 with velocity/rubberband/re-grab, `reduceMotion` fades in place, and static checks pass with 0 errors.
