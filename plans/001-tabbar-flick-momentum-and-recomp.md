# 001 — Fix DraggableFocusTabBar Flick Momentum Cancellation & Per-Frame Recomposition

- **Status**: DONE
- **Commit**: `10f3818`
- **Severity**: HIGH
- **Category**: Interruptibility (Cat. 4) & Performance (Cat. 5)
- **Estimated scope**: 1 file (`FocusScreen.kt`), ~45 lines changed

## Problem

`DraggableFocusTabBar` is hit 100+ times/day at the bottom of the main screen. It currently suffers from two feel-breaking defects:

1. **Flick momentum is cancelled on the next frame (`FocusScreen.kt:1509-1527` vs `1611-1635`)**:
   When a user flicks the pill and releases, `onDragEnd` sets `isDragging = false`, invokes `latestOnSelectTab(finalTab)`, and starts `sliderPos.animateTo(projected.toFloat(), spring(0.56f, 440f), initialVelocity = vxSlots.coerceIn(-12f, 12f))`. On the very next composition frame, `selectedTab` updates to `finalTab`, causing `LaunchedEffect(selectedTab)` to fire while `!isDragging` and call `sliderPos.animateTo(target, spring(0.58f, 430f))` with default `initialVelocity = 0f` — cancelling the velocity-seeded spring and killing release momentum.

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:1509-1527 — current */
    LaunchedEffect(selectedTab) {
        if (!isDragging) {
            lastHapticIdx = selectedTab.ordinal
            val target = selectedTab.ordinal.toFloat()
            if (kotlin.math.abs(sliderPos.value - target) > 0.005f) {
                if (reduceMotion) {
                    sliderPos.snapTo(target)
                } else {
                    sliderPos.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.58f,
                            stiffness = 430f
                        )
                    )
                }
            }
        }
    }
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:1611-1635 — current */
                        onDragEnd = {
                            val vxSlots = velocityTracker.calculateVelocity().x / slotWidthPx
                            val projected = (rawPos + vxSlots * 0.10f).roundToInt().coerceIn(0, count - 1)
                            isDragging = false
                            val finalTab = tabs[projected]
                            if (finalTab != latestSelectedTab) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                latestOnSelectTab(finalTab)
                            }
                            scope.launch {
                                if (reduceMotion) {
                                    sliderPos.snapTo(projected.toFloat())
                                } else {
                                    sliderPos.animateTo(
                                        targetValue = projected.toFloat(),
                                        animationSpec = spring(
                                            dampingRatio = 0.56f,
                                            stiffness = 440f
                                        ),
                                        initialVelocity = vxSlots.coerceIn(-12f, 12f)
                                    )
                                }
                            }
                        },
