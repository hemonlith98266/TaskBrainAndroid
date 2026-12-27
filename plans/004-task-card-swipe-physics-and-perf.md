# 004 — Fix Task Card Swipe Fly-Out Distance, Velocity Handoff, Reverse-Flick Cancel & 120Hz Recomposition

- **Status**: DONE
- **Commit**: `10f3818`
- **Severity**: HIGH
- **Category**: Physicality & Origin (Cat. 3), Interruptibility (Cat. 4), Performance (Cat. 5), Easing & Duration (Cat. 2)
- **Estimated scope**: 1 file (`ObsidianComponents.kt`), ~150 lines changed across `MetallicSpotlightTaskCard` & `CustomizableTaskTicketCard`

## Problem

Task cards are the highest-frequency interactive surface in the app (100+ interactions/day). Both `MetallicSpotlightTaskCard` (`ObsidianComponents.kt:1776-2010`) and `CustomizableTaskTicketCard` (`ObsidianComponents.kt:2660-3060`) have four verified defects:

1. **Hardcoded `560f` px fly-out target stalls mid-screen (`ObsidianComponents.kt:1943, 1964, 1990` & `2752, 2767, 2782, 2801`)**:
   On 1080–1440px displays (e.g., Honor MagicOS), `560px` is under half the card width. Cards stop mid-screen while `MetallicSpotlightTaskCard` stays 100% opaque (no `tearAlpha`), and every fly-out uses bare `tween(200)` / `tween(220)` (default `FastOutSlowInEasing`, causing visible deceleration/hesitation right after release and discarding finger velocity `vx`).

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt:1942-1949 — current */
                                        scope.launch {
                                            swipeOffsetX.animateTo(560f, tween(200))
                                            latestOnDone()
                                            // 安全复位兜底：若卡片未立即移出组合（如周期任务或撤销），防止永久停留在屏外
                                            delay(450L)
                                            swipeOffsetX.snapTo(0f)
                                            isSwipingDone = false
                                        }
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt:2751-2759 — current */
        scope.launch {
            launch { swipeOffsetX.animateTo(560f, tween(220)) }
            tearAlpha.animateTo(0f, tween(200))
            latestOnDone()
            delay(450L)
            swipeOffsetX.snapTo(0f)
            tearAlpha.snapTo(1f)
            isCompleting = false
        }
```

2. **Missing velocity / reverse-flick-back cancellation & hard-stopped boundary (`ObsidianComponents.kt:1848-2010` & `3028-3044`)**:
   - `MetallicSpotlightTaskCard` has no `VelocityTracker` (distance-only `>= swipeThresholdPx`), hard-clamps non-wheel drag via `.coerceIn(0f, swipeThresholdPx * 1.45f)` (`L1915`) instead of `TaskBrainMotion.rubberband`, and drops `initialVelocity` on all 4 snap-back springs (`L1974, 1999, 2004, 2009`).
   - `CustomizableTaskTicketCard` (`L3033-3043`) evaluates `currentX >= tearThresholdPx || (...)` **without** checking whether the user flicked back toward rest (`vx < -220f` on right-swipe, or `vx > 220f` on left-swipe), so a drag past threshold followed by a fast cancel-flick still falsely completes or deletes the task!

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt:3033-3043 — current */
                                    when {
                                        isTodo && enableRightSwipe && (currentX >= tearThresholdPx || (currentX > deadZonePx && projectedX >= tearThresholdPx * 1.15f)) ->
                                            triggerTearComplete()
```

3. **Per-frame 120Hz composition reads & pointer-loop `scope.launch` churn (`ObsidianComponents.kt:1776-1830, 1897-1925, 2822-2916, 2986-3021`)**:
   Both cards read `swipeOffsetX.value` in composition scope (`.zIndex`, `if (swipeOffsetX.value > 12f)`, `.background(alpha = ...)`, `bloomProgress`), forcing full card + swipe-backdrop recomposition on every single touch frame, while calling `scope.launch { swipeOffsetX.snapTo(...) }` inside the `while (true)` pointer loop.
4. **Layout-thrashing `animateDpAsState` padding on card focus (`ObsidianComponents.kt:2660-2671, 2821, 3135-3136`)**:
   `CustomizableTaskTicketCard` animates `pyramidSideInset` and `pyramidVerticalPad` via `animateDpAsState` into `.padding(...)`, triggering full `LazyColumn` relayout on every frame when expanding/collapsing focus.

## Target

1. **Element-relative fly-out off the screen edge (`size.width`)**:
   - Capture card pixel width inside `graphicsLayer` (`cardWidthPx.floatValue = size.width`) and compute `val flyTargetPx = (cardWidthPx.floatValue.takeIf { it > 1f } ?: 1080f) * 1.15f`.
   - Fly out using `TaskBrainMotion.EaseOut` (`tween(durationMillis = if (reduceMotion) 120 else 200, easing = TaskBrainMotion.EaseOut)`) or a critically damped spring seeded with release `vx` (`spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 460f)` with `initialVelocity = vx`), paired with `tearAlpha.animateTo(0f, tween(if (reduceMotion) 110 else 180, easing = TaskBrainMotion.EaseOut))` on **both** `CustomizableTaskTicketCard` AND `MetallicSpotlightTaskCard` (add `tearAlpha = remember(task.id, task.status) { Animatable(1f) }` to `MetallicSpotlightTaskCard`).
