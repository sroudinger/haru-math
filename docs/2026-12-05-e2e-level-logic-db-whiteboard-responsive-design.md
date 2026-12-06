# Haru Math - E2E Level Logic, Live DB, Whiteboard & Responsive Design

**Date:** 2026-12-05  
**Scope:** End-to-end integration of level progression, Room persistence, touch whiteboard, and responsive layout.

---

## 1. Goals & Non-Goals

### Goals
- **Live Room persistence**: Map progress survives app restarts; levels unlock correctly via `OfflinePedagogyRepository`.
- **Single source of truth**: `ExerciseTemplate` from Room defines visual, `expectedCount`, formula, and `exact_result`; UI evaluates against `exact_result` via `AnswerMatcher`.
- **5-Conditional Progression (C1–C5)**: Deterministic state machine per level with Shuffle Bag, no adjacent repeats, unique `exerciseUUID`, immediate advance on correct, jump on incorrect, 5/5 completion triggers Room save + next-level unlock.
- **Strict cardinality counting**: Each object is an entity with `isCounted` + ordinal; tap increments once; counter caps at `expectedCount`; reset button.
- **Continuous-stroke whiteboard**: Explicit "don't lift finger" instruction; `onDragEnd` triggers `DigitRecognizer` vs `exact_result`; correct → advance; incorrect → red flash 350ms + auto-erase + Haru reminder; manual erase for multi-piece.
- **Responsive layout**: Whiteboard 42–48% usable height; avatar corner 96×115dp (<700dp) / 115×135dp (≥700dp) with independent zIndex; collapsible 48dp badge; auto-expand on Haru speech/celebration.
- **Tests pass**: Unit + Robolectric cover Room persistence, 5-conditional progression, cardinality cap, auto-eval/auto-erase; `./gradlew testDebugUnitTest assembleDebug` green.

### Non-Goals
- No new network calls, no Firebase, no Hilt/Koin.
- No changes to `math_seed.json` schema (only reads).
- No new DAO tables (uses existing `lesson_sessions`, `exercise_attempts`, `topic_mastery`).

---

## 2. Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         AppContainer (manual DI)                        │
│  ┌─────────────┐ ┌─────────────┐ ┌─────────────┐ ┌─────────────────┐  │
│  │   Room DB   │ │ Curriculum  │ │  Learning   │ │  OfflinePedago- │  │
│  │  (8 tables) │ │   Seeder    │ │  Recorder   │ │  gyRepository   │  │
│  └──────┬──────┘ └──────┬──────┘ └──────┬──────┘ └────────┬────────┘  │
│         │               │               │               │            │
│         ▼               ▼               ▼               ▼            │
│  ┌─────────────────────────────────────────────────────────────────┐ │
│  │                    Domain Layer (Pure Kotlin)                    │ │
│  │  CurriculumRepository ◄── ProgressRepository ◄── TopicMastery   │ │
│  │       │                    ▲                  ▲                │ │
│  │       ▼                    │                  │                │ │
│  │  ExerciseTemplate ◄────────┘                  │                │ │
│  │       │                                        │                │ │
│  │       ▼                                        │                │ │
│  │  FiveConditionEngine (C1..C5, Shuffle Bag)     │                │ │
│  │       │                                        │                │ │
│  │       ▼                                        │                │ │
│  │  LessonViewModel / ExerciseViewModel            │                │ │
│  └─────────────────────────────────────────────────────────────────┘ │
│         │                                        │                   │
│         ▼                                        ▼                   │
│  ┌─────────────────────────────────────────────────────────────────┐ │
│  │                        UI Layer (Compose)                        │ │
│  │  LevelMapScreen ◄── MapViewModel                                 │ │
│  │  LessonScreen ◄── LessonViewModel / ExerciseViewModel            │ │
│  │    ├─ ProceduralVisual (objects with isCounted)                  │ │
│  │    ├─ TracingCanvas (continuous stroke, onDragEnd eval)          │ │
│  │    └─ HaruAvatarCornerWidget (collapsible 48dp badge)            │ │
│  └─────────────────────────────────────────────────────────────────┘ │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Component Design

