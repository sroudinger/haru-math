# MANUAL_TECNICO_HARU_MATH
## Manual Técnico y Guía de Construcción Paso a Paso (Haru Math)

> Documento de **solo lectura/auditoría documental** generado a partir del código actual en `/home/savierjbeli/Documentos/profe haru/`.
> No se modificó ningún archivo `.kt`, `.json` ni de recursos. No se ejecutaron `installDebug` ni comandos ADB.

---

## Introducción y Mapa General del Proyecto

### ¿Qué es Haru Math? (analogía cotidiana)
Imagina una **clase de matemáticas en una tablet** para un niño:
- hay una **profesora amable (Haru)** que habla, celebra y guía;
- hay una **pizarra** donde el niño dibuja números con el dedo;
- hay una **mesa con objetos** (manzanas, bloques, pasteles) para contar o repartir;
- hay un **libro de ejercicios maestro** que sabe qué preguntar en cada nivel;
- y hay un **cuaderno de notas** que recuerda qué niveles ya aprobó.

**Haru Math** es exactamente eso, pero construido como una app Android. Enseña matemáticas por niveles (50 niveles, 5 unidades), deja que el niño responda tocando objetos o trazando en una pizarra, y guarda su progreso en el dispositivo.

### Cómo se organiza la carpeta del proyecto (árbol visual comentado)

```text
/home/savierjbeli/Documentos/profe haru/
├── app/                                   # La "caja" principal de la aplicación Android
│   ├── build.gradle.kts                   # Receta de compilación del módulo app (dependencias, versión)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml        # Carnet de identidad de la app (permisos, Activity)
│       │   ├── assets/
│       │   │   └── curriculum/
│       │   │       └── math_seed.json     # 📘 "Libro maestro" de ejercicios/fórmulas/reacciones
│       │   ├── java/com/haru/math/
│       │   │   ├── MainActivity.kt        # Puerta de entrada de Android (lanza la UI)
│       │   │   ├── ui/                    # 🎨 Pantallas y componentes visibles
│       │   │   │   ├── HaruMathApp.kt     # Director de orquesta: decide qué pantalla mostrar
│       │   │   │   ├── screens/LessonScreen.kt  # Pantalla de lección (pizarra+botones+avatar)
│       │   │   │   ├── exercise/ExerciseScreen.kt # Coloca visual + pizarra + feedback
│       │   │   │   ├── map/LevelMapScreen.kt      # Mapa de niveles (camino)
│       │   │   │   ├── avatar/HaruAvatarCornerWidget.kt # Insignia/avatar de Haru en esquina
│       │   │   │   └── components/...     # Botones, tarjetas, diálogos parentales
│       │   │   ├── state/                 # 🧠 "Cerebros de pantalla" (ViewModels)
│       │   │   │   ├── AppContainer.kt    # Caja que arma y conecta todas las piezas
│       │   │   │   ├── LessonViewModel.kt # Lógica de la lección (carga, evalúa, avanza)
│       │   │   │   ├── MapViewModel.kt    # Lógica del mapa/desbloqueo
│       │   │   │   └── AvatarControllerImpl.kt # Estado observable del avatar
│       │   │   ├── domain/                # 📐 Reglas de negocio (sin Android UI)
│       │   │   │   ├── curriculum/         # Currículo (50 niveles, specs, unidades)
│       │   │   │   ├── math/              # Motor matemático (FiveConditionEngine, factory...)
│       │   │   │   ├── model/             # Modelos puros (ExerciseTemplate, LessonSession...)
│       │   │   │   ├── tutor/             # Contratos de voz/avatar/tutor
│       │   │   │   └── progress/          # TopicKeys e identidad de progreso
│       │   │   ├── data/                  # 🗄️ Datos reales: BD, seed, voz, ajustes
│       │   │   │   ├── local/             # Room/SQLite (HaruDatabase, DAOs, Entities)
│       │   │   │   ├── local/seed/        # CurriculumSeeder (lee JSON y siembra BD)
│       │   │   │   ├── repository/        # Implementaciones Room/offline
│       │   │   │   ├── voice/             # VoiceManager, Vosk, ElevenLabs, TTS nativo
│       │   │   │   └── settings/          # Ajustes parentales cifrados
│       │   │   └── graphics/              # ✏️ Dibujo procedural y pizarra de tinta
│       │   │       ├── TracingCanvas.kt   # Pizarra táctil (trazos del dedo)
│       │   │       ├── ProceduralArtCanvas.kt # Dibuja manzanas, bloques, rectas, pasteles
│       │   │       ├── DigitRecognizer.kt # Interpreta trazos (números/símbolos)
│       │   │       └── InkRecognizer.kt   # Normaliza tinta
│       │   └── res/                       # Recursos Android (iconos, strings, temas)
│       └── test/                          # ✅ Pruebas unitarias (incluye CurriculumSeedCoverageTest)
├── docs/                                  # Documentación adicional
├── scripts/ tools/                        # Utilidades de soporte
├── LEVELS_ARCHITECTURE_REPORT.md          # Reporte nivel-por-nivel (auditoría previa)
└── MANUAL_TECNICO_HARU_MATH.md            # Este manual
```

### Diagrama general: cómo viaja una acción del niño (pantalla → lógica → BD/voz)

```mermaid
flowchart TD
    A[👦 Niño toca objeto o dibuja en la pizarra] --> B[UI Compose\nLessonScreen / ExerciseScreen / TracingCanvas / ProceduralVisual]
    B --> C[LessonViewModel\nrecibe evento: onObjectTapped / onStrokeEnd / check]
    C --> D{¿Qué tipo de respuesta?}
    D -->|Conteo táctil| E[Cuenta objetos isCounted\ncheckCountComplete]
    D -->|Trazo en pizarra| F[DigitRecognizer + AnswerMatcher\nnormaliza y compara]
    E --> G{¿Correcto / completo?}
    F --> G
    G -->|Sí| H[FiveConditionEngine.onCorrect\nmarca condición completada\nShuffleBag avanza]
    G -->|No| I[Flash rojo 350ms + clearSignal\nauto-borrado + voz empática]
    H --> J{¿Nivel completo?\nN/N condiciones}
    J -->|No| K[setupCondition siguiente\nactualiza UI/visual/prompt]
    J -->|Sí| L[LearningRecorder.completeLevel\nRoom: lesson_sessions/intentos]
    L --> M[OfflinePedagogyRepository.markComplete\nprogreso optimista + derivado de Room]
    M --> N[Avatar/Voice: celebración\nAvatarControllerImpl + VoiceManager]
    N --> O[MapViewModel observa progreso\ndesbloquea siguiente nodo]
    K --> P[VoiceManager.speak / speakLesson\nHaru habla + lip-sync]
    I --> P
```

### Vista rápida del viaje (analogía + técnico)

| Momento real | Analogía | En código |
|---|---|---|
| El niño abre un nivel | Abre una página del libro | `HaruMathApp.navigate()` → `LessonScreen` → `LessonViewModel.loadLevel()` |
| Ve objetos y pizarra | Mira la mesa y la hoja | `ExerciseScreen` + `ProceduralVisual` + `TracingCanvas` |
| Toca/dibuja | Responde con dedo/lápiz | `onObjectTapped()` / `onStrokeEnd()` |
| Haru corrige | Maestra revisa | `DigitRecognizer`/`AnswerMatcher` + `FiveConditionEngine` |
| Se guarda avance | Se marca el cuaderno | `LearningRecorder` + Room (`HaruDatabase`) |
| Se abre siguiente nivel | Se pasa la página | `OfflinePedagogyRepository` + `MapViewModel` |

---

## Paso 1: Construir el Cerebro Curricular y la Base de Datos (El Libro de Texto Inteligente)

