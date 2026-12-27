# 003 — Fix Search Bar Layout Thrash, Calendar Header Reverse Slide & Symmetric Tab Crossfade

- **Status**: DONE
- **Commit**: `10f3818`
- **Severity**: HIGH
- **Category**: Easing & Duration (Cat. 2), Physicality & Origin (Cat. 3), Performance (Cat. 5), Accessibility (Cat. 6), Cohesion & Tokens (Cat. 7)
- **Estimated scope**: 1 file (`FocusScreen.kt`), ~40 lines changed

## Problem

Three closely related navigation/chrome transitions at the top of `FocusScreen.kt` break responsiveness and spatial clarity:

1. **Search bar uses bare `AnimatedVisibility` (`FocusScreen.kt:529-545`)**:
   Inside the root `Column`, bare `AnimatedVisibility(visible = searchActive)` defaults to `expandVertically()` + `fadeIn()` / `shrinkVertically()` + `fadeOut()` with Compose's default `spring(stiffness = Spring.StiffnessMediumLow)` (`400f`, settling >300ms with symmetric enter/exit timing), forcing full re-measure/re-layout of the entire `Box(weight(1f))` task list & calendar below every frame and completely ignoring `reduceMotion` (already in scope at `L423`).

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:529-545 — current */
            AnimatedVisibility(visible = searchActive) {
                ObsidianTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = "搜标题、动作、备注、子步骤或 #标签...",
                    ...
                )
            }
```

2. **Header title slides opposite to the List ↔ Calendar page transition (`FocusScreen.kt:465-479` vs `L606`)**:
   The top segmented switcher puts "清单" on the left (`index 0`) and "日历" on the right (`index 1`), and `CalendarSectionContent` slides in from the **right** (`+20dp → 0`). Yet `headerTitleKey` maps Calendar to `-1` (smaller than List tabs `0/1/2`), making `dir = -1` and sliding the "日历" heading in from the **left** — directly opposing the viewport motion. Also, the `reduceMotion` branch uses untokenized `tween(120)` / `tween(90)` with default `FastOutSlowInEasing`.

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:465-479 — current */
                val headerTitleKey = if (topSection == TopSection.CALENDAR) -1 else selectedTab.ordinal
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    AnimatedContent(
                        targetState = headerTitleKey,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                            } else {
                                val dir = if (targetState > initialState) 1 else -1
                                (fadeIn(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) +
                                    slideInHorizontally(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut)) { it * dir / 6 }) togetherWith
                                    (fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) +
                                        slideOutHorizontally(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut)) { -it * dir / 6 })
                            }
                        },
```

3. **Symmetric 180ms enter/exit on `TopSection` and `FocusTab` stages causes mid-transition double-exposure (`FocusScreen.kt:548-558`, `L1374-1398`)**:
   Both entering and exiting tabs animate alpha over `TaskBrainMotion.TAB_ENTER_MS` (`180ms`), ignoring the repo's own `TaskBrainMotion.TAB_EXIT_MS` (`110ms`). At `t = 90ms`, dense task cards overlap with the next tab's cards or 42-cell calendar at ~50% alpha each.

```kotlin
/* app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt:1381-1388 — current */
                    val tabAlphaState = tabTransition.animateFloat(
                        transitionSpec = {
                            tween(
                                durationMillis = if (reduceMotion) 100 else TaskBrainMotion.TAB_ENTER_MS,
                                easing = TaskBrainMotion.EaseOut
                            )
                        },
                        label = "tabAlpha_${tab.name}"
                    ) { target -> if (target == tab) 1f else 0f }
```

## Target

1. **Search bar (`L529-545`)**:
   - Use explicit asymmetric `TaskBrainMotion.EaseOut` transitions (`enter = 180ms`, `exit = 110ms`):
     - When `reduceMotion`: `enter = fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut))`, `exit = fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))`.
     - Otherwise: `enter = expandVertically(tween(TaskBrainMotion.TAB_ENTER_MS, easing = TaskBrainMotion.EaseOut), expandFrom = Alignment.Top) + fadeIn(tween(TaskBrainMotion.MICRO_MS, easing = TaskBrainMotion.EaseOut))`, `exit = shrinkVertically(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut), shrinkTowards = Alignment.Top) + fadeOut(tween(90, easing = TaskBrainMotion.EaseOut))`.
2. **Header title direction (`L465-486`)**:
   - Change `headerTitleKey = if (topSection == TopSection.CALENDAR) 3 else selectedTab.ordinal` (and update `when (key)` branch `-1 -> "日历"` to `3 -> "日历"`). Now switching List (`0/1/2`) → Calendar (`3`) yields `dir = +1`, sliding "日历" in from the right in perfect spatial lockstep with `CalendarSectionContent` and the right-hand "日历" pill.
   - Update `reduceMotion` branch at `L471` to `fadeIn(tween(TaskBrainMotion.PRESS_MS, easing = TaskBrainMotion.EaseOut)) togetherWith fadeOut(tween(TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut))`.