### 3.1 FiveConditionEngine (New Domain Class)

**Location:** `domain/math/FiveConditionEngine.kt`

```kotlin
data class Condition(
    val id: String,           // "C1", "C2"...
    val expectedResult: String, // exact_result from template
    val expectedCount: Int,   // for COUNT_OBJECTS visual
    val visualSpec: VisualSpec,
    val formulaStep: FormulaStep?,
    var completed: Boolean = false,
)

class FiveConditionEngine(
    private val templates: List<ExerciseTemplate>,
    private val levelId: LevelId,
) {
    private val conditions = mutableListOf<Condition>()
    private val shuffleBag = ShuffleBag(5)
    private var currentCondition: Condition? = null
    private var exerciseUuid = UUID.randomUUID().toString()

    fun initialize() { /* build conditions from templates, fill shuffleBag */ }
    fun current(): Condition? = currentCondition
    fun onCorrect() { /* mark completed, Haru confirms, advance to next pending */ }
    fun onIncorrect() { /* keep pending, jump to different pending */ }
    fun isLevelComplete(): Boolean = conditions.all { it.completed }
    fun nextExerciseUuid(): String { exerciseUuid = UUID.randomUUID().toString(); return exerciseUuid }
}
```

**Shuffle Bag Algorithm:**
- Initialize with indices `[0,1,2,3,4]`
- On each draw: pop random, if same as last drawn → push back and redraw (max 3 retries)
- When bag empty → refill with remaining incomplete indices

**Key Properties:**
- `exerciseUUID` changes on every presentation → `LaunchedEffect(exerciseUuid)` always fires
- No loops/blocking: state machine driven by UI events
- Pure Kotlin, testable without Android

### 3.2 LessonViewModel Enhancement

**Location:** `state/LessonViewModel.kt` (replace/extend existing)

```kotlin
data class LessonUiState(
    val exercise: Exercise? = null,
    val conditions: List<Condition> = emptyList(),
    val currentCondition: Condition? = null,
    val exerciseUuid: String = "",
    val isEvaluating: Boolean = false,
    val showRedFlash: Boolean = false,
    val levelCompleted: Boolean = false,
    // ... existing fields
)

class LessonViewModel(
    private val curriculum: CurriculumRepository,
    private val catalog: CurriculumCatalogRepository,
    private val learningRecorder: LearningRecorder,
    private val progress: ProgressRepository,
    private val avatar: AvatarController,
) : ViewModel() {
    private val engine = FiveConditionEngine(...)
    
    fun loadLevel(levelIdRaw: String) { /* load templates from Room, init engine */ }
    fun onObjectTapped(index: Int) { /* strict cardinality logic */ }
    fun onStrokeEnd(submission: InkSubmission) { /* continuous stroke eval */ }
    fun triggerRedFlash() { /* 350ms red flash + auto-erase */ }
    fun resetCounting() { /* reset isCounted for all objects */ }
    private fun advanceToNextPending() { /* jump to next incomplete condition */ }
    private fun completeLevel() { /* LearningRecorder.completeLevel + progress.markComplete + unlock navigation */ }
}
```

### 3.3 ProceduralVisual - Strict Cardinality Objects

**Location:** `graphics/ProceduralVisual.kt`

```kotlin
data class CountableObject(
    val index: Int,           // 0..expectedCount-1
    val ordinal: Int,         // 1..expectedCount (spoken number)
    val position: Offset,
    var isCounted: Boolean = false,
)

@Composable
fun ProceduralVisual(
    visual: VisualSpec,
    objects: List<CountableObject>,
    onObjectTapped: (Int) -> Unit,  // receives index
    onStageElementTapped: (Int) -> Unit,
) {
    // Draw objects; counted ones show ordinal number with highlight
    // Tap handler checks isCounted before incrementing
}
```

### 3.4 TracingCanvas - Continuous Stroke + Auto-Eval

**Location:** `graphics/TracingCanvas.kt` (enhance existing)