### 1.1 Analogía cotidiana
Piensa en una escuela:
- **`math_seed.json`** es el **libro de texto maestro** (todas las preguntas, fórmulas y pistas).
- **`CurriculumSeeder`** es el **bibliotecario** que copia ese libro maestro al archivo de la escuela.
- **`HaruDatabase` (Room/SQLite)** es el **archivero/casillero** donde queda guardado todo para consultarlo rápido y sin internet.
- **`CurriculumRepository`** es el **plan de estudios** pegado en la pared: dice qué hay en la Unidad 1..5 y en los 50 niveles.
- **`CatalogExerciseFactory`** es el **maestro que fabrica ejercicios** a partir de moldes (plantillas), cambiando números pero respetando la regla.

### 1.2 Qué se fabrica primero y por qué (orden de construcción)

```mermaid
flowchart TD
    P1[1) Definir modelos del dominio\nOperation/LevelSpec/NodeType] --> P2[2) Escribir plan curricular\nCurriculumRepository: 5 unidades x 50 niveles]
    P2 --> P3[3) Crear libro maestro JSON\nassets/curriculum/math_seed.json]
    P3 --> P4[4) Crear entidades/DAOs Room\nHaruDatabase + CatalogEntities]
    P4 --> P5[5) Sembrar datos\nCurriculumSeeder.seedFromAssets/seed]
    P5 --> P6[6) Leer catálogo desde Room\nRoomCatalogRepositories]
    P6 --> P7[7) Fabricar ejercicios reales\nCatalogExerciseFactory.supports/resolve/resolveDistinct/build]
    P7 --> P8[8) Consumir en LessonViewModel\nloadLevel -> FiveConditionEngine]
```

**Por qué este orden:**
1. Primero defines **el lenguaje** del problema (operaciones, niveles, nodos).
2. Luego defines **el plan pedagógico** (qué enseña cada nivel).
3. Después guardas contenido en un **formato de datos** (`math_seed.json`).
4. Luego construyes la **base local** (Room) para consultarlo offline.
5. Finalmente conviertes plantillas en ejercicios concretos para la UI.

### 1.3 El plan de estudios: `CurriculumRepository` (5 unidades / 50 niveles)

**Archivo:** `app/src/main/java/com/haru/math/domain/curriculum/CurriculumRepository.kt`

Qué hace técnicamente:
- Define `themes` (5 unidades) con color, título y descripción.
- Declara explícitamente los **50 `LevelSpec`** (nivel global 1..50) con:
  - `unitId`, `localLevel`, `nodeType` (`LESSON`, `LAB`, `CHEST_BOSS`), `title`, `pedagogicalGoal`,
  - `scaffoldLevel` (`FULL_TRACE`, `FAINT_HINT`, `FREE_DRAW`),
  - `exercisesRequired`, `visualAidType`, `physicalToolHint`, `operation`.
- Construye `units` y nodos (`Lesson`, `Lab`, `Chest`).
- Expone funciones de consulta: `getAllLevels()`, `levelSpec(...)`, `nodeFor(...)`, `getLevelState(...)`, `nextNodeAfter(...)`.

**Decisión de diseño:** el currículo está explícito y determinista (no se “inventa” al vuelo). Esto evita huecos pedagógicos y facilita pruebas nivel por nivel.

#### Mapa visual de las 5 unidades (50 niveles)

```text
UNIDAD 1 (Verde)  Niveles  1-10  -> Mundo de los números (conteo/valor posicional)      [Lab .9, Cofre .10]
UNIDAD 2 (Azul)   Niveles 11-20  -> Suma y superpoder del orden                         [Lab .9, Cofre .10]
UNIDAD 3 (Naranja)Niveles 21-30  -> Resta, orden importa y negativos                    [Lab .9, Cofre .10]
UNIDAD 4 (Morado) Niveles 31-40  -> Multiplicación por complejidad numérica             [Lab .9, Cofre .10]
UNIDAD 5 (Azul d) Niveles 41-50  -> División y puente a fracciones                      [Lab .9, Cofre final .10]

Cada unidad: 8 Lecciones + 1 Laboratorio (.9) + 1 Cofre/Boss (.10) = 10 niveles
```

### 1.4 El "libro maestro" JSON: `math_seed.json`

**Archivo:** `app/src/main/assets/curriculum/math_seed.json`

Estructura principal (semilla actual inspeccionada):
- `version`: 1
- `formulas`: 22
- `exerciseTemplates`: 54
- `reactionPresets`: 6

**Qué contiene cada bloque:**
- **`formulas`**: explicación matemática por nivel/operación (`id`, `unitId`, `levelNumber`, `operation`, `title`, `expression`, `steps`...).
- **`exerciseTemplates`**: moldes de ejercicios (`promptTemplate`, `expectedTemplate`, `visualKind`, `variables`, `difficulty`, `formulaId`).
- **`reactionPresets`**: frases/emociones de Haru según rango de maestría (`minMastery/maxMastery`).

**Decisión de diseño:** separar contenido (JSON) de lógica (Kotlin). Así se puede ajustar contenido curricular sin reescribir el motor.

### 1.5 La base de datos local: `HaruDatabase` (Room/SQLite)

**Archivo:** `app/src/main/java/com/haru/math/data/local/HaruDatabase.kt`

Piezas técnicas reales:
- `@Database(...)` versión `1` (`HaruDatabase.VERSION`) y nombre `haru_math.db`.
- Registra entidades: `StudentEntity`, `TopicMasteryEntity`, `LessonSessionEntity`, `ExerciseAttemptEntity`, `HaruReactionPresetEntity`, `MathFormulaEntity`, `FormulaStepEntity`, `ExerciseTemplateEntity`.
- Expone DAOs: `studentDao()`, `topicMasteryDao()`, `lessonSessionDao()`, `exerciseAttemptDao()`, `mathFormulaDao()`, `exerciseTemplateDao()`, `haruReactionPresetDao()`.
- `create(context)` construye la BD con:
  - `Room.databaseBuilder(..., HaruDatabase::class.java, DATABASE_NAME)`
  - `setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)` (WAL, mejor lectura/escritura local)
  - `addMigrations(*HaruMigrations.ALL)`

**Analogía:** Room es el archivero con cajones etiquetados (tablas). Los DAO son los formularios oficiales para guardar/buscar sin revolver todo a mano.

### 1.6 El bibliotecario que siembra: `CurriculumSeeder`

**Archivo:** `app/src/main/java/com/haru/math/data/local/seed/CurriculumSeeder.kt`

Funciones y comportamiento real:
- `seedFromAssets(assetPath = "curriculum/math_seed.json")`: lee el JSON desde `assets`.
- `seed(rawJson)`: parsea con `kotlinx.serialization` y guarda en Room dentro de `database.withTransaction { ... }`.
- Hace `upsertAll(...)` de fórmulas, plantillas y presets.
- Reemplaza pasos por fórmula: `replaceSteps(formula.id, steps)`.
- Devuelve `SeedResult(formulas, steps, templates, presets)`.

**Idempotente (decisión clave):** si se ejecuta dos veces, no duplica basura; actualiza/reemplaza por IDs estables. Esto hace seguro sembrar al iniciar.

```mermaid
flowchart LR
    A[math_seed.json\nassets/curriculum] --> B[CurriculumSeeder.seedFromAssets]
    B --> C[Json.decodeFromString<CurriculumSeedDto>]
    C --> D[Room.withTransaction]
    D --> E[MathFormulaDao.upsertAll + replaceSteps]
    D --> F[ExerciseTemplateDao.upsertAll]
    D --> G[HaruReactionPresetDao.upsertAll]
    E --> H[(HaruDatabase / SQLite)]
    F --> H
    G --> H
```

### 1.7 La fábrica de ejercicios: `CatalogExerciseFactory`

**Archivo:** `app/src/main/java/com/haru/math/domain/math/CatalogExerciseFactory.kt`

