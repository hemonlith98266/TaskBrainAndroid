# 005 — Fix Drag-to-Reorder Drop Teleport, Per-Frame Sibling Recomposition & Missing Reduced Motion

- **Status**: DONE
- **Commit**: `10f3818`
- **Severity**: HIGH
- **Category**: Interruptibility (Cat. 4), Physicality (Cat. 3), Performance (Cat. 5), Accessibility (Cat. 6)
- **Estimated scope**: 1 file (`FocusScreen.kt`), ~75 lines changed

## Problem

Long-press drag-to-reorder in `FocusScreen.kt` (`L2329-2361` & `L2925-2984`) has three verified defects:

1. **Drop & cancel teleport (`FocusScreen.kt:2345-2361` & `L2976`)**:
   Both `onDragEnd` and `onDragCancel` synchronously reset `draggingTaskId = null` and `dragOffsetY = 0f` immediately after firing async `onReorderTask(...)`. Because `SelectableTaskWrapper` computes `translationY = if (isDragging) dragOffsetYProvider() else animatedDisplacementY`, cancelling snaps the lifted card from `dragOffsetY` to `0f` in 1 frame with zero settle spring, and dropping onto a new slot makes the card jump back to its old slot while Room writes asynchronously, then jump a second time 1–3 frames later when the reordered Flow emits!

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:2345-2362 — current */
                                onReorderTask(item.task.id, aboveId, belowId)
                            }
                            draggingTaskId = null
                            dragOriginIndex = -1
                            dragHoverIndex = -1
                            dragOffsetY = 0f
                            draggedItemStepPx = 0f
                            dragStartedFromNormalMode = false
                            if (shouldExitSelection) { onExitMultiSelect() }
                        },
                        onDragCancel = {
                            val shouldExitSelection = dragStartedFromNormalMode
                            draggingTaskId = null
                            dragOriginIndex = -1
                            dragHoverIndex = -1
                            dragOffsetY = 0f
                            draggedItemStepPx = 0f
                            dragStartedFromNormalMode = false
                            if (shouldExitSelection) { onExitMultiSelect() }
                        }
```

2. **Per-frame composition reads recompose every visible sibling card (`FocusScreen.kt:2938-2956`)**:
   Despite the comment at `L2975` claiming zero recomposition, `liftScale by`, `dimAlpha by`, and `animatedDisplacementY by` are delegated directly into composition scope, recomposing every visible `SelectableTaskWrapper` in the `LazyColumn` on every animation frame during drag. Also `dimAlpha` uses bare `tween(durationMillis = 140)` (default `FastOutSlowInEasing`).

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:2938-2967 — current */
    val liftScale by animateFloatAsState(
        targetValue = when {
            isDragging -> 1.032f
            isOtherDragging -> 0.992f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 460f),
        label = "dragLiftScale"
    )
    val dimAlpha by animateFloatAsState(
        targetValue = if (isOtherDragging) 0.82f else 1f,
        animationSpec = tween(durationMillis = 140),
        label = "dragDimAlpha"
    )
    val animatedDisplacementY by animateFloatAsState(
        targetValue = targetDisplacementY,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 440f),
        label = "dragSqueezeDisplacement"
    )
    // 仅在拖拽中启用原生满刷极光流光相位（纯绘制层驱动，零重组且与 120Hz/144Hz+ 手指跟手同频）
    val flowPhaseState = if (isDragging) {
        rememberInfiniteTransition(label = "dragAuroraFlow").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dragAuroraPhase"
        )
    } else null
```

3. **Zero `LocalReduceMotion` handling (`FocusScreen.kt:2938-2967`)**:
   Under system reduced motion, the 2s infinite aurora sweep gradient, `1.032x` lift scale spring, and full-distance sibling displacement springs still run unconditionally.

## Target

1. **Smooth spring settle on release & cancel (zero double-flash)**:
   - Hold a `settlingTaskId` and `settlingOffsetY = remember { Animatable(0f) }` (or per-item `settleOffset = remember { Animatable(0f) }` inside `SelectableTaskWrapper`):
     - On `onDragCancel` (or drop on the same slot `target == actualOrigin`): seed `settlingTaskId = item.task.id`, snap `settlingOffsetY` to `dragOffsetY`, clear active drag state, and animate `settlingOffsetY` smoothly to `0f` via `spring(dampingRatio = 0.84f, stiffness = 480f)` (or `snapTo(0f)` if `reduceMotion`).
     - On reorder commit (`target != actualOrigin`): compute the exact residual visual offset relative to the target slot `val residualOffset = dragOffsetY - (target - actualOrigin) * draggedItemStepPx`. Apply an immediate optimistic local visual order override (`pendingReorderIds: List<Long>?` cleared automatically via `LaunchedEffect(orderedTicketList)` once Room emits the updated order, with a `350ms` safety timeout) AND animate `settlingOffsetY` from `residualOffset` → `0f` via `spring(dampingRatio = 0.84f, stiffness = 480f)`! This eliminates both the pre-Room snap-back and the post-Room double-flash.
2. **True GPU-only deferred reads inside `SelectableTaskWrapper`**:
   - Change `liftScale`, `dimAlpha`, and `animatedDisplacementY` from `by` delegates to `State<Float>` (`liftScaleState`, `dimAlphaState`, `animatedDisplacementYState`) and read `.value` exclusively inside `.graphicsLayer { ... }`.
   - Pass `easing = TaskBrainMotion.EaseOut` and `TaskBrainMotion.MICRO_MS` (`160`) to `dimAlphaState`'s `tween`.