```kotlin
@Composable
fun TracingCanvas(
    scaffold: ScaffoldLevel,
    expectedSymbol: String,
    clearSignal: Int,
    isSingleDigit: Boolean,  // new: explicit instruction
    modifier: Modifier,
    onStrokesChanged: (InkSubmission) -> Unit,
    onFingerMove: (InkPoint) -> Unit,
    onStrokeEnd: (InkSubmission) -> Unit,  // triggers evaluation
    onRedFlash: () -> Unit,    // new: callback for 350ms red flash
    onAutoErase: () -> Unit,   // new: callback to clear canvas
) {
    // Visual: show "No levantes el dedo" when isSingleDigit=true
    // onDragEnd: calls onStrokeEnd → ViewModel evaluates via DigitRecognizer
    // ViewModel: if correct → advance; if incorrect → onRedFlash() + onAutoErase()
    // Manual erase button for multi-piece (fractions, multi-digit)
}
```

### 3.5 Responsive LessonScreen Layout

**Location:** `screens/LessonScreen.kt` (redesign)

```kotlin
@Composable
fun LessonScreen(...) {
    val configuration = LocalConfiguration.current
    val screenHeightDp = with(LocalDensity.current) { configuration.screenHeightDp.dp }
    val isCompact = screenHeightDp < 700.dp
    
    val whiteboardHeightPercent = if (isCompact) 0.48f else 0.42f
    val avatarSize = if (isCompact) 96.dp to 115.dp else 115.dp to 135.dp
    
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // Top: Coach card (flexible)
            // Middle: Whiteboard (fixed % of usable height)
            // Bottom: Buttons (flexible)
        }
        
        // Avatar in corner with zIndex, collapsible badge
        HaruAvatarCornerWidget(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .zIndex(10f),  // above whiteboard
            avatarSize = avatarSize,
            isCollapsed = avatarCollapsed,
            onCollapseToggle = { ... },
        )
    }
}
```

### 3.6 Collapsible Avatar Badge

**Location:** `avatar/HaruAvatarCornerWidget.kt` (enhance)

```kotlin
@Composable
fun HaruAvatarCornerWidget(
    controller: AvatarControllerImpl,
    interactionState: HaruInteractionState,
    micRmsLevel: Float,
    onAvatarTapped: () -> Unit,
    avatarSize: DpSize,  // responsive size
    modifier: Modifier = Modifier,
) {
    var isCollapsed by remember { mutableStateOf(false) }
    val framing by controller.framing.collectAsState()
    
    // Auto-expand when Haru speaks or celebrates
    LaunchedEffect(controller.emotion.value, interactionState) {
        if (controller.emotion.value == HaruEmotion.CELEBRACION_NIVEL ||
            controller.emotion.value == HaruEmotion.EUFORIA ||
            interactionState == HaruInteractionState.SPEAKING) {
            isCollapsed = false
        }
    }
    
    if (isCollapsed) {
        // 48dp circular badge with Haru face
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFF1CB0F6))
                .clickable { isCollapsed = false }
                .pointerInput(Unit) {
                    detectTapGestures(onPress = { /* swipe detection */ })
                },
        ) {
            // Haru face icon
        }
    } else {
        // Full avatar (96×115 or 115×135)
        HaruAvatarWidget(
            modifier = Modifier.size(avatarSize),
            // ... existing params
        )
        // Collapse handle: small drag area on edge
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(24.dp)
                .pointerInput(Unit) {
                    detectDragGestures(onDragEnd = { isCollapsed = true }, ...)
                },
        ) { /* drag handle icon */ }
    }
}
```

---

## 4. Data Flow

### 4.1 Level Load (Room → Engine)
```
LessonScreen.loadLevel(levelId)
  → LessonViewModel.loadLevel()
    → CurriculumRepository.levelSpec(levelId)
    → CurriculumCatalogRepository.templatesFor(unit, level)
    → FiveConditionEngine.initialize(templates)
    → LessonUiState updated with conditions[0] as current
    → LessonScreen renders ProceduralVisual (objects) + TracingCanvas
```

### 4.2 Object Tap (Strict Cardinality)
```
User taps object[index]
  → LessonViewModel.onObjectTapped(index)
    → if (!object.isCounted) {
          object.isCounted = true
          counter++
          Haru.speak(ordinal)
          if (counter == expectedCount) → condition complete
      } else {
          Haru.speak("Esa ya está contada, toca otra")
      }
```