#### Analogía
Una plantilla es como una **receta**: "Hay {a} manzanas y {b} peras, ¿cuántas hay en total?". 
La fábrica elige números válidos, cocina la receta y entrega un ejercicio listo.

#### Funciones reales (cómo trabaja)

| Función | Qué hace | Por qué importa |
|---|---|---|
| `supports(template)` | Verifica si la plantilla es usable (tiene `visualKind` y operación soportada; para COUNT acepta `{count}`, `{symbol}` o placeholder numérico simple) | Evita cargar plantillas que la UI/motor no sabrían pintar/evaluar |
| `resolve(template, attempt)` | Resuelve variables, valida rangos/constraints, renderiza prompt+respuesta | Genera un ejercicio concreto y determinista |
| `resolveDistinct(template, limit)` | Busca hasta `limit` variantes con respuestas esperadas distintas | Crea condiciones diversas (N dinámicas) para un nivel |
| `build(template, spec, base, attempt, speech)` | Combina plantilla resuelta con ejercicio base y payload pedagógico | Entrega un `Exercise` enriquecido para UI/tutor |

#### Detalles técnicos importantes (del código real)
- `resolveVariables(...)`:
  - asigna variables libres con `pick(...)` (determinista, basado en hash de plantilla/variable/seed);
  - resuelve variables con `expression` en pasadas sucesivas (soporta dependencias).
- `render(...)`:
  - reemplaza placeholders;
  - para comparaciones calcula `symbol` (`<`, `=`, `>`) comparando `a` y `b`.
- `respectsArithmeticConstraints(...)`:
  - asegura divisiones exactas (`share`, `quotient`) y fracciones válidas (`part` múltiplo de 4 cuando aplica).
- `visualFor(...)` adapta `VisualSpec` según `VisualKind` (COUNT_OBJECTS, TENS_ONES, BLOCKS, BALANCE, NUMBER_LINE, GROUP_ROWS, PIE).

```mermaid
flowchart TD
    T[ExerciseTemplate desde Room] --> S{supports?}
    S -- No --> X[Se descarta / fallback procedural]
    S -- Sí --> R[resolve / resolveDistinct]
    R --> V[resolveVariables + pick determinista]
    V --> Ck[withinDeclaredRanges + respectsArithmeticConstraints]
    Ck --> P[render prompt/expected\ny símbolo < = > si aplica]
    P --> B[build -> Exercise + VisualSpec + pedagogía]
    B --> E[FiveConditionEngine / LessonViewModel]
```

### 1.8 Diagrama Entidad-Relación (ER) de la "BD inteligente"

> El siguiente `erDiagram` conecta las entidades pedidas: `formulas`, `formula_steps`, `exercise_templates`, `lesson_sessions`, `topic_mastery`.
> Nota de mapeo técnico real: en Room se llaman `math_formulas` y tabla/entidad `students` también existe (`StudentEntity`) y es referenciada por sesiones/intentos/maestría.

```mermaid
erDiagram
    MATH_FORMULAS ||--o{ FORMULA_STEPS : "tiene pasos"
    MATH_FORMULAS ||--o{ EXERCISE_TEMPLATES : "inspira plantillas"
    STUDENTS ||--o{ LESSON_SESSIONS : "abre sesiones"
    STUDENTS ||--o{ TOPIC_MASTERY : "acumula maestria"
    STUDENTS ||--o{ EXERCISE_ATTEMPTS : "realiza intentos"
    LESSON_SESSIONS ||--o{ EXERCISE_ATTEMPTS : "contiene"

    MATH_FORMULAS {
        string id PK
        int unit_id
        int level_number
        string operation
        string title
        string expression
        string description
        string tags
    }

    FORMULA_STEPS {
        string formula_id PK,FK
        int step_order PK
        string instruction
        string expression
    }

    EXERCISE_TEMPLATES {
        string id PK
        int unit_id
        int level_number
        string operation
        string prompt_template
        string expected_template
        string visual_kind
        int difficulty
        string variables_json
        string formula_id FK
    }

    STUDENTS {
        string id PK
        string display_name
        int age
        long created_at
        string avatar_id
    }

    LESSON_SESSIONS {
        string id PK
        string student_id FK
        int unit_id
        int level_number
        int exercises_total
        int exercises_solved
        long started_at
        long completed_at
    }

    TOPIC_MASTERY {
        string student_id PK,FK
        string topic PK
        int correct_count
        int total_count
        float ema_score
        int streak
        long last_practiced
    }
```

### 1.9 Ejemplo concreto (del seed real) de "molde -> ejercicio"

Ejemplo real en `math_seed.json`:
- Plantilla `u1-t02` (`COUNT_OBJECTS`): `"Toca y cuenta: ¿cuántos objetos ves?"` con variable `count` 1..5.
- `CatalogExerciseFactory.resolveDistinct(...)` puede producir variantes con respuestas `1..5` (distintas).
- `FiveConditionEngine` toma esas variantes y arma condiciones `C1..CN` (N dinámico).

Esto explica por qué el niño ve ejercicios parecidos pero no idénticos "hardcodeados" uno por uno.

## Paso 2: Crear el Motor de Progresión Dinámica (`FiveConditionEngine` y el *Shuffle Bag*)

### 2.1 Analogía cotidiana (la baraja mezclada)
Imagina que el maestro tiene una **baraja de tarjetas** para un mismo nivel:
- cada tarjeta es un reto (una "condición");
- no siempre vienen en el mismo orden;
- si aciertas una tarjeta, se marca como "lista";
- si fallas, la tarjeta vuelve al juego (no te castiga bloqueándote), pero el sistema intenta no repetirte la misma inmediatamente;
- el nivel se termina cuando **todas** las tarjetas están marcadas.

Eso es el `FiveConditionEngine` + `ShuffleBag`.

### 2.2 Qué se fabrica en este paso
1. Modelo `Condition` (una tarjeta de reto).
2. `FiveConditionEngine` (reglas de avance, acierto, error, completitud).
3. `ShuffleBag` (bolsa/baraja mezclada para sacar la siguiente condición).
4. Conexión con `LessonViewModel` (`setupCondition`, `onStrokeCorrect`, `onCountComplete`, `completeLevel`).

**Por qué después del Paso 1:** primero necesitas el contenido (plantillas/ejercicios), luego decides cómo se recorren.

### 2.3 Cómo funciona técnicamente (nombres reales)

**Archivo:** `app/src/main/java/com/haru/math/domain/math/FiveConditionEngine.kt`

#### Estructura real
- `class FiveConditionEngine` (constructor privado + constructores/fábricas):
  - `constructor(templates, levelId, factory = CatalogExerciseFactory())`
  - `companion object fun fromConditions(conditions, levelId)` (fallback procedural)
  - `companion object fun buildConditions(templates, factory)`
- `data class Condition(...)`:
  - `id` (`C1`, `C2`...)
  - `expectedResult` (lo que se considera correcto)
  - `expectedCount` (para conteo táctil)
  - `visualSpec` (qué dibujar)
  - `formulaStep` (texto/paso)
  - `completed: Boolean`
- `internal class ShuffleBag(random = Random.Default)`:
  - `refill(indices)`
  - `drawExcluding(exclude)`
  - `isEmpty() / size()`

#### Reglas clave implementadas
- **N dinámico (1..5), nunca fijo a 5:** `totalCount() = conditions.size`; `buildConditions()` calcula `target = pools.sumOf { ... }.coerceIn(1, 5)`.
- **Sin repetición inmediata al fallar (cuando hay alternativa):** `drawExcluding(exclude)` busca otro índice distinto; si solo queda uno, lo devuelve.
- **Acierto (`onCorrect()`):** marca `completed = true`, repone bolsa con pendientes (`refillBag()`), avanza (`advanceToNext()`).
- **Fallo (`onIncorrect()`):** repone bolsa con pendientes y avanza/sortea otra condición (la condición fallada sigue pendiente porque no se marcó completa).
- **Nivel completo (`isLevelComplete()`):** `conditions.isNotEmpty() && conditions.all { it.completed }`.
- **`exerciseUuid()` único por presentación:** cada vez que se avanza se genera `UUID.randomUUID().toString()` (`nextExerciseUuid()`), útil para rastrear el intento/presentación actual.