```

2. **Per-frame composition reads & hardcoded `120f` px (`FocusScreen.kt:1097-1102, 1469, 1530-1548, 1708`)**:
   `ListSectionContent` reads `tabCapsuleHintX by animateFloatAsState(...)` directly in composition and passes raw `Float` to `DraggableFocusTabBar`; `DraggableFocusTabBar` reads `jellyScaleX by`, `jellyScaleY by`, and `sliderPos.value` in composition (re-composing the entire tab bar at 120Hz on every drag/animation frame) and divides `externalHintX` by a density-hardcoded `120f` px on line `1547` (mismatched with `slotWidthPx` on line `1657`).

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:1097-1102 — current */
    val tabCapsuleHintX by animateFloatAsState(
        targetValue = if (reduceMotion || tabSwipeAccum == 0f) 0f
        else TaskBrainMotion.rubberband(tabSwipeAccum * 0.25f, tabHintMaxPx, constant = 0.55f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 560f),
        label = "tabCapsuleHintX"
    )
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:1530-1551 — current */
    val jellyScaleX by animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "tabJellyScaleX"
    )
    val jellyScaleY by animateFloatAsState(
        targetValue = if (isDragging && !reduceMotion) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 460f),
        label = "tabJellyScaleY"
    )

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                if (!reduceMotion) {
                    val rawPos = sliderPos.value
                    // 页面向右拖(externalHintX > 0)对应滑块向左壁推挤，反之对应向右壁推挤
                    val hintSlots = (-externalHintX / 120f).coerceIn(-0.32f, 0.32f)
```

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:1707-1710 — current */
                tabs.forEachIndexed { idx, tab ->
                    val proximity = (1f - kotlin.math.abs(sliderPos.value - idx)).coerceIn(0f, 1f)
                    val active = idx == selectedTab.ordinal || proximity > 0.55f
```

## Target

1. **Preserve release velocity (`vxSlots`)**: Track `var dragCommittedTab by remember { mutableStateOf<FocusTab?>(null) }` inside `DraggableFocusTabBar`. In `onDragEnd`, set `dragCommittedTab = finalTab` before calling `latestOnSelectTab(finalTab)` and launching the velocity-seeded `sliderPos.animateTo(...)`. In `LaunchedEffect(selectedTab)`, if `dragCommittedTab == selectedTab`, clear `dragCommittedTab = null` and return without restarting `sliderPos.animateTo`. Clear `dragCommittedTab = null` on tap or `onDragStart`.
2. **Deferred GPU-only state reads**:
   - In `ListSectionContent`, change `val tabCapsuleHintX by animateFloatAsState(...)` to `val tabCapsuleHintXState = animateFloatAsState(...)`, read `tabCapsuleHintXState.value` inside the tab stage's `graphicsLayer` (`L1449`), and pass `externalHintXProvider: () -> Float = { tabCapsuleHintXState.value }` to `DraggableFocusTabBar`.
   - In `DraggableFocusTabBar`, change `jellyScaleX` / `jellyScaleY` to `State<Float>` (`val jellyScaleXState = ...`, `val jellyScaleYState = ...`) and read `.value` only inside `graphicsLayer`.
   - Replace `val proximity = (1f - abs(sliderPos.value - idx))` in composition with a `remember(count) { derivedStateOf { sliderPos.value.roundToInt().coerceIn(0, count - 1) } }` active-index state so the text row recomposes at most once when crossing a slot midpoint instead of 120 times/sec.
   - Replace hardcoded `120f` at `L1547` with `(size.width / count.toFloat()).coerceAtLeast(1f)` inside the outer `graphicsLayer` (which already receives `size.width` in pixels).
3. **Preserve intentional boundary liquid-squeeze physics**: Keep the wall-anchored `TransformOrigin(0f/1f, 0.5f)` squash-and-stretch (`scaleX >= 0.76f`, `scaleY <= 1.10f`) and sympathetic outer-track squeeze unchanged.

## Repo conventions to follow

- Defer animation state reads to `graphicsLayer` using `State<Float>` objects instead of `by` delegates (see exemplar `ObsidianComponents.kt:293-318`, where `Modifier.bounceClick` declares `val scaleXState = animateFloatAsState(...)` and reads `scaleXState.value` inside `.graphicsLayer {}`).
- Use `TaskBrainMotion.rubberband(...)` from `ObsidianComponents.kt:256-259`.
- Keep `rememberReduceMotion()` / `reduceMotion` gating intact.

## Steps

1. In `app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt` (`ListSectionContent`, lines `1097-1102`, `1449`, `1469`):
   - Rename `val tabCapsuleHintX by animateFloatAsState(...)` to `val tabCapsuleHintXState = animateFloatAsState(...)`.
   - At line `1449` inside `.graphicsLayer`, read `tabCapsuleHintXState.value * 0.85f`.
   - At line `1469`, pass `externalHintXProvider = { tabCapsuleHintXState.value }` to `DraggableFocusTabBar`.
2. In `FocusScreen.kt` (`DraggableFocusTabBar` signature around `L1490-1508`):
   - Change parameter `externalHintX: Float = 0f` to `externalHintXProvider: () -> Float = { 0f }`.
   - Add `var dragCommittedTab by remember { mutableStateOf<FocusTab?>(null) }`.
3. In `FocusScreen.kt` (`LaunchedEffect(selectedTab)`, `L1509-1527`):
   - When `dragCommittedTab == selectedTab`, set `dragCommittedTab = null`, update `lastHapticIdx = selectedTab.ordinal`, and skip `sliderPos.animateTo(...)` so the velocity-seeded spring from `onDragEnd` finishes uninterrupted.
4. In `FocusScreen.kt` (`L1530-1556`):
   - Change `jellyScaleX` / `jellyScaleY` to `jellyScaleXState` / `jellyScaleYState` (no `by`) and read `.value` inside the pill's `graphicsLayer` (`L1681-1682`).
   - Inside the outer `BoxWithConstraints` `.graphicsLayer` (`L1544-1559`), read `val extHint = externalHintXProvider()` and compute `val slotW = (size.width / count.toFloat()).coerceAtLeast(1f)` and `val hintSlots = (-extHint / slotW).coerceIn(-0.32f, 0.32f)`.
   - Inside the inner pill's `.graphicsLayer` (`L1657`), read `val extHint = externalHintXProvider()` instead of `externalHintX`.
5. In `FocusScreen.kt` (`onDragStart` / `onDragEnd` / `onDragCancel`, `L1580-1645`):
   - On `onDragStart`: reset `dragCommittedTab = null`.
   - On `onDragEnd`: set `dragCommittedTab = finalTab` right before `latestOnSelectTab(finalTab)` (and only if `finalTab != latestSelectedTab`), then launch `sliderPos.animateTo(..., initialVelocity = vxSlots.coerceIn(-12f, 12f))`.
   - On `onDragCancel`: reset `dragCommittedTab = null`.
6. In `FocusScreen.kt` (`L1705-1725`):
   - Compute `val visualActiveIdx by remember(count) { derivedStateOf { sliderPos.value.roundToInt().coerceIn(0, count - 1) } }` above `tabs.forEachIndexed`.
   - Set `val active = if (isDragging) idx == visualActiveIdx else (idx == selectedTab.ordinal || idx == visualActiveIdx)`.
   - In the tab `.clickable` handler (`L1720`), reset `dragCommittedTab = null` before `onSelectTab(tab)`.

## Boundaries

- Do NOT modify the wall-anchored volume-conserving liquid-squeeze formula (`L1665-1677`) or the sympathetic outer-track squeeze (`L1553-1555`) — these are explicitly requested by the user.
- Do NOT touch `TopSection` / search bar / `SelectableTaskWrapper` in this plan (covered by Plans `003` and `005`).
- Do NOT add new dependencies or change `DraggableFocusTabBar`'s visual styling/dimensions.
- If lines in `FocusScreen.kt` have drifted since commit `10f3818`, STOP and report before editing.

## Verification

- **Mechanical** (no local Gradle in this repo; run Python static verifier):
  ```powershell
  python "C:/Users/hemon/.gemini/antigravity/brain/fe279570-4e2f-448d-9321-492f2ccd6bbf/scratch/verify_weight_and_compile.py"
  ```
  Expected: `ALL CHECKS PASSED WITH 0 ERRORS!` (0 balance errors, 0 enum errors, 0 signature mismatches, 0 unused imports).
- **Feel check** (on Honor MagicOS 120Hz device after cloud APK install):
  - Flick the bottom tab pill quickly from `今日` → `已完` and release mid-way: confirm the pill carries your flick velocity smoothly into `已完` with NO mid-flight stutter or velocity brake.
  - Flick gently vs. fast from `今日` → `全部`: confirm fast flick lands noticeably snappier than slow release.
  - Drag hard into the left/right edges and swipe the page rightward on `今日`: confirm the wall-anchored liquid-squeeze and outer track squeeze remain smooth and unclipped at 120Hz.
  - Enable Android Developer Options → "Profile HWUI rendering" / Layout Inspector recomposition counter and drag the pill back and forth: confirm the tab bar text slots recompose only when crossing a tab boundary, not every frame.
- **Done when**: `onDragEnd`'s `initialVelocity` spring completes without interruption from `LaunchedEffect(selectedTab)`, zero per-frame `by` animation reads remain in `DraggableFocusTabBar`, `120f` is replaced by `size.width / count`, and static checks pass with 0 errors.