2. **Velocity + reverse-flick cancel + rising-friction boundaries**:
   - Add `VelocityTracker` to `MetallicSpotlightTaskCard` matching `CustomizableTaskTicketCard`, replace `.coerceIn(0f, swipeThresholdPx * 1.45f)` (`L1915`) with `TaskBrainMotion.rubberband(absRaw - swipeThresholdPx, rubberDim)`, and pass `initialVelocity = vx` to snap-back springs (`spring(dampingRatio = 0.72f, stiffness = 460f)` — unified token `TaskBrainMotion.SwipeSnapSpring`).
   - On **both** cards, add explicit reverse-flick cancellation before committing:
     - Right-swipe commit requires `vx >= -220f` AND `(currentX >= tearThresholdPx || (currentX > deadZonePx && vx > 110f && projectedX >= tearThresholdPx * 1.15f))`.
     - Left-swipe (non-wheel) commit requires `vx <= 220f` AND `(currentX <= -tearThresholdPx || (currentX < -deadZonePx && vx < -110f && projectedX <= -tearThresholdPx * 1.15f))`.
   - Add `val SwipeSnapSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 460f)` to `TaskBrainMotion` (`L239-260`) to replace the 7 duplicated near-identical snap-back springs (`0.62f–0.72f`, `440f–480f`).
3. **Eliminate 120Hz swipe recompositions**:
   - In both cards, derive coarse discrete state via `remember { derivedStateOf { ... } }` for mounting the swipe backdrop (`val swipeBackdropMode by remember { derivedStateOf { when { swipeOffsetX.value > 12f -> 1; swipeOffsetX.value < -12f -> -1; else -> 0 } } }`) and threshold label (`val pastThreshold by remember { derivedStateOf { abs(swipeOffsetX.value) >= tearThresholdPx } }`), so the card recomposes at most 2 times across an entire swipe instead of 120 times/sec.
   - Drive the swipe backdrop tint inside `.drawBehind { ... }` (reading `swipeOffsetX.value` in draw phase) instead of `.background(color.copy(alpha = ...))` in composition.
   - Change `focusAlpha`, `wheelTiltDeg`, `wheelShiftY` from `by animateFloatAsState(...)` to `val focusAlphaState = animateFloatAsState(...)` and read `.value` inside `graphicsLayer`.
   - Pass `progressProvider: () -> Float` to `LeftSwipeThumbWheelOverlay` so wheel bloom reads `swipeOffsetX.value` in `graphicsLayer` instead of recomposing `LeftSwipeThumbWheelOverlay` every frame.
   - Use `swipeOffsetX.snapTo(...)` via a single `MutableFloatState` or `coroutineScope` without spamming overlapping `launch` jobs, or keep a single `var activeSnapJob: Job?` / `Channel` — simplest idiomatic Compose: keep `val dragVisualX = remember { mutableFloatStateOf(0f) }` during active drag (zero coroutines per move!), read `if (isActivelyDragging) dragVisualX.floatValue else swipeOffsetX.value` inside `graphicsLayer`, and sync `swipeOffsetX.snapTo(dragVisualX.floatValue)` once on release before `animateTo(...)`!
4. **Replace `pyramidSideInset` layout padding animation (`CustomizableTaskTicketCard:2660-2671, 2821`)**:
   - Keep `pyramidVerticalPad` static (or snapped without `animateDpAsState` per-frame relayout) and apply horizontal inverted-pyramid narrowing via `graphicsLayer { scaleX = ... }` (with `TransformOrigin.Center`, e.g. `0.94f + pyramidWeightFactor * 0.06f` animated smoothly with `State<Float>` in GPU layer) instead of animating `.padding(horizontal = pyramidSideInset)` across `LazyColumn` layout! Also gate pyramid & swipe `rotationZ` under `reduceMotion`.

## Repo conventions to follow

- `TaskBrainMotion` tokens & `projectMomentum` / `rubberband` live in `ObsidianComponents.kt:239-260`.
- `Modifier.bounceClick` (`ObsidianComponents.kt:287-318`) demonstrates zero-recomposition `State<Float>` reads inside `graphicsLayer`.
- `ObsidianInWindowBottomSheet` scrim (`ObsidianComponents.kt:5287`) demonstrates `.drawBehind` animation reads.

## Steps

1. In `app/src/main/java/com/hemon/taskbrain/ui/components/ObsidianComponents.kt`:
   - In `TaskBrainMotion` (`L239-260`), add `val SwipeSnapSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 460f)`.