### 2.4 Diagrama de estados del motor (ciclo de una condición)

```mermaid
stateDiagram-v2
    [*] --> CargandoNivel
    CargandoNivel --> CondicionActiva: buildConditions()/fromConditions() + drawNext()
    CondicionActiva --> EvaluandoRespuesta: onObjectTapped/checkCountComplete\nonStrokeEnd/check
    EvaluandoRespuesta --> CondicionCompletada: respuesta correcta
    EvaluandoRespuesta --> CondicionPendiente: respuesta incorrecta

    CondicionCompletada --> BolsaRepuesta: refillBag() (solo pendientes)
    CondicionPendiente --> BolsaRepuesta: refillBag() (sigue pendiente)

    BolsaRepuesta --> CondicionActiva: advanceToNext() / drawExcluding(last)
    BolsaRepuesta --> NivelCompletado: no quedan pendientes y all completed
    NivelCompletado --> [*]

    note right of CondicionPendiente
      No se marca completed.
      Se muestra feedback (flash rojo/voz).
      El niño puede reintentar y el motor
      evita repetir la misma si hay otra.
    end note
```

### 2.5 Diagrama de flujo completo de evaluación (UI + motor)

```mermaid
flowchart TD
    A[LessonViewModel.loadLevel] --> B[Consulta catalog.templatesFor\n(unit, levelNumber global)]
    B --> C{¿Hay templates válidos?}
    C -- Sí --> D[FiveConditionEngine(templates, levelId)]
    C -- No --> E[MathEvaluationEngine.generate + fromConditions\n(fallback procedural)]
    D --> F[setupCondition(current, spec)]
    E --> F
    F --> G[Niño responde]
    G --> H{Tipo de interacción}
    H -- Conteo --> I[onObjectTapped -> checkCountComplete]
    H -- Trazo/Comprobar --> J[onStrokeEnd/check -> recognizeAnswer + AnswerMatcher]
    I --> K{¿Correcto?}
    J --> K
    K -- Sí --> L[engine.onCorrect / completeCount path\n+ speak celebracion]
    K -- No --> M[triggerRedFlashAndAutoErase\n(350ms) + speak empatia\ncondición sigue pendiente]
    L --> N{engine.isLevelComplete?}
    N -- No --> O[advanceToNextCondition -> setupCondition]
    N -- Sí --> P[completeLevel -> persistencia + celebración + navegación diferida]
    M --> G
    O --> G
```

### 2.6 "Baraja/Shuffle Bag" explicado visualmente (ASCII)

```text
Nivel con 4 condiciones (N=4):  [C1] [C2] [C3] [C4]

1) Inicio: se meten índices pendientes en la bolsa y se mezclan
   Bolsa (shuffle):  [C3, C1, C4, C2]
   Sale: C3  (current)

2) Niño FALLA C3
   - C3.completed = false (sigue pendiente)
   - refillBag() con pendientes [C1,C2,C3,C4] y mezcla
   Bolsa: [C2, C4, C1, C3]
   - drawExcluding(C3) evita repetir C3 si hay otra
   Sale: C2

3) Niño ACIERTA C2
   - C2.completed = true
   - refillBag() con pendientes [C1,C3,C4]
   Bolsa: [C4, C1, C3]
   Sale: C4

... se repite hasta que todas quedan completed=true => nivel completo.
```

### 2.7 Decisiones de diseño (por qué así)

- **No bloquear al niño por un error:** un fallo no "rompe" el nivel; la condición queda pendiente y el flujo continúa con feedback suave.
- **N dinámico:** respeta contenido real disponible (no todos los niveles rinden 5 variantes únicas); evita huecos artificiales.
- **`exerciseUuid()` por presentación:** cada aparición de condición tiene identidad propia (útil para trazabilidad/intentos).
- **Separación de responsabilidades:** el motor decide progresión; `LessonViewModel` decide UI/voz; `LearningRecorder` decide persistencia.

---

## Paso 3: Diseñar la Pizarra Táctil, el Conteo Estricto y el Reconocimiento de Tinta

### 3.1 Analogía cotidiana
Piensa en una mesa de trabajo infantil:
- a un lado hay **objetos para contar** (manzanas/bloques);
- al otro lado hay una **hoja para escribir**;
- la maestra mira si tocaste bien y si escribiste bien;
- si te equivocas, te borra suavemente la hoja y te anima a intentar otra vez.

En la app, eso se construye con `LessonScreen` + `ExerciseScreen` + `ProceduralVisual` + `TracingCanvas` + `DigitRecognizer` + `AnswerMatcher`.

### 3.2 Maqueta ASCII de la pantalla (layout responsivo real)

```text
┌────────────────────────────── TELÉFONO / TABLET ──────────────────────────────┐
│ TopStatusBar:  "Nivel 1.2"   🔥 racha   ⭐ estrellas   [⚙ Ajustes]             │
├───────────────────────────────────────────────────────────────────────────────┤
│ PedagogicalCoach (burbuja/guía)                                               │
│  "Toca y cuenta..." / "Paso X..."                                             │
├───────────────────────────────────────────────────────────────────────────────┤
│ Área de trabajo (BoxWithConstraints)                                          │
│  ┌───────────────────────────┬──────────────────────────────────────────────┐  │
│  │  ProceduralVisual         │  TracingCanvas (pizarra táctil)              │  │
│  │  (objetos / bloques /     │  - guía punteada/tenue según scaffold        │  │
│  │   recta / pastel / etc.)  │  - trazo continuo con el dedo                │  │
│  │  [toque = conteo]         │  - zonas lógicas (top/bottom/left/right)     │  │
│  └───────────────────────────┴──────────────────────────────────────────────┘  │
│  Altura pizarra/área visual:                                                 │
│   - compacto (<700dp alto): 48% del alto útil (maxHeight * 0.48f)            │
│   - grande  (>=700dp):      42% del alto útil (maxHeight * 0.42f)            │
├───────────────────────────────────────────────────────────────────────────────┤
│ [Limpiar] [Comprobar*] [Pista]   (*solo si NO es single_digit)               │
│ [Contar de nuevo] (solo si hubo conteo)                                      │
│                                                                   (Haru 🤖)  │
└───────────────────────────────────────────────────────────────────────────────┘
```

**Referencia técnica real (código):**
- `LessonScreen.kt`: usa `BoxWithConstraints`; calcula `isCompact = maxHeight < 700.dp`; `whiteboardHeight = maxHeight * if (isCompact) 0.48f else 0.42f`.
- Botones: `Limpiar` (`viewModel.clear()`), `Pista` (`viewModel.requestHint()`), `Comprobar` solo si `!viewModel.state.isSingleDigit`.
- `ExerciseScreen.kt` coloca `ProceduralVisual` (izq/arriba visualmente) y `TracingCanvas` (pizarra) en una `Row`.

### 3.3 Conteo estricto (no tocar la misma manzana dos veces)

#### Analogía
Si cuentas caramelos en una mesa, no debes contar el mismo caramelo dos veces. Por eso cada caramelo recibe una marca mental: "este ya lo conté".

#### Implementación técnica real
- **Modelo:** `CountableObject(index, ordinal, position, isCounted=false)` en `LessonViewModel.kt`.
- **Construcción:** `buildCountableObjects(visualSpec)` crea 0..20 objetos según `visualSpec.count`.
- **Toque:** `onObjectTapped(index)`:
  - si índice inválido: ignora;
  - si `obj.isCounted == true`: habla `"Esa ya está contada, toca otra"` (emoción `ANIMO_CURIOSO`);
  - si no contado: marca `isCounted = true`, habla ordinal (`toString()`), activa `showCountReset`, llama `checkCountComplete()`.
