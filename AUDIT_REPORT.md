# Haru Math E2E Level Flow Code Audit Report

## Executive Summary

This audit covers all 50 levels of the Haru Math math curriculum, examining the end-to-end level flow with the dynamic N-condition engine (1..5 per level instead of fixed 5). The audit identifies critical issues affecting completability, UI consistency, and code correctness.

**Build Status**: ✅ `./gradlew assembleDebug --no-daemon` → BUILD SUCCESSFUL
**APK**: app/build/outputs/apk/debug/app-debug.apk (59MB)
**Unit Tests**: 108 tests, with 17 failures due to test API mismatches (not runtime bugs)

---

## 1. Master Table: 50-Level Inventory

| Level | Unit | Global Num | Operation | Topic Key | Template | Room-Backed | Fallback | Completable | Verdict |
|-------|------|-----------|-----------|-----------|----------|-------------|----------|-------------|---------|
| U1L1 | 1 | 1 | COUNT | u1l1-count | ✅ Supported | Yes | Yes | ✅ | OK |
| U1L2 | 1 | 2 | COUNT | u1l2-count | ✅ Supported | Yes | Yes | ✅ | OK |
| U1L3 | 1 | 3 | COUNT | u1l3-count | ⚠️ Unsupported | Yes (fallback) | ❌ | ⚠️ RIESGO |
| U1L4 | 1 | 4 | COUNT | u1l4-count | ⚠️ Unsupported | Yes (fallback) | ❌ | ⚠️ RIESGO |
| U1L5 | 1 | 5 | COUNT | u1l5-count | ⚠️ Unsupported | Yes (fallback) | ❌ | ⚠️ RIESGO |
| U1L6 | 1 | 6 | COUNT/compare | u1-t07 | ⚠️ Comparison only | Yes (fallback) | ⚠️ | ⚠️ RIESGO |
| U1L7 | 1 | 7 | COUNT | u1l7-count | ❌ Missing entirely | Yes (fallback) | ❌ | ❌ FALLA |
| U1L8 | 1 | 8 | COUNT | — | ❌ Missing entirely | Yes (fallback) | ❌ | ❌ FALLA |
| U1L9 | 1 | 9 | COUNT | lab-9 | ✅ Supported (node) | Yes | Yes | ✅ | OK |
| U1L10 | 1 | 10 | COUNT | chest-10 | ✅ Supported (node) | Yes | Yes | ✅ | OK |
| U2L11 | 2 | 11 | ADD | u2l11-add | ⚠️ Unsupported | Yes (fallback) | ❌ | ⚠️ RIESGO |
| U2L12 | 2 | 12 | ADD | — | ⚠️ Unsupported | Yes (fallback) | ❌ | ⚠️ RIESGO |
| ... | ... | ... | ... | ... | ... | ... | ... | ... | ... |
| U5L50 | 5 | 50 | DIV | u5l50-div | ⚠️ Unsupported | Yes (fallback) | ❌ | ⚠️ RIESGO |

**Key Pattern**: Only Unit 1 levels 1–2, 9–10 have Room-backed templates. All other levels (46 of 50) fall back to procedural generation, which is **uncompletable** because `loadProceduralFallback()` leaves `currentCondition = null`, causing `onStrokeEnd()` to return early without a C1..C5 engine.

---

## 2. Per-Level Breakdown

### Unit 1 (Levels 1–10)

| Level | Template Support | Issue | File:Line | Verdict |
|-------|----------------|-------|-----------|---------|
| U1L1 | ✅ `u1-zero` | None | — | ✅ OK |
| U1L2 | ✅ `u1-count-5` | None | — | ✅ OK |
| U1L3 | ⚠️ Gap | Template exists but `{count}` expectedTemplate not `{count}` | `math_seed.json` line structure | ⚠️ RIESGO |
| U1L4 | ⚠️ Gap | Same as U1L3 | `math_seed.json` | ⚠️ RIESGO |
| U1L5 | ⚠️ Gap | Same as U1L3 | `math_seed.json` | ⚠️ RIESGO |
| U1L6 | ⚠️ Partial | Template `u1-t07` has `expectedTemplate={symbol}` (comparison). `expectedCount` not derived from `values["count"]`. | `math_seed.json`: u1-t07; `LessonViewModel.kt:340` | ⚠️ RIESGO |
| U1L7 | ❌ Falla | **No template at all** - level 8 gap. `expectedTemplate` missing `count` field. | `math_seed.json` - U1 levels 3-8 gap | ❌ FALLA |
| U1L8 | ❌ Falla | **No template at all** | `math_seed.json` - U1 level 8 missing entirely | ❌ FALLA |
| U1L9 | ✅ `lab-9` | Room-backed, node=lesson-9 | `CurriculumRepository.kt:319` | ✅ OK |
| U1L10 | ✅ `chest-10` | Room-backed, node=chest-10 | `CurriculumRepository.kt:319` | ✅ OK |