2. Refactor `LeftSwipeThumbWheelOverlay` (`L2510-2615`):
   - Add `progressProvider: () -> Float` (or overload / update its 2 callers in `ObsidianComponents.kt` at `L1809` and `L2851`) and read `progressProvider()` inside `graphicsLayer` rather than taking a composition-phase `Float`; also check `rememberReduceMotion()` to drop `18.dp` slide/squeeze when reduced motion is enabled.
3. Refactor `MetallicSpotlightTaskCard` (`L1695-2025`):
   - Add `tearAlpha = remember(task.id, task.status) { Animatable(1f) }`, `cardWidthPx = remember { mutableFloatStateOf(0f) }`, `isDraggingSwipe`, and `dragVisualX = remember { mutableFloatStateOf(0f) }`.
   - Convert `focusAlpha`, `wheelTiltDeg`, `wheelShiftY` from `by` delegates to `State<Float>` read inside `graphicsLayer` (and gate `wheelTiltDeg`/`wheelShiftY`/`rotationZ` on `!reduceMotion`).
   - Add `VelocityTracker` to the gesture loop, write `dragVisualX.floatValue` directly on pointer move (0 coroutines per move), replace hard clamp `L1915` with `TaskBrainMotion.rubberband`, add reverse-flick cancellation (`vx >= -220f` / `vx <= 220f`), fly out to `±(cardWidthPx.floatValue * 1.15f)` with `TaskBrainMotion.EaseOut` + `tearAlpha.animateTo(0f, ...)`, and snap back with `TaskBrainMotion.SwipeSnapSpring` + `initialVelocity = vx`.
   - Replace composition-phase `swipeOffsetX.value` checks (`L1776-1830`) with `derivedStateOf` coarse mode + `.drawBehind` tint.
4. Refactor `CustomizableTaskTicketCard` (`L2660-3150`):
   - Apply the exact same `cardWidthPx * 1.15f` fly-out (`TaskBrainMotion.EaseOut`, seeded with `vx` via spring or `EaseOut` tween), `dragVisualX` zero-coroutine tracking, reverse-flick cancellation (`vx >= -220f` / `vx <= 220f`), `TaskBrainMotion.SwipeSnapSpring`, `derivedStateOf` swipe backdrop mode + `.drawBehind` tint, and `State<Float>` deferred `graphicsLayer` reads (`focusAlphaState`, `wheelTiltDegState`, `wheelShiftYState`).
   - Replace `.padding(horizontal = pyramidSideInset)` (`L2821`) with GPU-only `graphicsLayer` `scaleX` (`1f - (1f - pyramidWeightFactor) * 0.055f`, gated by `!reduceMotion`), and remove per-frame `animateDpAsState` relayout on `pyramidVerticalPad` (use crisp static/instant padding or `expandVertically` only inside the focus reveal).
   - Unify `MetallicSpotlightTaskCard` expand transition (`L2247-2251`) to match `CustomizableTaskTicketCard` (`L3278`: `expandVertically(tween(200, easing = TaskBrainMotion.EaseOut)) + fadeIn(tween(140, easing = TaskBrainMotion.EaseOut))`, fade-only under `reduceMotion`).

## Boundaries

- Preserve the intentional liquid-reveal pop on `LeftSwipeThumbWheelOverlay` and the 3-slot vertical thumb wheel selection UX (`wheelEngagePx`, `wheelVerticalStepPx`, haptics).
- Do NOT alter card data props, quick-action buttons, or task completion/defer business logic.
- Do NOT touch `FocusScreen.kt` or `MainActivity.kt` in this plan.
- If lines have drifted since commit `10f3818`, STOP and report.

## Verification

- **Mechanical**:
  ```powershell
  python "C:/Users/hemon/.gemini/antigravity/brain/fe279570-4e2f-448d-9321-492f2ccd6bbf/scratch/verify_weight_and_compile.py"
  ```
  Expected: `ALL CHECKS PASSED WITH 0 ERRORS!` and 0 occurrences of `560f` in `ObsidianComponents.kt`.
- **Feel check** (Honor MagicOS 120Hz device):
  - Right-swipe both a spotlight card and a normal ticket card to complete: confirm the card travels completely off the right screen edge while smoothly fading out (never stalling mid-screen).
  - Drag a card past the right-swipe threshold, then quickly flick back left before releasing: confirm the action **cancels** and snaps back cleanly carrying your flick velocity.
  - Drag left past the wheel limit on both spotlight and normal cards: confirm smooth progressive rubber-band resistance (never a hard stop).
  - Tap cards to expand/collapse focus repeatedly while watching HWUI Profile bars: confirm zero red/orange frame spikes from `LazyColumn` padding relayouts and identical expand feel between spotlight and regular cards.
- **Done when**: Both cards fly completely off-screen (`cardWidthPx * 1.15f`) with fade & velocity handoff, reverse-flick cancels reliably, zero `swipeOffsetX.value` composition reads or per-move `scope.launch` remain, `pyramidSideInset` no longer relayouts `LazyColumn`, and static checks pass with 0 errors.