- **Compleción:** `checkCountComplete()` compara contados vs `currentCondition.expectedCount` y dispara `onCountComplete()`.
- **Reinicio:** `resetCounting()` pone todos `isCounted=false` y oculta botón de reset.

**Dónde entra el toque en la UI:** `ProceduralVisual` (en `ProceduralArtCanvas.kt`) detecta el toque (`detectTapGestures`) y calcula el índice tocado en la grilla de objetos; luego llama `onObjectTapped(index)`. También soporta cesta vacía (`count == 0`) con pulso visual.

### 3.4 Pizarra táctil (`TracingCanvas`) y ciclo de trazo

**Archivo:** `app/src/main/java/com/haru/math/graphics/TracingCanvas.kt`

Qué hace:
- Dibuja fondo blanco redondeado y borde.
- Según `scaffold` (nivel de ayuda):
  - `FULL_TRACE`: guía punteada del dígito (plantilla vectorial).
  - `FAINT_HINT`: guía tenue/cajas.
  - `FREE_DRAW`: sin guía.
- Si la respuesta esperada es fracción (`expectedSymbol.contains('/')`), separa zonas superior/inferior (numerador/denominador) y dibuja la raya.
- Captura puntero con `awaitEachGesture()` / `awaitFirstDown()`:
  - guarda puntos del trazo,
  - llama `onStrokesChanged(...)` mientras dibuja,
  - llama `onFingerMove(...)` (para mirada del avatar),
  - al levantar el dedo (`ACTION_UP` efectivo) llama `onStrokeEnd(submission())`.
- `clearSignal` externo borra el canvas (cuando ViewModel incrementa señal).

### 3.5 Reconocimiento de tinta y validación de respuesta

#### Piezas reales
- `LessonViewModel.recognizeAnswer(...)` decide estrategia según tipo de respuesta:
  - comparación `<, =, >` -> `recognizeComparisonSymbol(...)` (heurística geométrica propia).
  - dígito único -> `DigitRecognizer.recognizeSingleStroke(...)` + fallback `recognizeSimple()` + `normalize()`.
  - multi-dígito/fracción -> `DigitRecognizer.recognizeSimple()` + `normalize()`.
- `AnswerMatcher.matches(...)` compara respuesta normalizada y acepta equivalencias (fracciones equivalentes, símbolos normalizados, etc.).
- `LessonViewModel.onStrokeEnd()` / `check()` marcan evaluación y disparan acierto/fallo.

#### Ilustraciones ASCII de trazos (ejemplos pedagógicos)

**Dígito 4 (trazo continuo, un solo gesto):**
```text
Inicio ●
        │
        │
        │
        └───────┐
                │
                ●  (sigue el gesto sin levantar demasiado pronto)
   Idea: baja, cruza, sube/cierra el gesto del 4
```

**Dígito 5 (trazo continuo):**
```text
   ┌────────● Inicio
   │
   │
   └──────┐
          │
   ●──────┘  Fin
   Idea: techo horizontal, baja, curva hacia la derecha
```

**Cero (óvalo cerrado):**
```text
      ╭──────╮
     ╭        ╮
     │        │
     ╰        ╯
      ╰──────╯
   (trazo cerrado, proporción de óvalo)
```

**Comparación `<` y `=` (símbolos):**
```text
   "<" (menor que)                 "=" (igual)
        /\
       /  \                        ─────────
      /    \                       ─────────
     /      \
    <        (punta a la izquierda)
```

> Nota técnica: el reconocedor usa heurísticas geométricas (cambios de dirección, bbox, cierre de óvalo, relación ancho/alto) y normalización de "lookalikes" (ej. `O`->`0`, `S`->`5`).

### 3.6 Ciclo visual de error (flash rojo 350 ms + auto-borrado sin bloqueo)

#### Analogía
La maestra no grita ni congela la clase: hace una marca roja suave, borra la hoja y te dice con calma "intenta otra vez".

#### Implementación real
- `LessonViewModel.triggerRedFlashAndAutoErase()`:
  - cancela job previo (`redFlashJob?.cancel()`),
  - pone `showRedFlash = true` e `isEvaluating = false`,
  - lanza corrutina `delay(350)`,
  - al terminar: apaga flash y hace `clearSignal = state.clearSignal + 1` (auto-borrado),
  - habla `"No levantes el dedo hasta terminar el número"` con `HaruEmotion.EMPATIA_SUAVE`.
- `LessonScreen` pinta overlay rojo suave cuando `showRedFlash` es true.
- `TracingCanvas` observa `clearSignal` y limpia trazos (`LaunchedEffect(clearSignal)`).

```mermaid
sequenceDiagram
    participant N as Niño
    participant TC as TracingCanvas
    participant VM as LessonViewModel
    participant DR as DigitRecognizer/AnswerMatcher
    participant UI as LessonScreen

    N->>TC: Dibuja y levanta el dedo
    TC->>VM: onStrokeEnd(InkSubmission)
    VM->>DR: recognizeAnswer() + matches()
    DR-->>VM: incorrecto
    VM->>UI: showRedFlash=true (overlay rojo)
    VM->>VM: delay(350ms)
    VM->>UI: showRedFlash=false + clearSignal++
    UI->>TC: clearSignal cambia => borra trazos
    VM->>UI/Avatar: speak("No levantes el dedo..." EMPATIA_SUAVE)
    Note over VM,UI: No se bloquea la lección; el niño reintenta
```

---

## Paso 4: Dar Vida a la Profesora Virtual Haru (Avatar, Encuadres, Voz e IA)

### 4.1 Analogía cotidiana
Haru es como una **maestra en videollamada** dentro de la app:
- cambia su **cara/actitud** según lo que pase (explica, celebra, anima);
- puede aparecer en **modo normal**, en **modo enfoque grande**, o solo con **la mano** para contar;
- escucha cuando el niño toca el micrófono;
- piensa una respuesta pedagógica (IA);
- responde con voz y mueve la boca al ritmo del audio.

### 4.2 Piezas que se construyen (orden recomendado)

```mermaid
flowchart TD
    A[1) Definir emociones y directivas\nTutorModels/VoicePorts] --> B[2) Controlador de estado del avatar\nAvatarControllerImpl]
    B --> C[3) Widget visual del avatar\nHaruAvatarWidget + HaruAvatarCornerWidget]
    C --> D[4) Motor de voz local/remota\nVoiceManager + NativeTtsEngine + ElevenLabs]
    D --> E[5) Entrada de voz\nVoskVoiceListener]
    E --> F[6) Tutor IA\nHaruPromptBuilder + GeminiTutorClient]
    F --> G[7) Orquestación en ViewModel/UI\nLessonViewModel / HaruMathApp]
```

### 4.3 Ilustraciones ASCII: encuadres y modo insignia de Haru

#### A) Widget de esquina (expandido) + insignia contraíble (48 dp)

```text
PANTALLA DE LECCIÓN (esquina inferior derecha)
┌──────────────────────────────────────────────────────────────┐
│                                                              │
│   [contenido de clase]                                       │
│                                                              │
│                                              ┌───────────┐   │
│                                              │  HARU     │   │
│                                              │  (cara)   │   │  <- Expandido
│                                              │  avatar   │   │     compacto: 96x115 dp
│                                              └───────────┘   │     grande: 115x135 dp
│                                                ◦ ◦ ◦ (asa)   │  <- arrastre para colapsar
└──────────────────────────────────────────────────────────────┘

Modo contraído (insignia):
                                                       ╭────╮
                                                       │👀🙂│  <- 48 dp circular
                                                       ╰────╯
Tap = expandir | Long press = acción de avatar (onAvatarTapped)
```