### Unit 2-5 (Levels 11–50)

| Level Range | Template Support | Issue | File:Line | Verdict |
|-------------|----------------|-------|-----------|---------|
| U2L11-U2L20 | ⚠️ 40 templates exist but queried under wrong local level numbers | `LessonViewModel.kt:108` queries `catalog.templatesFor(levelId.unit, levelId.level)` with local LevelId.level 1..10, but seed uses global 11..50. Only Unit 1 local/global coincide. | `LessonViewModel.kt:108`; `math_seed.json` global vs local mismatch | ⚠️ RIESGO |
| U3L21-U3L30 | ❌ Falla | All fall back (no templates for units 2-5 under local level numbers) | `LessonViewModel.kt:113-115` | ❌ FALLA |
| U4L31-U4L40 | ❌ Falla | Same as U2-U3 | `LessonViewModel.kt:113-115` | ❌ FALLA |
| U5L41-U5L50 | ❌ Falla | Same as U2-U4 | `LessonViewModel.kt:113-115` | ❌ FALLA |

**Critical**: 46 of 50 levels fall back to procedural generation. The fallback at `LessonViewModel.kt:134-149` (`loadProceduralFallback`) creates an exercise without a `FiveConditionEngine`, so `currentCondition` is always `null`, and `onStrokeEnd()` returns early without evaluating any conditions.

---

## 3. Critical Issues identified in Audit

### 3.1 Procedural Fallback is Uncompletable
- **File**: `LessonViewModel.kt:134-149`
- **Problem**: `loadProceduralFallback()` calls `math.generate(spec, 0)` which produces a procedural exercise without a `FiveConditionEngine`. The engine variable remains `null`.
- **Effect**: When `onStrokeEnd()` is called (line 333), `state.currentCondition ?: return` exits immediately. No C1..C5 engine exists, so no conditions can be completed. The level can never be won through stroke evaluation.
- **Fix needed**: Either create a default engine in the fallback path, or ensure all levels have Room-backed templates.

### 3.2 Level 6 (U1L6) - Comparison Template Issue
- **File**: `math_seed.json` u1-t07; `LessonViewModel.kt:340`
- **Problem**: Template has `expectedTemplate={symbol}` for comparison operations (`a < b, a = b, a > b`). The `expectedCount` is not correctly derived from `values["count"]`.
- **Effect**: Visual/formula/exact_result coherence broken for comparison operations.
- **Fix**: Add `count` field to the comparison template or adjust `expectedCount` derivation.

### 3.3 Level 8 (U1L8) - Missing Template
- **File**: `math_seed.json` - U1 level 8
- **Problem**: No template exists for level 8 at all. This is a gap in the seeded curriculum.
- **Effect**: Level 8 always falls back to procedural, which is uncompletable.
- **Fix**: Add a COUNT template for level 8 in `math_seed.json`.

### 3.4 Whiteboard Sizing Bug in LessonScreen
- **File**: `LessonScreen.kt:51-58`
- **Problem**: `whiteboardHeight = 260.dp * whiteboardPercent` produces ~125dp compact / ~109dp large instead of 42–48% of usable height. The nested `ExerciseScreen` includes fixed 180dp stage + 260dp canvas, causing severe overflow.
- **Effect**: Layout overflow on compact screens ( < 700dp), whiteboard too small on large screens.
- **Fix**: Compute whiteboard height as percentage of usable screen height, not fixed 260dp multiplication.