3. **Asymmetric faster exits on `FocusTab` and `TopSection` stages (`L548-558`, `L1374-1398`)**:
   - For `tabAlphaState` (`L1381-1388`): inside `transitionSpec`, check `val isEntering = targetState == tab` and use `durationMillis = if (reduceMotion) TaskBrainMotion.TAB_EXIT_MS else if (isEntering) TaskBrainMotion.TAB_ENTER_MS else TaskBrainMotion.TAB_EXIT_MS` with `easing = TaskBrainMotion.EaseOut` (and `delayMillis = if (!reduceMotion && isEntering) 30 else 0` so the outgoing dense list clears before the incoming list peaks, eliminating double-exposure while staying strictly `<= 210ms` total).
   - For `TopSection` (`L548-690`): split `calendarFractionState` into `listAlphaState` & `calendarAlphaState` (or shape opacity cleanly inside `graphicsLayer`: exiting layer fades out over the first `60%` of `180ms` = `~108ms` via `(1f - p * 1.65f).coerceIn(0f, 1f)`, entering layer fades in cleanly over `[0.25f..1f]` via `((p - 0.25f) / 0.75f).coerceIn(0f, 1f)`), keeping a single transition clock with zero mid-transition double-exposure!

## Repo conventions to follow

- `TaskBrainMotion` constants (`PRESS_MS = 120`, `MICRO_MS = 160`, `TAB_ENTER_MS = 180`, `TAB_EXIT_MS = 110`, `EaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)`) in `ObsidianComponents.kt:239-248`.
- `CustomizableTaskTicketCard` (`ObsidianComponents.kt:3275-3280`) already follows the exact `if (reduceMotion) fadeIn/fadeOut else expandVertically(tween(..., EaseOut)) + fadeIn / shrinkVertically + fadeOut` pattern.

## Steps

1. In `app/src/main/java/com/hemon/taskbrain/ui/screens/FocusScreen.kt`:
   - At `L465` & `L481`: change Calendar key from `-1` to `3` (`val headerTitleKey = if (topSection == TopSection.CALENDAR) 3 else selectedTab.ordinal` and `3 -> "日历"`).
   - At `L471`: add `TaskBrainMotion.PRESS_MS`, `TaskBrainMotion.TAB_EXIT_MS`, and `easing = TaskBrainMotion.EaseOut` to the `reduceMotion` fade.
2. At `L529-545`: add explicit `enter` and `exit` arguments to `AnimatedVisibility(visible = searchActive, ...)` matching the Target spec above (check `expandVertically` / `shrinkVertically` / `fadeIn` / `fadeOut` imports are already present in `FocusScreen.kt`; add any missing ones).
3. At `L548-690` (`TopSection` stage `graphicsLayer` blocks for `CalendarSectionContent` and `ListSectionContent`):
   - Keep `calendarFractionState` single clock (`180ms EaseOut`, `100ms` under `reduceMotion`), and shape entering vs. exiting alpha inside each layer's `graphicsLayer`:
     - On `CalendarSectionContent`: `val calAlpha = if (calActive) ((p - 0.22f) / 0.78f).coerceIn(0f, 1f) else (p * 1.6f - 0.6f).coerceIn(0f, 1f)` (when `reduceMotion`, use crisp split `((p - 0.15f) / 0.85f).coerceIn(0f, 1f)` vs `(p * 1.5f - 0.5f).coerceIn(0f, 1f)`).
     - On `ListSectionContent`: symmetrically `val listP = 1f - p`, `val listAlpha = if (!calActive) ((listP - 0.22f) / 0.78f).coerceIn(0f, 1f) else (listP * 1.6f - 0.6f).coerceIn(0f, 1f)`.
   - Ensure `drawWithContent` checks the same shaped alpha `> 0.001f`.
4. At `L1381-1398` (`FocusTab` stage `tabAlphaState`):
   - Branch `transitionSpec` on `targetState == tab`: entering uses `durationMillis = if (reduceMotion) TaskBrainMotion.TAB_EXIT_MS else TaskBrainMotion.TAB_ENTER_MS, delayMillis = if (reduceMotion) 0 else 28, easing = TaskBrainMotion.EaseOut`; exiting uses `durationMillis = if (reduceMotion) 80 else TaskBrainMotion.TAB_EXIT_MS, easing = TaskBrainMotion.EaseOut`.

## Boundaries

- Do NOT modify `DraggableFocusTabBar` (Plan `001`) or `SelectableTaskWrapper` (Plan `005`).
- Do NOT change the search bar's `ObsidianTextField` styling or keyboard actions.
- Do NOT add new dependencies.
- If lines have drifted since commit `10f3818`, STOP and report.

## Verification

- **Mechanical**:
  ```powershell
  python "C:/Users/hemon/.gemini/antigravity/brain/fe279570-4e2f-448d-9321-492f2ccd6bbf/scratch/verify_weight_and_compile.py"
  ```
  Expected: `ALL CHECKS PASSED WITH 0 ERRORS!`.
- **Feel check** (Honor MagicOS 120Hz device):
  - Toggle the search icon rapidly 5 times in a row: confirm snappy `180ms` open / `110ms` close with zero spring wobble or sluggish tail, and clean mid-animation reversal.
  - Switch `清单` ↔ `日历` at slow speed (enable Developer Options → Animator duration scale `5x`): confirm the "日历" title slides in from the **right** matching the calendar page, and outgoing cards clear before the calendar grid reaches full opacity (no muddy double-exposure).
  - Switch `今日` ↔ `全部` ↔ `已完` at `5x` animator scale: confirm outgoing list fades out cleanly ahead of the incoming list.
  - Enable Android "Remove animations": confirm search bar and stage switches fade cleanly with zero vertical/horizontal shift.
- **Done when**: Search bar uses `TaskBrainMotion.EaseOut` asymmetric durations + `reduceMotion`, Calendar title slides right-to-left matching the calendar stage, `TAB_EXIT_MS` asymmetric exit eliminates double-exposure, and static checks pass with 0 errors.