#### B) Encuadres de presentación (`HaruPresentationDirective`)

```text
1) NORMAL_SIDE (normal, acompañando)
   ┌──────────────────────────────────────┐
   │  Pizarra / contenido                 │
   │                               [Haru] │  tamaño normal
   └──────────────────────────────────────┘

2) FULL_SCREEN_FOCUS (enfoque grande)
   ┌──────────────────────────────────────┐
   │          [  HARU GRANDE  ]           │
   │          (más zoom/centro)           │
   │      contenido pasa a segundo plano  │
   └──────────────────────────────────────┘

3) CORNER_HAND_ONLY (solo mano para contar)
   ┌──────────────────────────────────────┐
   │  Objetos para contar                 │
   │                         ╭───╮        │
   │                         │✋ │        │  solo mano/gesto (zoom menor)
   │                         ╰───╯        │
   └──────────────────────────────────────┘
```

**Referencia técnica real:**
- `HaruAvatarCornerWidget.kt`:
  - tamaños responsivos: `expandedWidth/Height` (96x115 compacto, 115x135 grande), `badgeSize = 48.dp`.
  - `isCollapsed` se auto-expande si `emotion == CELEBRACION_NIVEL/EUFORIA`, `interactionState == SPEAKING` o `presentationDirective == FULL_SCREEN_FOCUS`.
  - insignia circular dibuja ojos/sonrisa con `Canvas`.
  - asa de arrastre (3 puntitos) colapsa al soltar.
- `HaruAvatarWidget.kt`:
  - recibe `AvatarController` (estado), `interactionState`, `micRmsLevel`, `pcmMouthProvider`, `framingMode`.
  - sincroniza `AIAvatarController` (gesto/emoción/mirada/boca/encuadre).
  - aplica transformaciones por directiva (`FULL_SCREEN_FOCUS`, `CORNER_HAND_ONLY`, `NORMAL_SIDE`).
- `AvatarControllerImpl.kt` (`state/`): expone `StateFlow` de `emotion`, `mouthAmplitude`, `eyeTarget`, `listening`, `framing`, `presentationDirective`.

### 4.4 Voz de Haru: cómo se construye y por qué

#### Analogía
Haru tiene dos formas de hablar:
- una **voz de internet premium** (si los padres la configuran),
- y una **voz nativa del dispositivo** como respaldo seguro.
Si falla internet o no hay clave, Haru igual puede hablar.

#### Implementación técnica real (`VoiceManager.kt`)
- `VoiceManager` implementa `VoiceOutput` y centraliza salida de voz.
- Elige motor:
  - `ELEVEN_LABS` si `useElevenLabsProvider()` y `elevenLabs.isConfigured()`;
  - si no, `NativeTtsEngine` (TTS nativo).
- Expone estado observable: `speaking` (`StateFlow<Boolean>`), `lastEngine`.
- `speak(text, emotion, onAmplitude, onDone)`:
  - detiene voz previa (`stop()`),
  - marca `_speaking = true`,
  - envía amplitud al avatar (lip-sync) mediante callback `onAmplitude`,
  - al terminar restaura `_speaking=false` y amplitud 0.
- `speakLesson(...)` reutiliza la misma ruta (consistencia de voz/lip-sync).
- `speakReply(raw, ...)` parsea etiqueta emocional con `HaruPromptBuilder.parseReply(...)` y luego habla.

#### TTS nativo (`NativeTtsEngine.kt`)
- Usa `android.speech.tts.TextToSpeech` en español (`es_ES`).
- Prioriza voces femeninas (`femaleMarkers`) y evita masculinas (`maleMarkers`) cuando puede.
- Ajusta `pitch` y `speechRate` por emoción (`HaruEmotion`).
- Genera envolvente sintética de amplitud (`SyntheticEnvelope`) para mover la boca aunque no haya PCM real.

### 4.5 Oído de Haru: micrófono offline con Vosk

**Archivo:** `data/voice/VoskVoiceListener.kt` (implementa `SpeechInput`)

- Verifica permiso `RECORD_AUDIO`.
- No escucha mientras Haru habla (`speakingProvider()`), para evitar eco.
- Captura audio 16 kHz mono PCM16 con `AudioRecord`.
- Usa `Vosk` (`Model` + `Recognizer`) para parcial/final (`partial`, `text`).
- Devuelve `SpeechResult(transcript, note)` al terminar por silencio/timeout/parada manual.
- `warmUp()` prepara modelo en segundo plano.

### 4.6 Cerebro tutor (IA): Gemini + prompt pedagógico

**Archivos:** `data/tutor/GeminiTutorClient.kt`, `domain/tutor/HaruPromptBuilder.kt`

- `HaruPromptBuilder.buildSystemInstruction(context)` crea instrucciones estrictas:
  - empezar con `[EMOCION:...]`,
  - enseñar objetivo pedagógico,
  - cero spoilers si respuesta incorrecta,
  - máximo 2-3 oraciones,
  - español cálido y sencillo.
- `HaruPromptBuilder.parseReply(raw)` extrae emoción y texto limpio.
- `GeminiTutorClient.ask(context)` / `askDebug(context)`:
  - arma request JSON (system + user + generationConfig),
  - llama a Gemini (`generateContent`) con fallback de modelos,
  - maneja errores (clave faltante, 401/403, 503 alta demanda),
  - devuelve `TutorReply` (y en debug, latencia + raw).

### 4.7 Diagrama de secuencia (micrófono → razonamiento → voz → labios)

```mermaid
sequenceDiagram
    participant Niño as Niño
    participant UI as HaruMathApp / UI Avatar
    participant Vosk as VoskVoiceListener
    participant VM as LessonViewModel/Orquestador
    participant Prompt as HaruPromptBuilder
    participant Gemini as GeminiTutorClient
    participant Voice as VoiceManager
    participant TTS as NativeTtsEngine/ElevenLabs
    participant Avatar as AvatarControllerImpl + HaruAvatarWidget

    Niño->>UI: Toca a Haru (micrófono)
    UI->>Vosk: startListening() (si hay permiso y Haru no habla)
    Vosk-->>VM: awaitTranscript() / SpeechResult
    VM->>Prompt: buildSystemInstruction + buildUserMessage(context)
    VM->>Gemini: ask()/askDebug(context)
    Gemini-->>VM: TutorReply (emocion + texto)
    VM->>Voice: speakReply() / speak(text, emotion)
    Voice->>TTS: reproducir audio (o TTS nativo)
    Voice->>Avatar: onAmplitude() / speaking=true
    Avatar-->>UI: boca se mueve + estado SPEAKING
    TTS-->>Voice: onDone()
    Voice->>Avatar: amplitud=0 / speaking=false
    Avatar-->>UI: vuelve a IDLE (o estado correspondiente)
```

### 4.8 Decisiones de diseño (voz/avatar/IA)
- **Desacople por interfaces/puertos:** `AvatarController`, `VoiceOutput`, `SpeechInput` permiten cambiar implementación sin romper UI.
- **Fallback seguro:** si ElevenLabs falla/no está configurado, TTS nativo mantiene la experiencia.
- **No escuchar mientras habla:** evita eco y transcripciones contaminadas.
- **Feedback emocional consistente:** una misma emoción viaja de lógica/tutor a voz y a avatar.

---

## Paso 5: Conectar el Mapa de Niveles, el Guardado de Progreso y las Pruebas de Calidad

### 5.1 Analogía cotidiana
Piensa en un **mapa de aventura** pegado en la pared del salón:
- cada nivel es una casilla del camino;
- las casillas completadas se marcan con corona/estrella;
- la siguiente casilla se abre solo cuando terminaste la anterior;
- el cuaderno del maestro guarda quién aprobó qué, para que al volver mañana no se pierda.