### 4.3 Stroke End (Continuous Evaluation)
```
User lifts finger (ACTION_UP)
  → TracingCanvas.onStrokeEnd(submission)
    → LessonViewModel.onStrokeEnd()
      → DigitRecognizer.recognize(submission)
      → AnswerMatcher.matches(recognized, condition.exactResult)
      → if (correct) {
            engine.onCorrect()
            Haru.speak("¡Dos completado!")
            advanceToNextPending()
            if (engine.isLevelComplete()) completeLevel()
        } else {
            triggerRedFlash()  // 350ms
            autoEraseCanvas()
            Haru.speak("No levantes el dedo hasta terminar el número")
        }
```

### 4.4 Level Completion (Room Persistence)
```
engine.isLevelComplete() == true
  → LessonViewModel.completeLevel()
    → LearningRecorder.completeLevel(levelId)  // writes lesson_session + attempts
    → progress.markComplete(nodeId)             // OfflinePedagogyRepository optimistic
    → MapViewModel.observeCompleted() emits new set
    → LevelMapScreen shows next node unlocked
    → Navigation event: navigate to next node (one-shot)
```

---

## 5. Test Plan

| Test | Description |
|------|-------------|
| `FiveConditionEngineTest` | Shuffle Bag no adjacent repeats; correct marks completed; incorrect jumps; 5/5 completes level; exerciseUUID changes each presentation |
| `StrictCardinalityTest` | Tap uncounted increments; tap counted doesn't increment; counter caps at expectedCount; reset clears all |
| `ContinuousStrokeTest` | onDragEnd triggers eval; correct → advance; incorrect → red flash + auto-erase; manual erase works |
| `RoomMapPersistenceTest` | OfflinePedagogyRepository observes lesson_sessions; completed nodes survive process death; progress Flow doesn't restart lesson |
| `ResponsiveLayoutTest` | Whiteboard 42-48% height; avatar sizes correct for <700dp / ≥700dp; zIndex prevents overlap; collapsible badge toggles |

---

## 6. Implementation Sequence

1. **FiveConditionEngine** (pure domain, no Android deps)
2. **LessonViewModel** rewrite using engine + LearningRecorder
3. **ProceduralVisual** strict cardinality objects
4. **TracingCanvas** continuous stroke + auto-eval + red flash
5. **LessonScreen** responsive layout (42-48% whiteboard)
6. **HaruAvatarCornerWidget** collapsible 48dp badge + auto-expand
7. **Unit/Robolectric tests** for all above
8. **Run** `./gradlew testDebugUnitTest assembleDebug --no-daemon`

---

## 7. Risks & Mitigations

| Risk | Mitigation |
|------|------------|
| Shuffle Bag infinite loop if only 1 condition left | Max 3 retries, then allow repeat |
| Red flash + auto-erase race with onStrokesChanged | Use `isEvaluating` flag to gate strokes |
| Avatar collapse/expand animation jank | Use `animateDpAsState` for smooth transitions |
| Room Flow emission during lesson restarts lesson | One-shot navigation event; MapViewModel doesn't push to lesson |
| Small screen whiteboard too cramped | Minimum 260dp height enforced; scroll if needed |

---

## 8. Acceptance Criteria

- [ ] App restarts → map shows previously completed levels unlocked
- [ ] Level with 5 conditions: each correct removes it from queue; 5/5 saves to Room + unlocks next
- [ ] Counting 5 apples: tap each once → counter 1..5; re-tap apple 3 → "ya está contada"; counter stays 5
- [ ] Draw "2" lifting finger early → red flash 350ms + canvas clears + Haru reminds
- [ ] Draw "2" in one stroke → recognized → condition marked → advances immediately
- [ ] Phone 5.5" (<700dp): whiteboard ~48% height, avatar 96×115dp, badge collapses to 48dp
- [ ] Tablet 6.74" (≥700dp): whiteboard ~42% height, avatar 115×135dp
- [ ] All unit tests pass; `assembleDebug` succeeds