3. **Full `LocalReduceMotion` support**:
   - Read `val reduceMotion = rememberReduceMotion()` in `SelectableTaskWrapper`.
   - When `reduceMotion`: keep `liftScaleState` at `1f` (use `dimAlphaState` + crisp border/shadow contrast to communicate active drag), snap `animatedDisplacementYState` without bouncy spring (`tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)`), and set `flowPhaseState = null` (disable the 2s infinite aurora sweep).

## Repo conventions to follow

- `rememberReduceMotion()` and `TaskBrainMotion.EaseOut` / `TaskBrainMotion.PRESS_MS` / `TaskBrainMotion.MICRO_MS` live in `ObsidianComponents.kt:239-265`.
- `Modifier.bounceClick` (`ObsidianComponents.kt:287-318`) demonstrates `State<Float>` deferred reads inside `graphicsLayer`.

## Steps

1. In `app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt` (inside `FocusTabTaskList`, around `L2120-2375`):
   - Add `var settlingTaskId by remember { mutableStateOf<Long?>(null) }`, `val settlingOffsetY = remember { Animatable(0f) }`, `var pendingOrderedIds by remember { mutableStateOf<List<Long>?>(null) }`, and a `val reorderScope = rememberCoroutineScope()`.
   - Derive `val displayTicketList = remember(orderedTicketList, pendingOrderedIds)` that reorders `orderedTicketList` by `pendingOrderedIds` while waiting for Room to emit the new weights. Clear `pendingOrderedIds = null` in `LaunchedEffect(orderedTicketList)` whenever `orderedTicketList.map { it.task.id } == pendingOrderedIds` (and include a `delay(400L); pendingOrderedIds = null` safety fallback inside the commit coroutine).
   - On `onDragStart`: cancel any running settle (`settlingTaskId = null`; `reorderScope.launch { settlingOffsetY.snapTo(0f) }`).
   - On `onDragEnd`:
     - If `target != actualOrigin`: set `pendingOrderedIds = finalOrder`, call `onReorderTask(item.task.id, aboveId, belowId)`, compute `val residual = dragOffsetY - (target - actualOrigin) * draggedItemStepPx`, launch settle animation on `settlingTaskId = item.task.id` from `residual` → `0f` (`spring(dampingRatio = 0.84f, stiffness = 480f)`, or instant `0f` when `reduceMotion`).
     - If `target == actualOrigin`: launch settle animation on `settlingTaskId = item.task.id` from `dragOffsetY` → `0f` via the same spring.
   - On `onDragCancel`: launch settle animation on `settlingTaskId = item.task.id` from `dragOffsetY` → `0f`.
   - Pass `isSettling = settlingTaskId == item.task.id` and `settleOffsetYProvider = { settlingOffsetY.value }` to `SelectableTaskWrapper`.
2. In `SelectableTaskWrapper` (`FocusScreen.kt:2910-2995`):
   - Add `isSettling: Boolean = false` and `settleOffsetYProvider: () -> Float = { 0f }`.
   - Read `val reduceMotion = rememberReduceMotion()`.
   - Replace `val liftScale by`, `val dimAlpha by`, `val animatedDisplacementY by` with `State<Float>` variables (`liftScaleState`, `dimAlphaState`, `animatedDisplacementYState`):
     - `liftScaleState`: target `1f` when `reduceMotion`, else `1.032f / 0.992f / 1f`.
     - `dimAlphaState`: `tween(durationMillis = TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut)`.
     - `animatedDisplacementYState`: `if (reduceMotion) tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut) else spring(dampingRatio = 0.82f, stiffness = 440f)`.
   - Gate `flowPhaseState` on `if (isDragging && !reduceMotion)`.
   - Inside `.graphicsLayer { ... }`:
     ```kotlin
     translationY = when {
         isDragging -> dragOffsetYProvider()
         isSettling -> settleOffsetYProvider()
         else -> animatedDisplacementYState.value
     }
     scaleX = liftScaleState.value
     scaleY = liftScaleState.value
     alpha = dimAlphaState.value
     shadowElevation = if (isDragging || isSettling) 20.dp.toPx() else 0f
     ```
   - Ensure `zIndex(if (isDragging) 12f else if (isSettling) 10f else 0f)` keeps the settling card above siblings until settled.

## Boundaries

- Do NOT modify `TaskRepository.reorderTaskWithAutoRecalc(...)` or Room weight recalculation logic.
- Do NOT touch `DraggableFocusTabBar` (Plan `001`) or `CustomizableTaskTicketCard` swipe logic (Plan `004`).
- Do NOT add new dependencies.
- If lines have drifted since commit `10f3818`, STOP and report.

## Verification

- **Mechanical**:
  ```powershell
  python "C:/Users/hemon/.gemini/antigravity/brain/fe279570-4e2f-448d-9321-492f2ccd6bbf/scratch/verify_weight_and_compile.py"
  ```
  Expected: `ALL CHECKS PASSED WITH 0 ERRORS!`.
- **Feel check** (Honor MagicOS 120Hz device):
  - Long-press a task card, drag it down 2 slots, and release: confirm the card springs smoothly into its new slot from its exact release position with **zero** jump-back or double-flash while Room updates.
  - Long-press, drag half a slot without switching positions, and cancel/release: confirm smooth spring-back to origin instead of a 1-frame teleport.
  - Enable Android "Remove animations" and drag-reorder a card: confirm no 2s glowing aurora sweep or scale bounce runs, while visual highlight and drop work cleanly.
- **Done when**: Drop and cancel settle smoothly with zero double-flash, all 3 animation states in `SelectableTaskWrapper` are read exclusively inside `graphicsLayer`, `LocalReduceMotion` gates scale & infinite aurora sweep, and static checks pass with 0 errors.