En Haru Math eso lo hacen `MapViewModel`, `LearningRecorder`, `OfflinePedagogyRepository` y Room.

### 5.2 Cómo se conecta este paso (orden de construcción)

```mermaid
flowchart TD
    A[1) Definir nodos del currículo\nCurriculumRepository + LevelId/NodeType] --> B[2) Persistir sesiones/intentos\nLearningRecorder + DAOs Room]
    B --> C[3) Derivar progreso del mapa\nOfflinePedagogyRepository]
    C --> D[4) Exponer estado de UI\nMapViewModel]
    D --> E[5) Renderizar mapa y navegar\nLevelMapScreen + HaruMathApp.navigate]
    E --> F[6) Validar con tests\nCurriculumSeedCoverageTest + suite unitaria]
```

### 5.3 Guardado de progreso: `LearningRecorder` (el cuaderno)

**Archivo:** `data/repository/LearningRecorder.kt`

#### Analogía
Es la secretaria del salón: cuando empieza una lección abre una hoja de sesión; cuando el niño responde, registra el intento; cuando termina, cierra la hoja con el resultado.

#### Funciones técnicas reales
- `startLevel(levelId, totalExercises)`:
  - asegura estudiante (`ensureStudent()`), crea sesión en Room si no existe (`LessonSessionRepository.start`).
- `recordAttempt(exercise, diagnosis, isCorrect, userAnswer)`:
  - garantiza sesión, crea `ExerciseAttempt` y lo guarda (`ExerciseAttemptRepository.save`).
- `completeLevel(levelId, totalExercises, exercisesSolved)`:
  - asegura sesión, ajusta totales, marca completada (`LessonSessionRepository.complete`).
- Usa `Mutex` para atomicidad y `TopicKeys.forLevel(levelId, operation)` para clave estable de maestría.

**Dato importante:** el total de ejercicios se guarda dinámico (`totalExercises`/`exercisesSolved`), compatible con el motor N dinámico.

### 5.4 Desbloqueo del mapa: `OfflinePedagogyRepository` (el sello de completado)

**Archivo:** `data/repository/OfflinePedagogyRepository.kt`

#### Analogía
No usa un cuaderno aparte para el mapa: mira directamente las hojas de sesión ya firmadas ("aprobado") y con eso marca las casillas.

#### Implementación real
- Implementa `ProgressRepository`.
- Observa sesiones de Room (`sessionDao.observeForStudent(studentId)`).
- Considera completado cuando:
  - `completedAt != null`
  - `exercisesSolved >= exercisesTotal`
  - `exercisesTotal > 0`
- Convierte `levelNumber` global a nodo curricular (`lesson-X.Y`, `lab-X`, `chest-X`) con `toCurriculumNodeId()`.
- `markComplete(nodeId)` hace actualización **optimista** en memoria (UI instantánea); la verdad durable viene de Room.
- `reset()` limpia estado y borra sesiones del estudiante.

```mermaid
flowchart LR
    A[LessonViewModel.completeLevel] --> B[LearningRecorder.completeLevel\nRoom: lesson_sessions.completedAt]
    A --> C[progress.markComplete(nodeId)\noptimista en memoria]
    B --> D[(Room / HaruDatabase)]
    D --> E[OfflinePedagogyRepository.observeForStudent]
    E --> F[completed set derivado de sesiones]
    C --> F
    F --> G[MapViewModel.state.completed]
    G --> H[Mapa: nodo COMPLETED / CURRENT / LOCKED]
```

### 5.5 Mapa y desbloqueo: `MapViewModel` + `HaruMathApp`

**Archivos:** `state/MapViewModel.kt`, `ui/HaruMathApp.kt`, `domain/curriculum/CurriculumRepository.kt`

#### Reglas reales
- `MapViewModel.isUnlocked(nodeId)`:
  - si QA unlock activo (`developerUnlock`) => desbloqueado;
  - si ya está completado => desbloqueado;
  - si no tiene previo => desbloqueado;
  - si previo no es lección o previo está completado => desbloqueado.
- `nodeState(node)` devuelve `AVAILABLE_QA`, `COMPLETED`, `CURRENT` o `LOCKED`.
- `lessonIdFor(node)` convierte nodo a `LevelId.raw` (ej. `"1.2"`).
- `HaruMathApp.navigate(node)`:
  - `Lesson` -> `Screen.Exercise(node.lesson.levelId.raw)`
  - `Lab` -> `Screen.Exercise(LevelId(unit,9).raw)` (pasa por ruta de lección/ejercicio)
  - `Chest` -> `Screen.Exercise(LevelId(unit,10).raw)`

#### Diagrama de estados del nodo en el mapa

```mermaid
stateDiagram-v2
    [*] --> LOCKED
    LOCKED --> CURRENT: nodo previo completado\n(o desbloqueo QA)
    CURRENT --> COMPLETED: LessonViewModel.completeLevel()\n+ sesión Room completada
    COMPLETED --> COMPLETED: reinicio de app\n(progreso se deriva de Room)
    LOCKED --> AVAILABLE_QA: developerUnlock = true
    CURRENT --> AVAILABLE_QA: developerUnlock = true
    COMPLETED --> AVAILABLE_QA: developerUnlock = true
```

### 5.6 Cómo se evita perder el avance al cerrar la app

1. **Se escribe en Room** (`HaruDatabase`, tabla `lesson_sessions` vía `LessonSessionRepository.complete`).
2. **Se deriva el progreso** desde Room al observar sesiones (`OfflinePedagogyRepository`), no solo de memoria volátil.
3. **El mapa se actualiza por flujo observable** (`StateFlow`/colección en `MapViewModel`).
4. **En el arranque**, `AppContainer` crea BD/repositorios y el repositorio de progreso vuelve a leer sesiones del estudiante local.

```mermaid
sequenceDiagram
    participant U as Niño
    participant VM as LessonViewModel
    participant LR as LearningRecorder
    participant DB as Room/HaruDatabase
    participant PR as OfflinePedagogyRepository
    participant Map as MapViewModel

    U->>VM: Termina condición N/N
    VM->>LR: completeLevel(levelId,total,solved)
    LR->>DB: complete(sessionId, solved, total, completedAt)
    VM->>PR: markComplete(nodeId) (optimista)
    DB-->>PR: observeForStudent() emite sesiones
    PR-->>Map: completed set actualizado
    Map-->>U: Nodo completado y siguiente desbloqueado
    Note over DB,Map: Al cerrar y reabrir app, el set se reconstruye desde Room
```

### 5.7 Pruebas de calidad (qué validan y por qué importan)

### Prueba clave: `CurriculumSeedCoverageTest` (parametrizada 1..50)
**Archivo:** `app/src/test/java/com/haru/math/CurriculumSeedCoverageTest.kt`

Qué hace:
- carga `math_seed.json` (parser mínimo para test),
- itera niveles `1..50` (`@Parameterized`),
- para cada nivel:
  - obtiene `spec` desde `CurriculumRepository.levelSpec(globalLevel)`,
  - filtra templates del seed por `unitId` + `levelNumber` global,
  - crea `FiveConditionEngine`,
  - verifica `N >= 1` y `N <= 5`,
  - simula respuestas correctas (`engine.onCorrect()`) hasta completar,
  - valida que cada condición tenga respuesta no vacía, auto-matcheable (`AnswerMatcher`) y visual.

**Valor de diseño:** detecta regresiones de contenido (seed) y de motor (completitud) antes de empaquetar APK.

### Suite unitaria del proyecto (estado verificado en esta sesión de trabajo)
- Comando verificado previamente en el proyecto: `./gradlew testDebugUnitTest assembleDebug --no-daemon`
- Resultado reportado: **BUILD SUCCESSFUL**, **158 tests completed, 0 failed**.
- APK debug ensamblado: `app/build/outputs/apk/debug/app-debug.apk` (verificación previa).