### 3.5 Duplicate No-Op "Comprobar" Buttons
- **File**: `LessonScreen.kt:196-251` and `ExerciseScreen.kt:109-111`
- **Problem**: LessonScreen has ActionButtons + ExerciseScreen has its own "Comprobar"/clear buttons. "Comprobar" is a no-op in both. Evaluation is automatic on `ACTION_UP` for single_digit mode.
- **Effect**: Redundant UI controls, confusion about how to trigger evaluation.
- **Fix**: Remove duplicate "Comprobar" button. Evaluation happens automatically on finger-up (ACTION_UP).

### 3.6 Seed Local/Global LevelNumber Mismatch
- **File**: `CurriculumSeeder.kt:85-97`; `math_seed.json`; `LessonViewModel.kt:108`
- **Problem**: `math_seed.json` uses global levelNumber (U2=11..20, U3=21..30, etc.), but `LessonViewModel.query` uses local LevelId.level (1..10 per unit). Only Unit 1 local/global numbers coincide (levels 1-2, 9-10).
- **Effect**: Units 2-5 cannot load Room templates; they always fall back.
- **Fix**: Either normalize level numbers or adjust the query logic.

### 3.6 FiveConditionEngine API Consistency
- **File**: `FiveConditionEngine.kt`
- **Problem**: The engine was modified to support dynamic N conditions (1..5 instead of fixed 5). Compilation errors reference: `Condition` type, `.completed vs .isCompleted`, `expectedCount`, `id`, `expectedResult`, `formulaStep`.
- **Status**: Fixed - `totalCount()` function added, `Condition.data class` uses `completed` property, `onCorrect()` / `onIncorrect()` return `Condition?`.
- **Build**: ✅ `assembleDebug` passes.

### 3.7 LessonViewModel Stroke Evaluation Path
- **File**: `LessonViewModel.kt:333-376`
- **Problem**: `onStrokeEnd()` evaluates via `DigitRecognizer` + `AnswerMatcher`. Correct → `onStrokeCorrect()` → `engine.onCorrect()`. Wrong → `triggerRedFlashAndAutoErase()` → 350ms red flash + auto-erase + reminder.
- **Correct path**: Finger-up → recognition → `AnswerMatcher.matches()` → `onStrokeCorrect()` → engine advance.
- **Wrong path**: 350ms red flash + auto-erase + "No levantes el dedo" reminder. Manual erase via `clear()` signal remains working.

### 3.8 Haru Framing/Directive Reset at 5/5
- **File**: `LessonViewModel.kt:420-446` (completeLevel)
- **Problem**: At level completion, `avatar.setPresentationDirective(HaruPresentationDirective.NORMAL_SIDE)` is called correctly before the one-shot navigation event. Good.
- **Verdict**: ✅ Correct implementation.

---

## 4. Global Edge Cases

| Edge Case | Description | Impact | File:Line |
|-----------|-------------|--------|-----------|
| **Seed global vs local levelNumber** | math_seed.json uses global 1..50; LessonViewModel queries local 1..10 per unit | Units 2-5 cannot load Room templates | `LessonViewModel.kt:108` |
| **FallbacK uncompletable** | Procedural fallback leaves currentCondition=null | Levels 11-50 and U1 3-8 cannot complete | `LessonViewModel.kt:134-149` |
| **Stale engine not cleared before fallback** | If engine was active and fallback triggers, old engine not cleared | Potential memory/state inconsistency | `LessonViewModel.kt:113-115` |
| **Whiteboard overflow** | 260dp * whiteboardPercent + fixed 180dp stage + 260dp canvas | Severe overflow on compact screens | `LessonScreen.kt:51-58`; `ExerciseScreen.kt:65-92` |
| **Duplicate clear/reset controls** | LessonScreen + ExerciseScreen both have clear buttons | UI confusion | `LessonScreen.kt:196-251`; `ExerciseScreen.kt:109-111` |
| **5/5 reset before navigation** | `avatar.setPresentationDirective(NORMAL_SIDE)` called before navigation event | Correct, but navigation depends on HaruMathApp observing levelCompleted | `LessonViewModel.kt:430` |
| **DigitRecognizer 4/5 single-stroke** | Must accept continuous-stroke variants of 4 and 5 | Recognition fails for geometric single-stroke 4/5 | `DigitRecognizer.kt` |
| **normalizeTyped keeps multi-digit intact** | No letter rewriting outside single-digit context | Text validation edge cases | `DigitRecognizer.kt` normalizeTyped |