> Nota de auditoría: en este documento no se re-ejecutaron tests/ADB/install; se reporta la verificación previa indicada por el contexto de trabajo.

---

## Glosario Ilustrado para No Programadores

> Tabla de traducción rápida: "palabra técnica" -> "qué significa en palabras simples" + "equivalente de la vida real".

| Concepto técnico (proyecto) | Explicación sencilla (1 frase) | Equivalente en la vida real |
|---|---|---|
| **Base de datos Room (SQLite / `HaruDatabase`)** | Lugar dentro del celular donde la app guarda información de forma ordenada y permanente. | Un archivero con cajones etiquetados. |
| **Entity (`*Entity`)** | Molde de una ficha que se guarda en un cajón de la base de datos. | Una ficha de cartulina con campos obligatorios. |
| **DAO (`*Dao`)** | Persona/ventanilla autorizada que sabe guardar, buscar y borrar fichas en el archivero. | La secretaria que atiende el archivo. |
| **Seed (`math_seed.json`)** | Archivo inicial con el contenido maestro de ejercicios, fórmulas y reacciones. | El libro de texto original de la escuela. |
| **CurriculumSeeder** | Proceso que copia el contenido del seed a la base de datos para que la app lo use offline. | El bibliotecario que archiva el libro en fichas. |
| **ViewModel (`LessonViewModel`, `MapViewModel`)** | Cerebro de una pantalla: decide qué mostrar y qué hacer cuando el usuario toca algo. | El coordinador de clase que toma decisiones. |
| **State / `StateFlow`** | Estado actual que la pantalla está mirando para actualizarse en vivo. | El pizarrón de avisos que todos miran. |
| **Compose UI (`LessonScreen`, `ExerciseScreen`)** | La parte visible de la app: botones, textos, pizarra y dibujos. | El salón y los muebles que el niño ve y usa. |
| **Canvas (`TracingCanvas`, `ProceduralVisual`)** | Zona de dibujo donde la app pinta y también detecta trazos/toques. | Una hoja/pizarra donde se dibuja y se señala. |
| **Motor (`FiveConditionEngine`)** | Reglas que deciden qué reto sigue, cuál ya se completó y cuándo termina el nivel. | El árbitro/maestro que lleva la lista de retos. |
| **Condition (`C1..CN`)** | Un reto individual dentro de un nivel. | Una tarjeta de ejercicio. |
| **Shuffle Bag** | Bolsa mezclada de retos pendientes para no repetir siempre el mismo orden. | Una baraja mezclada. |
| **`exerciseUuid()`** | Identificador único para una aparición concreta de un reto. | El número de folio de una hoja de intento. |
| **Template (`ExerciseTemplate`)** | Molde de ejercicio con huecos para rellenar (variables). | Una receta con espacios en blanco. |
| **`CatalogExerciseFactory`** | Fábrica que convierte moldes en ejercicios concretos y válidos. | El maestro que prepara la hoja del día con números nuevos. |
| **`resolveDistinct(...)`** | Busca variantes distintas del mismo molde para que haya variedad. | Preparar varias tarjetas diferentes del mismo tema. |
| **Operación (`Operation`)** | Tipo de matemática que se está practicando (contar, sumar, restar...). | La materia del ejercicio (suma, resta, etc.). |
| **Scaffold (`FULL_TRACE`, `FAINT_HINT`, `FREE_DRAW`)** | Nivel de ayuda visual en la pizarra (mucha guía, poca guía, sin guía). | Rueditas de apoyo en la bicicleta. |
| **`DigitRecognizer`** | Traductor que intenta entender qué número/símbolo dibujó el dedo. | Una maestra leyendo la escritura de un niño. |
| **`AnswerMatcher`** | Juez que compara la respuesta del niño con la esperada (con tolerancias de formato). | Quien revisa el examen con criterio. |
| **`LearningRecorder`** | Componente que guarda sesiones e intentos de aprendizaje. | El cuaderno de notas del alumno. |
| **`OfflinePedagogyRepository`** | Componente que calcula qué niveles están completados leyendo la base local. | La lista de asistencia/logros ya firmada. |
| **API (Gemini / ElevenLabs)** | Servicio externo al que la app puede pedir ayuda (texto o voz). | Llamar por teléfono a un experto fuera de la escuela. |
| **Vosk (`VoskVoiceListener`)** | Sistema que escucha voz y la convierte en texto en el propio dispositivo. | Un oído que transcribe lo que dices. |
| **TTS (`NativeTtsEngine` / VoiceManager)** | Sistema que convierte texto en voz hablada. | Un lector en voz alta. |
| **Avatar / `AvatarControllerImpl`** | Estado y control de la profesora virtual (emoción, boca, mirada, encuadre). | La actriz/maestra animada en escena. |
| **`HaruAvatarCornerWidget`** | Widget de avatar en esquina que se puede contraer a insignia de 48 dp. | Una ventanita flotante de videollamada minimizable. |

### Mini-diagrama de "quién hace qué" (para no perderse)

```mermaid
flowchart LR
    UI[UI / Pantalla] --> VM[ViewModel]
    VM --> ME[Motor de ejercicios]
    VM --> REC[Grabador de aprendizaje]
    REC --> DB[(Room DB)]
    DB --> PR[Repositorio de progreso]
    PR --> MAP[Mapa de niveles]
    VM --> VOZ[VoiceManager / TTS / Vosk]
    VM --> AV[AvatarController]
    VOZ --> AV
```

---

## Anexo A — Evidencia técnica auditada (archivos y puntos clave)

- **Currículo y niveles:** `domain/curriculum/CurriculumRepository.kt` (5 unidades, 50 `LevelSpec`), `CurriculumModels.kt`.
- **Seed y BD:** `assets/curriculum/math_seed.json`, `data/local/seed/CurriculumSeeder.kt`, `data/local/HaruDatabase.kt`, `data/local/entity/CatalogEntities.kt`.
- **Motor dinámico:** `domain/math/FiveConditionEngine.kt` (`Condition`, `ShuffleBag`, `totalCount`, `onCorrect`, `onIncorrect`, `isLevelComplete`, `exerciseUuid`).
- **Orquestación de lección:** `state/LessonViewModel.kt` (`loadLevel`, `setupCondition`, `onObjectTapped`, `onStrokeEnd`, `check`, `triggerRedFlashAndAutoErase`, `completeLevel`).
- **UI pizarra/responsive:** `ui/screens/LessonScreen.kt` (`BoxWithConstraints`, 48%/42%), `ui/exercise/ExerciseScreen.kt`, `graphics/TracingCanvas.kt`, `graphics/ProceduralArtCanvas.kt`.
- **Voz/Avatar/IA:** `data/voice/VoiceManager.kt`, `data/voice/VoskVoiceListener.kt`, `data/voice/NativeTtsEngine.kt`, `data/tutor/GeminiTutorClient.kt`, `domain/tutor/HaruPromptBuilder.kt`, `ui/avatar/HaruAvatarCornerWidget.kt`, `ui/avatar/HaruAvatarWidget.kt`, `state/AvatarControllerImpl.kt`.
- **Progreso/persistencia:** `data/repository/LearningRecorder.kt`, `data/repository/OfflinePedagogyRepository.kt`, `state/MapViewModel.kt`, `ui/HaruMathApp.kt`.
- **Pruebas:** `app/src/test/java/com/haru/math/CurriculumSeedCoverageTest.kt` (parametrizado 1..50).

## Anexo B — Nota de auditoría (solo lectura)

- Este manual se redactó a partir de inspección del código actual del workspace.
- No se modificaron archivos `.kt`, `.json` ni recursos.
- No se ejecutaron `installDebug` ni comandos ADB.
- La compilación/tests citados como "verificación previa" provienen del estado reportado de trabajo anterior (no re-ejecutados en esta auditoría documental).

---

**Fin del manual.**