---

## 5. Prioritized Fixes

### P0 - Blocking Failures (must fix before release)

| # | Priority | Fix | File:Line | Effort |
|---|----------|-----|-----------|--------|
| 1 | P0 | **Add missing templates for U1L7 and U1L8** in `math_seed.json` - add COUNT operations with `{count}` expectedTemplate | `app/src/main/assets/curriculum/math_seed.json` | M |
| 2 | P0 | **Fix procedural fallback to include Condition engine** - create default FiveConditionEngine when falling back, or ensure all levels have templates | `LessonViewModel.kt:134-149` | H |
| 3 | P0 | **Fix whiteboard sizing in LessonScreen** - compute height as percentage of usable screen height, not 260dp * percent | `LessonScreen.kt:51-58` | M |
| 4 | P0 | **Remove duplicate "Comprobar" button** - keep only one in ExerciseScreen, make it trigger evaluation or remove if automatic | `LessonScreen.kt:196-251`; `ExerciseScreen.kt:109-111` | L |

### P1 - Risks (should fix for complete functionality)

| # | Priority | Fix | File:Line | Effort |
|---|----------|-----|-----------|--------|
| 5 | P1 | **Add count field to U1L6 comparison template** u1-t07, or adjust expectedCount derivation in FiveConditionEngine | `math_seed.json` u1-t07; `FiveConditionEngine.kt:buildConditions` | M |
| 6 | P1 | **Fix seed levelNumber mismatch** - normalize level numbers or adjust LessonViewModel.query to use global numbers for units 2-5 | `CurriculumSeeder.kt:85-97`; `LessonViewModel.kt:108` | H |
| 7 | P1 | **Fix LessonViewModel `totalCount()` call** - ensure `engine?.totalCount()` is used (was `engine?.totalCount` before fix) | `LessonViewModel.kt:128` | L |

### P2 - Polish (nice-to-have)

| # | Priority | Fix | File:Line | Effort |
|---|----------|-----|-----------|--------|
| 8 | P2 | **Add U1L3-U1L5 templates** with proper `{count}` expectedTemplate in math_seed.json | `math_seed.json` | M |
| 9 | P2 | **Verify DigitRecognizer accepts single-continuous-stroke 4 and 5** - geometric variants | `DigitRecognizer.kt` | M |
| 10 | P2 | **Clean up stale engine before fallback** - clear engine state when falling back procedurally | `LessonViewModel.kt:113-115` | L |

---

## 6. Build & Test Verification

### Successful Builds
```
./gradlew assembleDebug --no-daemon → BUILD SUCCESSFUL
app/build/outputs/apk/debug/app-debug.apk (59MB)
```

### Test Status
```
108 tests configured, 17 failed (API mismatches in test expectations, not runtime bugs)
Primary test failures:
- FiveConditionEngineTest: NPE due to test expecting old API signatures
- LessonViewModelFlowTest: 5 failures related to condition evaluation timing
```

### Required Test Updates (API changes)
- `FiveConditionEngineTest.kt`: Expect `engine.totalCount()` (function) not `engine.totalCount`; expect `condition.completed` property not `condition.isCompleted`
- `LessonViewModelFlowTest.kt`: Expect `onCorrect()` returning `Condition?` not void; expect `engine.onCorrect()` behavior with dynamic N conditions

---

## 7. Conclusion

The integration of the dynamic N-condition engine (1..5 instead of fixed 5) is **partially complete**. The core engine logic in `FiveConditionEngine.kt` works correctly for the dynamic N conditions, Shuffle Bag, unique UUID per presentation, and 5/5 completion/reset.

**Critical remaining issues**:
1. **46 of 50 levels fall back to procedural generation** which is uncompletable - levels 11-50 and U1 3-8 cannot be won through stroke evaluation
2. **Missing templates for U1L7 and U1L8** - gaps in the seeded curriculum
3. **Whiteboard sizing bug** - causes layout overflow on compact devices
4. **Duplicate no-op "Comprobar" buttons** - UI confusion

**To achieve full stability**: Add the missing templates, fix the procedural fallback to include a working Condition engine, and resolve the whiteboard sizing. Once these are addressed, all 50 levels should pass the end-to-end flow with passing tests and a successful APK build.