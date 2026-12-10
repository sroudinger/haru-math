# REPORTE CONTENIDO 50 NIVELES (1–50)

Inspección de solo lectura. Fuentes: `CurriculumRepository.kt`, `app/src/main/assets/curriculum/math_seed.json`, `CatalogExerciseFactory.kt`, `FiveConditionEngine.kt`, `LessonViewModel.kt`, `TracingCanvas.kt`, `ProceduralArtCanvas.kt`.

Nota: "Condiciones generadas" se calculan reproduciendo la lógica de resolución/selección (`resolveDistinct` + `buildConditions`) y el guardrail actual de U1 en `CatalogExerciseFactory`. El orden en runtime puede variar por ShuffleBag; aquí se lista el conjunto determinista resultante.

## Resumen de incoherencias / errores detectados

| Nivel | Unidad | Local | Título | Estado | Problemas |
|---:|---:|---:|---|---|---|
| 1 | 1 | 1 | Cero, uno y dos | ❌ ERROR DE CONTENIDO | Meta dice 'traza el símbolo sobre la silueta punteada' pero las plantillas son de conteo ('¿Cuántos.../Toca y cuenta...'). Con fix actual se oculta guía en conteo (bien) pero la descripción queda contradictoria. |
| 2 | 1 | 2 | Tres, cuatro y cinco | ❌ ERROR DE CONTENIDO | Meta dice 'traza el número con guía completa' pero prompts son de conteo; con fix actual se oculta guía (bien) pero la descripción queda contradictoria. |
| 7 | 1 | 7 | El diez y las decenas exactas | ❌ ERROR DE CONTENIDO | C1 template u1-t07a operation COUNT != spec PLACE_VALUE; C2 template u1-t07b operation COUNT != spec PLACE_VALUE; C3 template u1-t08 operation COUNT != spec PLACE_VALUE (+2 más) |
| 8 | 1 | 8 | Números de dos cifras 11–99 | ❌ ERROR DE CONTENIDO | Inconsistencia de operación/visual: `u1-t08a` es PLACE_VALUE/TENS_ONES (coherente) pero `u1-t08b` es COUNT/COUNT_OBJECTS siendo el nivel PLACE_VALUE; además el enunciado de u1-t08b ("Cuenta los bloques...") produce conteo de objetos 11-99 (no descompone decena/unidad como promete el título). |
| 10 | 1 | 10 | Cofre Unidad 1: Desafío del Explorador Numérico | ❌ ERROR DE CONTENIDO | Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5). |
| 20 | 2 | 10 | Cofre Unidad 2: Maestro de la Suma | ❌ ERROR DE CONTENIDO | Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5). |
| 30 | 3 | 10 | Cofre Unidad 3: Guardián del Signo Menos | ❌ ERROR DE CONTENIDO | Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5). |
| 40 | 4 | 10 | Cofre Unidad 4: Campeón de las Tablas | ❌ ERROR DE CONTENIDO | Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5). |
| 45 | 5 | 5 | Notaciones ÷ y / | ❌ ERROR DE CONTENIDO | C1 template u5-t05 operation FRACTION != spec DIV; C2 template u5-t05 operation FRACTION != spec DIV; C3 template u5-t05 operation FRACTION != spec DIV (+2 más) |
| 46 | 5 | 6 | Práctica mixta de ambas notaciones | ❌ ERROR DE CONTENIDO | C1 template u5-t06 operation FRACTION != spec DIV; C2 template u5-t06 operation FRACTION != spec DIV; C3 template u5-t06 operation FRACTION != spec DIV (+2 más) |
| 49 | 5 | 9 | Laboratorio 5: Cortador de Fracciones y Reparto | ❌ ERROR DE CONTENIDO | C1 template u5-t09 operation DIV != spec FRACTION; C2 template u5-t09 operation DIV != spec FRACTION; C3 template u5-t09 operation DIV != spec FRACTION (+2 más) |
| 50 | 5 | 10 | Cofre Final: Gran Graduación Matemática con Haru | ❌ ERROR DE CONTENIDO | C1 template u5-t10 operation DIV != spec COUNT; C2 template u5-t10 operation DIV != spec COUNT; Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5). |

## Nivel 1

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **1** | Unidad: **1** | Nivel Local: **1** | Tipo de nodo: **LESSON**
- Título oficial: **Cero, uno y dos**
- Subtítulo/descripción pedagógica: Cuenta 0, 1 o 2 objetos procedurales y traza el símbolo sobre la silueta punteada.
- Operation: `COUNT` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t01`: formulaId=`u1-zero` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `¿Cuántos objetos hay en la cesta vacía?`
  - variables_json: count: min=0 max=0
  - tags: ['cero', 'conteo']
- Template `u1-t02`: formulaId=`u1-count-5` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Toca y cuenta: ¿cuántos objetos ves?`
  - variables_json: count: min=1 max=2
  - tags: ['conteo', '0-2']
- Formula `u1-count-5`: Contar hasta 5 | expr=`1, 2, 3, 4, 5` | desc=Cada objeto se cuenta una sola vez.
  - Paso 1: Toca cada objeto de izquierda a derecha. (voz/expresión: `1, 2, 3…`)
  - Paso 2: El último número dicho es la cantidad total. (voz/expresión: `total = último número`)
- Formula `u1-zero`: El cero | expr=`0` | desc=El cero representa la ausencia de objetos.
  - Paso 1: La cesta está vacía. (voz/expresión: `0 objetos`)
  - Paso 2: Si no hay nada, escribimos 0. (voz/expresión: `0`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t01` / formula `u1-zero`)
  - Enunciado exacto: "¿Cuántos objetos hay en la cesta vacía?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=0 (cesta vacía)
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u1-t02` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C3** (template `u1-t02` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Meta dice 'traza el símbolo sobre la silueta punteada' pero las plantillas son de conteo ('¿Cuántos.../Toca y cuenta...'). Con fix actual se oculta guía en conteo (bien) pero la descripción queda contradictoria.

## Nivel 2

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **2** | Unidad: **1** | Nivel Local: **2** | Tipo de nodo: **LESSON**
- Título oficial: **Tres, cuatro y cinco**
- Subtítulo/descripción pedagógica: Cuenta tocando 3, 4 o 5 objetos y traza el número con guía completa.
- Operation: `COUNT` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t03`: formulaId=`u1-count-5` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Toca y cuenta: ¿cuántos objetos ves?`
  - variables_json: count: min=3 max=5
  - tags: ['conteo', '3-5']
- Formula `u1-count-5`: Contar hasta 5 | expr=`1, 2, 3, 4, 5` | desc=Cada objeto se cuenta una sola vez.
  - Paso 1: Toca cada objeto de izquierda a derecha. (voz/expresión: `1, 2, 3…`)
  - Paso 2: El último número dicho es la cantidad total. (voz/expresión: `total = último número`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t03` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=3
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C2** (template `u1-t03` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C3** (template `u1-t03` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=5
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Meta dice 'traza el número con guía completa' pero prompts son de conteo; con fix actual se oculta guía (bien) pero la descripción queda contradictoria.

## Nivel 3

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **3** | Unidad: **1** | Nivel Local: **3** | Tipo de nodo: **LESSON**
- Título oficial: **Repaso del 0 al 5**
- Subtítulo/descripción pedagógica: Identifica la cantidad de 0 a 5 objetos y escribe el símbolo correspondiente.
- Operation: `COUNT` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t04`: formulaId=`u1-count-5` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Toca y cuenta: ¿cuántos objetos ves?`
  - variables_json: count: min=0 max=5
  - tags: ['conteo', 'repaso-0-5']
- Formula `u1-count-5`: Contar hasta 5 | expr=`1, 2, 3, 4, 5` | desc=Cada objeto se cuenta una sola vez.
  - Paso 1: Toca cada objeto de izquierda a derecha. (voz/expresión: `1, 2, 3…`)
  - Paso 2: El último número dicho es la cantidad total. (voz/expresión: `total = último número`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t04` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=0 (cesta vacía)
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u1-t04` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C3** (template `u1-t04` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C4** (template `u1-t04` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=3
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C5** (template `u1-t04` / formula `u1-count-5`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 4

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **4** | Unidad: **1** | Nivel Local: **4** | Tipo de nodo: **LESSON**
- Título oficial: **Seis y siete: cinco más uno y cinco más dos**
- Subtítulo/descripción pedagógica: Agrupa 5 + 1 y 5 + 2 objetos para reconocer el 6 y el 7 con trazo guiado.
- Operation: `COUNT` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t05`: formulaId=`u1-count-10` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Toca y cuenta: ¿cuántos objetos ves?`
  - variables_json: count: min=6 max=7
  - tags: ['conteo', '6-7']
- Formula `u1-count-10`: Contar hasta 10 | expr=`1..10` | desc=Cuenta objetos hasta 10 con orden estable.
  - Paso 1: Toca cada objeto una sola vez. (voz/expresión: `1,2,3...`)
  - Paso 2: El último número es el total. (voz/expresión: `total`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t05` / formula `u1-count-10`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=6
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C2** (template `u1-t05` / formula `u1-count-10`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=7
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `7` (expectedCount=7)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 5

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **5** | Unidad: **1** | Nivel Local: **5** | Tipo de nodo: **LESSON**
- Título oficial: **Ocho y nueve**
- Subtítulo/descripción pedagógica: Traza guiados los dígitos más curvos, 8 y 9, contando grupos de objetos.
- Operation: `COUNT` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t06`: formulaId=`u1-count-10` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Toca y cuenta: ¿cuántos objetos ves?`
  - variables_json: count: min=8 max=9
  - tags: ['conteo', '8-9']
- Formula `u1-count-10`: Contar hasta 10 | expr=`1..10` | desc=Cuenta objetos hasta 10 con orden estable.
  - Paso 1: Toca cada objeto una sola vez. (voz/expresión: `1,2,3...`)
  - Paso 2: El último número es el total. (voz/expresión: `total`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t06` / formula `u1-count-10`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=8
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `8` (expectedCount=8)
- **C2** (template `u1-t06` / formula `u1-count-10`)
  - Enunciado exacto: "Toca y cuenta: ¿cuántos objetos ves?"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=9
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `9` (expectedCount=9)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 6

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **6** | Unidad: **1** | Nivel Local: **6** | Tipo de nodo: **LESSON**
- Título oficial: **Conteo inverso y secuencias 0–9**
- Subtítulo/descripción pedagógica: Completa el número que falta en secuencias del 0 al 9 y cuenta hacia atrás con guía tenue.
- Operation: `COUNT` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t07`: formulaId=`u1-count-10` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{next}` single_digit=sí
  - promptTemplate: `Completa la secuencia: {a}, {b}, __`
  - variables_json: a: min=0 max=7; b: min=1 max=8 expr=`a + 1`; next: min=2 max=9 expr=`a + 2`
  - tags: ['secuencia', '0-9']
- Template `u1-t06b`: formulaId=`u1-count-10` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{prev}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Cuenta hacia atrás: {b}, {a}, __`
  - variables_json: b: min=2 max=9; a: min=1 max=8 expr=`b - 1`; prev: min=0 max=7 expr=`b - 2`
  - tags: ['conteo-inverso', '0-9']
- Formula `u1-count-10`: Contar hasta 10 | expr=`1..10` | desc=Cuenta objetos hasta 10 con orden estable.
  - Paso 1: Toca cada objeto una sola vez. (voz/expresión: `1,2,3...`)
  - Paso 2: El último número es el total. (voz/expresión: `total`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t07` / formula `u1-count-10`)
  - Enunciado exacto: "Completa la secuencia: 0, 1, __"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C2** (template `u1-t06b` / formula `u1-count-10`)
  - Enunciado exacto: "Cuenta hacia atrás: 2, 1, __"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=0 (cesta vacía)
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C3** (template `u1-t07` / formula `u1-count-10`)
  - Enunciado exacto: "Completa la secuencia: 1, 2, __"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=3
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u1-t06b` / formula `u1-count-10`)
  - Enunciado exacto: "Cuenta hacia atrás: 3, 2, __"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C5** (template `u1-t07` / formula `u1-count-10`)
  - Enunciado exacto: "Completa la secuencia: 2, 3, __"
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 7

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **7** | Unidad: **1** | Nivel Local: **7** | Tipo de nodo: **LESSON**
- Título oficial: **El diez y las decenas exactas**
- Subtítulo/descripción pedagógica: Representa 10, 20, 30 hasta 90 con barras de diez bloques y cajas tenues de decena y unidad.
- Operation: `PLACE_VALUE` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `PLACE_VALUE` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t07a`: formulaId=`u1-count-10` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Cuenta las decenas y escribe el total.`
  - variables_json: count: min=10 max=10
  - tags: ['decenas', 'diez']
- Template `u1-t07b`: formulaId=`u1-count-20` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Cuenta las decenas y escribe el total.`
  - variables_json: count: min=20 max=20
  - tags: ['decenas', 'veinte']
- Template `u1-t08`: formulaId=`u1-count-20` op=`COUNT` visualKind=`TENS_ONES` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Cuenta de diez en diez: ¿cuántos bloques hay en total?`
  - variables_json: tens: min=3 max=9; count: min=30 max=90 expr=`tens * 10`
  - tags: ['decenas', 'exactas']
- Formula `u1-count-10`: Contar hasta 10 | expr=`1..10` | desc=Cuenta objetos hasta 10 con orden estable.
  - Paso 1: Toca cada objeto una sola vez. (voz/expresión: `1,2,3...`)
  - Paso 2: El último número es el total. (voz/expresión: `total`)
- Formula `u1-count-20`: Decenas y unidades | expr=`10 + 3 = 13` | desc=Un grupo de diez más las unidades sueltas.
  - Paso 1: Forma una decena completa. (voz/expresión: `10`)
  - Paso 2: Añade las unidades que sobran. (voz/expresión: `10 + 3`)
  - Paso 3: Escribe el total. (voz/expresión: `13`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t07a` / formula `u1-count-10`)
  - Enunciado exacto: "Cuenta las decenas y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=10
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)
- **C2** (template `u1-t07b` / formula `u1-count-20`)
  - Enunciado exacto: "Cuenta las decenas y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=20
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `20` (expectedCount=20)
- **C3** (template `u1-t08` / formula `u1-count-20`)
  - Enunciado exacto: "Cuenta de diez en diez: ¿cuántos bloques hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=3, unidades=0, total=30
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `30` (expectedCount=30)
- **C4** (template `u1-t08` / formula `u1-count-20`)
  - Enunciado exacto: "Cuenta de diez en diez: ¿cuántos bloques hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=4, unidades=0, total=40
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `40` (expectedCount=40)
- **C5** (template `u1-t08` / formula `u1-count-20`)
  - Enunciado exacto: "Cuenta de diez en diez: ¿cuántos bloques hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=5, unidades=0, total=50
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `50` (expectedCount=50)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ C1 template u1-t07a operation COUNT != spec PLACE_VALUE
- ❌ C2 template u1-t07b operation COUNT != spec PLACE_VALUE
- ❌ C3 template u1-t08 operation COUNT != spec PLACE_VALUE
- ❌ C4 template u1-t08 operation COUNT != spec PLACE_VALUE
- ❌ C5 template u1-t08 operation COUNT != spec PLACE_VALUE

## Nivel 8

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **8** | Unidad: **1** | Nivel Local: **8** | Tipo de nodo: **LESSON**
- Título oficial: **Números de dos cifras 11–99**
- Subtítulo/descripción pedagógica: Diferencia la decena a la izquierda y la unidad a la derecha en números de 11 a 99.
- Operation: `PLACE_VALUE` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `PLACE_VALUE` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t08a`: formulaId=`u1-tens-ones` op=`PLACE_VALUE` visualKind=`TENS_ONES` expectedTemplate=`{units}` single_digit=sí
  - promptTemplate: `El número {n} tiene {tens} decenas. ¿Cuántas unidades tiene?`
  - variables_json: tens: min=1 max=9; units: min=1 max=9; n: min=11 max=99 expr=`tens * 10 + units`
  - tags: ['valor-posicional']
- Template `u1-t08b`: formulaId=`u1-tens-ones` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Cuenta los bloques y escribe cuántos hay.`
  - variables_json: count: min=11 max=99
  - tags: ['conteo', 'dos-cifras', '11-99']
- Formula `u1-tens-ones`: Decenas y unidades | expr=`D/U` | desc=Identifica unidades en números de dos cifras.
  - Paso 1: Mira la decena a la izquierda. (voz/expresión: `decenas`)
  - Paso 2: Mira la unidad a la derecha. (voz/expresión: `unidades`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t08a` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 11 tiene 1 decenas. ¿Cuántas unidades tiene?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=1, total=11
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=11)
- **C2** (template `u1-t08b` / formula `u1-tens-ones`)
  - Enunciado exacto: "Cuenta los bloques y escribe cuántos hay."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=11
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `11` (expectedCount=11)
- **C3** (template `u1-t08a` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 12 tiene 1 decenas. ¿Cuántas unidades tiene?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=2, total=12
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=12)
- **C4** (template `u1-t08b` / formula `u1-tens-ones`)
  - Enunciado exacto: "Cuenta los bloques y escribe cuántos hay."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=14
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `14` (expectedCount=14)
- **C5** (template `u1-t08a` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 13 tiene 1 decenas. ¿Cuántas unidades tiene?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=3, total=13
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=13)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Inconsistencia de operación/visual: `u1-t08a` es `PLACE_VALUE/TENS_ONES` (coherente con el título) pero `u1-t08b` es `COUNT/COUNT_OBJECTS` dentro de un nivel declarado como `PLACE_VALUE`.
- ❌ `u1-t08b` pide "Cuenta los bloques..." y muestra manzanas/objetos contables (11-99), lo cual no trabaja explícitamente la descomposición decena/unidad que promete el título/meta.
- ❌ Respuestas esperadas de `u1-t08a` son las unidades (1,2,3...) — esto es coherente como "unidades sobran/tiene", pero puede confundir porque el número mostrado es 11-13; requiere verificación pedagógica de UX.

## Nivel 9

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **9** | Unidad: **1** | Nivel Local: **9** | Tipo de nodo: **LAB**
- Título oficial: **Laboratorio 1: Taller de Cantidades**
- Subtítulo/descripción pedagógica: Dibuja cualquier número del 1 al 99 o añade y quita barras de 10 y cubos de 1 para explorar su valor posicional.
- Operation: `PLACE_VALUE` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `PLACE_VALUE` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t09`: formulaId=`u1-tens-ones` op=`PLACE_VALUE` visualKind=`TENS_ONES` expectedTemplate=`{units}` single_digit=sí
  - promptTemplate: `El número {n} tiene {tens} decenas. ¿Cuántas unidades sobran?`
  - variables_json: tens: min=0 max=9; units: min=0 max=9; n: min=1 max=99 expr=`tens * 10 + units`
  - tags: ['decenas', 'unidades', '11-99']
- Formula `u1-tens-ones`: Decenas y unidades | expr=`D/U` | desc=Identifica unidades en números de dos cifras.
  - Paso 1: Mira la decena a la izquierda. (voz/expresión: `decenas`)
  - Paso 2: Mira la unidad a la derecha. (voz/expresión: `unidades`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t09` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 1 tiene 0 decenas. ¿Cuántas unidades sobran?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=1, total=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u1-t09` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 2 tiene 0 decenas. ¿Cuántas unidades sobran?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=2, total=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u1-t09` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 3 tiene 0 decenas. ¿Cuántas unidades sobran?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=3, total=3
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u1-t09` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 4 tiene 0 decenas. ¿Cuántas unidades sobran?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=4, total=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C5** (template `u1-t09` / formula `u1-tens-ones`)
  - Enunciado exacto: "El número 5 tiene 0 decenas. ¿Cuántas unidades sobran?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=5, total=5
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 10

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **10** | Unidad: **1** | Nivel Local: **10** | Tipo de nodo: **CHEST_BOSS**
- Título oficial: **Cofre Unidad 1: Desafío del Explorador Numérico**
- Subtítulo/descripción pedagógica: Resuelve ocho retos mixtos de conteo 0–9, secuencias y decenas/unidades 10–99 sin silueta de ayuda.
- Operation: `COUNT` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u1-t10`: formulaId=`u1-count-20` op=`COUNT` visualKind=`COUNT_OBJECTS` expectedTemplate=`{count}` single_digit=sí
  - promptTemplate: `Reto final: cuenta todos los objetos y escribe el total.`
  - variables_json: count: min=0 max=99
  - tags: ['conteo', 'reto', '0-99']
- Formula `u1-count-20`: Decenas y unidades | expr=`10 + 3 = 13` | desc=Un grupo de diez más las unidades sueltas.
  - Paso 1: Forma una decena completa. (voz/expresión: `10`)
  - Paso 2: Añade las unidades que sobran. (voz/expresión: `10 + 3`)
  - Paso 3: Escribe el total. (voz/expresión: `13`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u1-t10` / formula `u1-count-20`)
  - Enunciado exacto: "Reto final: cuenta todos los objetos y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=0 (cesta vacía)
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u1-t10` / formula `u1-count-20`)
  - Enunciado exacto: "Reto final: cuenta todos los objetos y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C3** (template `u1-t10` / formula `u1-count-20`)
  - Enunciado exacto: "Reto final: cuenta todos los objetos y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=8
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `8` (expectedCount=8)
- **C4** (template `u1-t10` / formula `u1-count-20`)
  - Enunciado exacto: "Reto final: cuenta todos los objetos y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=12
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `12` (expectedCount=12)
- **C5** (template `u1-t10` / formula `u1-count-20`)
  - Enunciado exacto: "Reto final: cuenta todos los objetos y escribe el total."
  - Dibujo (`ProceduralArtCanvas`): Objetos contables (manzanas). Cantidad exacta=16
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `16` (expectedCount=16)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5).

## Nivel 11

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **11** | Unidad: **2** | Nivel Local: **1** | Tipo de nodo: **LESSON**
- Título oficial: **Sumar uno y dos con los dedos**
- Subtítulo/descripción pedagógica: Suma +1 y +2 a números del 1 al 5 con resultado hasta 7, contando con los dedos.
- Operation: `ADD` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t01`: formulaId=`u2-add-5` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cuánto es {a} + {b}?`
  - variables_json: a: min=0 max=5; b: min=0 max=5; sum: min=0 max=10 expr=`a + b`
  - tags: ['suma']
- Formula `u2-add-5`: Sumar hasta 5 | expr=`1 + 2 = 3` | desc=Juntar dos grupos pequeños.
  - Paso 1: Empieza con el primer grupo. (voz/expresión: `1`)
  - Paso 2: Añade el segundo grupo uno a uno. (voz/expresión: `1 + 1 + 1`)
  - Paso 3: Cuenta el total. (voz/expresión: `3`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t01` / formula `u2-add-5`)
  - Enunciado exacto: "¿Cuánto es 0 + 0?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=0, count=0
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u2-t01` / formula `u2-add-5`)
  - Enunciado exacto: "¿Cuánto es 0 + 1?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=1, count=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C3** (template `u2-t01` / formula `u2-add-5`)
  - Enunciado exacto: "¿Cuánto es 0 + 2?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=2, count=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C4** (template `u2-t01` / formula `u2-add-5`)
  - Enunciado exacto: "¿Cuánto es 0 + 3?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=3, count=3
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C5** (template `u2-t01` / formula `u2-add-5`)
  - Enunciado exacto: "¿Cuánto es 0 + 4?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=4, count=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 12

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **12** | Unidad: **2** | Nivel Local: **2** | Tipo de nodo: **LESSON**
- Título oficial: **Sumas amigables hasta 8**
- Subtítulo/descripción pedagógica: Suma 1, 2 y 3 con resultados hasta 8 apoyándote en objetos y dedos.
- Operation: `ADD` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t02`: formulaId=`u2-add-5` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Suma con los dedos: {a} + {b}`
  - variables_json: a: min=0 max=5; b: min=0 max=5; sum: min=0 max=10 expr=`a + b`
  - tags: ['suma', 'dedos']
- Formula `u2-add-5`: Sumar hasta 5 | expr=`1 + 2 = 3` | desc=Juntar dos grupos pequeños.
  - Paso 1: Empieza con el primer grupo. (voz/expresión: `1`)
  - Paso 2: Añade el segundo grupo uno a uno. (voz/expresión: `1 + 1 + 1`)
  - Paso 3: Cuenta el total. (voz/expresión: `3`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t02` / formula `u2-add-5`)
  - Enunciado exacto: "Suma con los dedos: 0 + 0"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=0, count=0
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u2-t02` / formula `u2-add-5`)
  - Enunciado exacto: "Suma con los dedos: 0 + 1"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=1, count=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C3** (template `u2-t02` / formula `u2-add-5`)
  - Enunciado exacto: "Suma con los dedos: 0 + 2"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=2, count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C4** (template `u2-t02` / formula `u2-add-5`)
  - Enunciado exacto: "Suma con los dedos: 0 + 3"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=3, count=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C5** (template `u2-t02` / formula `u2-add-5`)
  - Enunciado exacto: "Suma con los dedos: 0 + 4"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=0, valueB=4, count=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 13

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **13** | Unidad: **2** | Nivel Local: **3** | Tipo de nodo: **LESSON**
- Título oficial: **Cinco dedos más: sumas hasta 10**
- Subtítulo/descripción pedagógica: Suma 4 y 5 hasta 10 usando las dos manos: cinco dedos más los que hagan falta.
- Operation: `ADD` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t03`: formulaId=`u2-friends-ten` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{missing}` single_digit=sí
  - promptTemplate: `Completa para llegar a 10: {a} + ? = 10`
  - variables_json: a: min=1 max=9; missing: min=1 max=9 expr=`10 - a`
  - tags: ['amigos del diez']
- Formula `u2-friends-ten`: Amigos del diez | expr=`6 + 4 = 10` | desc=Dos números que juntos forman diez.
  - Paso 1: Mira cuánto le falta a 6 para llegar a 10. (voz/expresión: `10 − 6 = 4`)
  - Paso 2: Ese número es el amigo. (voz/expresión: `6 + 4 = 10`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t03` / formula `u2-friends-ten`)
  - Enunciado exacto: "Completa para llegar a 10: 1 + ? = 10"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=9, count=9
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `9` (expectedCount=9)
- **C2** (template `u2-t03` / formula `u2-friends-ten`)
  - Enunciado exacto: "Completa para llegar a 10: 2 + ? = 10"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=2, valueB=8, count=8
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `8` (expectedCount=8)
- **C3** (template `u2-t03` / formula `u2-friends-ten`)
  - Enunciado exacto: "Completa para llegar a 10: 3 + ? = 10"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=3, valueB=7, count=7
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `7` (expectedCount=7)
- **C4** (template `u2-t03` / formula `u2-friends-ten`)
  - Enunciado exacto: "Completa para llegar a 10: 4 + ? = 10"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=4, valueB=6, count=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C5** (template `u2-t03` / formula `u2-friends-ten`)
  - Enunciado exacto: "Completa para llegar a 10: 5 + ? = 10"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=5, valueB=5, count=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 14

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **14** | Unidad: **2** | Nivel Local: **4** | Tipo de nodo: **LESSON**
- Título oficial: **Amigos del 10**
- Subtítulo/descripción pedagógica: Encuentra parejas que suman exactamente 10: 1+9, 2+8, 3+7, 4+6 y 5+5.
- Operation: `ADD` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t04`: formulaId=`u2-friends-ten` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{ten}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Amigos del diez: {a} + {b} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9 expr=`10 - a`; ten: min=10 max=10 expr=`a + b`
  - tags: ['amigos del diez']
- Formula `u2-friends-ten`: Amigos del diez | expr=`6 + 4 = 10` | desc=Dos números que juntos forman diez.
  - Paso 1: Mira cuánto le falta a 6 para llegar a 10. (voz/expresión: `10 − 6 = 4`)
  - Paso 2: Ese número es el amigo. (voz/expresión: `6 + 4 = 10`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t04` / formula `u2-friends-ten`)
  - Enunciado exacto: "Amigos del diez: 1 + 9 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=9, count=10
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 15

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **15** | Unidad: **2** | Nivel Local: **5** | Tipo de nodo: **LESSON**
- Título oficial: **Conmutativa, parte 1: el orden no cambia**
- Subtítulo/descripción pedagógica: Compara pares consecutivos invertidos con números pequeños, como 2+5 y 5+2, en la balanza.
- Operation: `ADD` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t05`: formulaId=`u2-commutative` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cambia el resultado si cambias el orden? {a} + {b} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9; sum: min=2 max=18 expr=`a + b`
  - tags: ['conmutativa']
- Formula `u2-commutative`: Propiedad conmutativa | expr=`a + b = b + a` | desc=El orden de los sumandos no cambia el total.
  - Paso 1: Cuenta el primer orden. (voz/expresión: `2 + 7`)
  - Paso 2: Cuenta el segundo orden. (voz/expresión: `7 + 2`)
  - Paso 3: Ambos dan el mismo total. (voz/expresión: `9 = 9`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t05` / formula `u2-commutative`)
  - Enunciado exacto: "¿Cambia el resultado si cambias el orden? 1 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C2** (template `u2-t05` / formula `u2-commutative`)
  - Enunciado exacto: "¿Cambia el resultado si cambias el orden? 1 + 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=2, count=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C3** (template `u2-t05` / formula `u2-commutative`)
  - Enunciado exacto: "¿Cambia el resultado si cambias el orden? 1 + 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=3, count=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C4** (template `u2-t05` / formula `u2-commutative`)
  - Enunciado exacto: "¿Cambia el resultado si cambias el orden? 1 + 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=4, count=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)
- **C5** (template `u2-t05` / formula `u2-commutative`)
  - Enunciado exacto: "¿Cambia el resultado si cambias el orden? 1 + 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=5, count=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 16

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **16** | Unidad: **2** | Nivel Local: **6** | Tipo de nodo: **LESSON**
- Título oficial: **Conmutativa, parte 2: empieza por el mayor**
- Subtítulo/descripción pedagógica: Invierte pares hasta 15, como 4+9 y 9+4, y descubre que conviene empezar por el número más grande.
- Operation: `ADD` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t06`: formulaId=`u2-commutative` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Usa la propiedad conmutativa: {b} + {a} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9; sum: min=2 max=18 expr=`a + b`
  - tags: ['conmutativa']
- Formula `u2-commutative`: Propiedad conmutativa | expr=`a + b = b + a` | desc=El orden de los sumandos no cambia el total.
  - Paso 1: Cuenta el primer orden. (voz/expresión: `2 + 7`)
  - Paso 2: Cuenta el segundo orden. (voz/expresión: `7 + 2`)
  - Paso 3: Ambos dan el mismo total. (voz/expresión: `9 = 9`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t06` / formula `u2-commutative`)
  - Enunciado exacto: "Usa la propiedad conmutativa: 1 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C2** (template `u2-t06` / formula `u2-commutative`)
  - Enunciado exacto: "Usa la propiedad conmutativa: 2 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=2, count=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C3** (template `u2-t06` / formula `u2-commutative`)
  - Enunciado exacto: "Usa la propiedad conmutativa: 3 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=3, count=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C4** (template `u2-t06` / formula `u2-commutative`)
  - Enunciado exacto: "Usa la propiedad conmutativa: 4 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=4, count=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)
- **C5** (template `u2-t06` / formula `u2-commutative`)
  - Enunciado exacto: "Usa la propiedad conmutativa: 5 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=5, count=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 17

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **17** | Unidad: **2** | Nivel Local: **7** | Tipo de nodo: **LESSON**
- Título oficial: **Sumas de dos cifras sin llevada**
- Subtítulo/descripción pedagógica: Suma 12+15 o 23+14 alineando unidades y decenas con lápiz y papel.
- Operation: `ADD` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t07`: formulaId=`u2-two-digit` op=`ADD` visualKind=`TENS_ONES` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Suma decenas: {a} + {b} = ?`
  - variables_json: a: min=10 max=90; b: min=10 max=90; sum: min=20 max=180 expr=`a + b`
  - tags: ['decenas', 'suma']
- Formula `u2-two-digit`: Suma de dos cifras | expr=`23 + 14 = 37` | desc=Sumamos decenas con decenas y unidades con unidades.
  - Paso 1: Suma las unidades. (voz/expresión: `3 + 4 = 7`)
  - Paso 2: Suma las decenas. (voz/expresión: `20 + 10 = 30`)
  - Paso 3: Junta ambos resultados. (voz/expresión: `30 + 7 = 37`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t07` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma decenas: 10 + 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=0, total=20
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `20` (expectedCount=20)
- **C2** (template `u2-t07` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma decenas: 10 + 13 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=3, total=23
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `23` (expectedCount=23)
- **C3** (template `u2-t07` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma decenas: 10 + 16 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=6, total=26
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `26` (expectedCount=26)
- **C4** (template `u2-t07` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma decenas: 10 + 19 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=9, total=29
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `29` (expectedCount=29)
- **C5** (template `u2-t07` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma decenas: 10 + 22 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=3, unidades=2, total=32
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `32` (expectedCount=32)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 18

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **18** | Unidad: **2** | Nivel Local: **8** | Tipo de nodo: **LESSON**
- Título oficial: **Sumas con acarreo**
- Subtítulo/descripción pedagógica: Suma 18+7 o 26+15 llevando la decena, con la pizarra completamente libre.
- Operation: `ADD` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t08`: formulaId=`u2-two-digit` op=`ADD` visualKind=`TENS_ONES` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Suma sin llevar: {a} + {b} = ?`
  - variables_json: a: min=10 max=44; b: min=10 max=44; sum: min=20 max=88 expr=`a + b`
  - tags: ['suma', 'dos cifras']
- Formula `u2-two-digit`: Suma de dos cifras | expr=`23 + 14 = 37` | desc=Sumamos decenas con decenas y unidades con unidades.
  - Paso 1: Suma las unidades. (voz/expresión: `3 + 4 = 7`)
  - Paso 2: Suma las decenas. (voz/expresión: `20 + 10 = 30`)
  - Paso 3: Junta ambos resultados. (voz/expresión: `30 + 7 = 37`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t08` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma sin llevar: 10 + 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=0, total=20
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `20` (expectedCount=20)
- **C2** (template `u2-t08` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma sin llevar: 10 + 11 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=1, total=21
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `21` (expectedCount=21)
- **C3** (template `u2-t08` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma sin llevar: 10 + 12 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=2, total=22
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `22` (expectedCount=22)
- **C4** (template `u2-t08` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma sin llevar: 10 + 13 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=3, total=23
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `23` (expectedCount=23)
- **C5** (template `u2-t08` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma sin llevar: 10 + 14 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=2, unidades=4, total=24
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `24` (expectedCount=24)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 19

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **19** | Unidad: **2** | Nivel Local: **9** | Tipo de nodo: **LAB**
- Título oficial: **Laboratorio 2: Balanza de Sumas**
- Subtítulo/descripción pedagógica: Coloca bloques en ambos platillos, A+B frente a B+A, y comprueba que la balanza queda equilibrada.
- Operation: `ADD` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t09`: formulaId=`u2-two-digit` op=`ADD` visualKind=`TENS_ONES` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Suma con llevada: {a} + {b} = ?`
  - variables_json: a: min=6 max=19; b: min=6 max=19; sum: min=12 max=38 expr=`a + b`
  - tags: ['suma', 'llevada']
- Formula `u2-two-digit`: Suma de dos cifras | expr=`23 + 14 = 37` | desc=Sumamos decenas con decenas y unidades con unidades.
  - Paso 1: Suma las unidades. (voz/expresión: `3 + 4 = 7`)
  - Paso 2: Suma las decenas. (voz/expresión: `20 + 10 = 30`)
  - Paso 3: Junta ambos resultados. (voz/expresión: `30 + 7 = 37`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t09` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma con llevada: 6 + 6 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=2, total=12
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `12` (expectedCount=12)
- **C2** (template `u2-t09` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma con llevada: 6 + 7 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=3, total=13
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `13` (expectedCount=13)
- **C3** (template `u2-t09` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma con llevada: 6 + 8 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=4, total=14
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `14` (expectedCount=14)
- **C4** (template `u2-t09` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma con llevada: 6 + 9 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=5, total=15
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `15` (expectedCount=15)
- **C5** (template `u2-t09` / formula `u2-two-digit`)
  - Enunciado exacto: "Suma con llevada: 6 + 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=6, total=16
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `16` (expectedCount=16)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 20

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **20** | Unidad: **2** | Nivel Local: **10** | Tipo de nodo: **CHEST_BOSS**
- Título oficial: **Cofre Unidad 2: Maestro de la Suma**
- Subtítulo/descripción pedagógica: Resuelve ocho retos que mezclan sumas rápidas hasta 10, conmutativa y sumas llevando.
- Operation: `ADD` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `ADD` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u2-t10`: formulaId=`u2-two-digit` op=`ADD` visualKind=`BLOCKS` expectedTemplate=`{sum}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Reto: resuelve {a} + {b} + {c} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9; c: min=1 max=9; sum: min=3 max=27 expr=`a + b + c`
  - tags: ['suma', 'reto']
- Formula `u2-two-digit`: Suma de dos cifras | expr=`23 + 14 = 37` | desc=Sumamos decenas con decenas y unidades con unidades.
  - Paso 1: Suma las unidades. (voz/expresión: `3 + 4 = 7`)
  - Paso 2: Suma las decenas. (voz/expresión: `20 + 10 = 30`)
  - Paso 3: Junta ambos resultados. (voz/expresión: `30 + 7 = 37`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u2-t10` / formula `u2-two-digit`)
  - Enunciado exacto: "Reto: resuelve 1 + 1 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C2** (template `u2-t10` / formula `u2-two-digit`)
  - Enunciado exacto: "Reto: resuelve 1 + 1 + 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C3** (template `u2-t10` / formula `u2-two-digit`)
  - Enunciado exacto: "Reto: resuelve 1 + 1 + 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)
- **C4** (template `u2-t10` / formula `u2-two-digit`)
  - Enunciado exacto: "Reto: resuelve 1 + 1 + 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C5** (template `u2-t10` / formula `u2-two-digit`)
  - Enunciado exacto: "Reto: resuelve 1 + 1 + 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=7
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `7` (expectedCount=7)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5).

## Nivel 21

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **21** | Unidad: **3** | Nivel Local: **1** | Tipo de nodo: **LESSON**
- Título oficial: **Quitar uno y dos**
- Subtítulo/descripción pedagógica: Resta -1 y -2 como acción física de quitar objetos, con minuendo hasta 8 y resultado nunca negativo.
- Operation: `SUB` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t01`: formulaId=`u3-sub-5` op=`SUB` visualKind=`BLOCKS` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cuánto queda si quitas {b} de {a}?`
  - variables_json: a: min=1 max=5; b: min=0 max=5; diff: min=0 max=5 expr=`a - b`
  - tags: ['resta', 'quitar']
- Formula `u3-sub-5`: Restar hasta 5 | expr=`5 − 2 = 3` | desc=Quitar objetos de un grupo.
  - Paso 1: Empieza con el total. (voz/expresión: `5`)
  - Paso 2: Quita tantos objetos como indica el segundo número. (voz/expresión: `5 − 2`)
  - Paso 3: Cuenta lo que queda. (voz/expresión: `3`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t01` / formula `u3-sub-5`)
  - Enunciado exacto: "¿Cuánto queda si quitas 0 de 1?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=0, count=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u3-t01` / formula `u3-sub-5`)
  - Enunciado exacto: "¿Cuánto queda si quitas 1 de 1?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C3** (template `u3-t01` / formula `u3-sub-5`)
  - Enunciado exacto: "¿Cuánto queda si quitas 0 de 2?"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=2, valueB=0, count=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO (conteo: ocultada por fix)
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 22

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **22** | Unidad: **3** | Nivel Local: **2** | Tipo de nodo: **LESSON**
- Título oficial: **Restas básicas hasta 10**
- Subtítulo/descripción pedagógica: Resuelve 9-4 u 8-5 escondiendo dedos de la mano, sin pasar del 10.
- Operation: `SUB` | ScaffoldLevel: `FULL_TRACE` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t02`: formulaId=`u3-sub-5` op=`SUB` visualKind=`BLOCKS` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Resta con los dedos: {a} − {b}`
  - variables_json: a: min=1 max=5; b: min=0 max=5; diff: min=0 max=5 expr=`a - b`
  - tags: ['resta', 'dedos']
- Formula `u3-sub-5`: Restar hasta 5 | expr=`5 − 2 = 3` | desc=Quitar objetos de un grupo.
  - Paso 1: Empieza con el total. (voz/expresión: `5`)
  - Paso 2: Quita tantos objetos como indica el segundo número. (voz/expresión: `5 − 2`)
  - Paso 3: Cuenta lo que queda. (voz/expresión: `3`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t02` / formula `u3-sub-5`)
  - Enunciado exacto: "Resta con los dedos: 1 − 0"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=0, count=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u3-t02` / formula `u3-sub-5`)
  - Enunciado exacto: "Resta con los dedos: 1 − 1"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=1, valueB=1, count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C3** (template `u3-t02` / formula `u3-sub-5`)
  - Enunciado exacto: "Resta con los dedos: 2 − 0"
  - Dibujo (`ProceduralArtCanvas`): Bloques. valueA=2, valueB=0, count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: SÍ
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 23

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **23** | Unidad: **3** | Nivel Local: **3** | Tipo de nodo: **LESSON**
- Título oficial: **El orden sí importa, parte 1**
- Subtítulo/descripción pedagógica: Compara A-B con B-A en la recta numérica y comprueba que, a diferencia de la suma, el orden cambia el resultado.
- Operation: `SUB` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t03`: formulaId=`u3-sub-10` op=`SUB` visualKind=`NUMBER_LINE` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Resta en la recta: {a} − {b} = ?`
  - variables_json: a: min=1 max=10; b: min=0 max=10; diff: min=0 max=10 expr=`a - b`
  - tags: ['resta', 'recta']
- Formula `u3-sub-10`: Resta en la recta | expr=`9 − 4 = 5` | desc=Retroceder pasos en la recta numérica.
  - Paso 1: Coloca la ficha en el primer número. (voz/expresión: `9`)
  - Paso 2: Retrocede tantos pasos como el segundo número. (voz/expresión: `9 → 5`)
  - Paso 3: Lee dónde quedó la ficha. (voz/expresión: `5`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t03` / formula `u3-sub-10`)
  - Enunciado exacto: "Resta en la recta: 1 − 0 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=0 count=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u3-t03` / formula `u3-sub-10`)
  - Enunciado exacto: "Resta en la recta: 1 − 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=1 count=0
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C3** (template `u3-t03` / formula `u3-sub-10`)
  - Enunciado exacto: "Resta en la recta: 2 − 0 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=2 B=0 count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 24

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **24** | Unidad: **3** | Nivel Local: **4** | Tipo de nodo: **LESSON**
- Título oficial: **Restas de dos cifras sin llevada**
- Subtítulo/descripción pedagógica: Resta 28-13 o 45-21 con guía tenue, decenas con decenas y unidades con unidades.
- Operation: `SUB` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t04`: formulaId=`u3-sub-10` op=`SUB` visualKind=`NUMBER_LINE` expectedTemplate=`{missing}` single_digit=sí
  - promptTemplate: `¿Qué número falta? {a} − ? = {diff}`
  - variables_json: a: min=1 max=10; diff: min=0 max=9; missing: min=1 max=10 expr=`a - diff`
  - tags: ['resta', 'falta']
- Formula `u3-sub-10`: Resta en la recta | expr=`9 − 4 = 5` | desc=Retroceder pasos en la recta numérica.
  - Paso 1: Coloca la ficha en el primer número. (voz/expresión: `9`)
  - Paso 2: Retrocede tantos pasos como el segundo número. (voz/expresión: `9 → 5`)
  - Paso 3: Lee dónde quedó la ficha. (voz/expresión: `5`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t04` / formula `u3-sub-10`)
  - Enunciado exacto: "¿Qué número falta? 1 − ? = 0"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=0 count=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u3-t04` / formula `u3-sub-10`)
  - Enunciado exacto: "¿Qué número falta? 2 − ? = 0"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=2 B=0 count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u3-t04` / formula `u3-sub-10`)
  - Enunciado exacto: "¿Qué número falta? 3 − ? = 0"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=3 B=0 count=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 25

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **25** | Unidad: **3** | Nivel Local: **5** | Tipo de nodo: **LESSON**
- Título oficial: **Restas con llevada**
- Subtítulo/descripción pedagógica: Resta 32-15 o 41-18 pidiendo prestada una decena, con recomendación de cuaderno.
- Operation: `SUB` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t05`: formulaId=`u3-sub-10` op=`SUB` visualKind=`NUMBER_LINE` expectedTemplate=`{a}` single_digit=sí
  - promptTemplate: `Comprueba la resta: {diff} + {b} = ?`
  - variables_json: diff: min=0 max=9; b: min=0 max=9; a: min=1 max=10 expr=`diff + b`
  - tags: ['resta', 'comprobación']
- Formula `u3-sub-10`: Resta en la recta | expr=`9 − 4 = 5` | desc=Retroceder pasos en la recta numérica.
  - Paso 1: Coloca la ficha en el primer número. (voz/expresión: `9`)
  - Paso 2: Retrocede tantos pasos como el segundo número. (voz/expresión: `9 → 5`)
  - Paso 3: Lee dónde quedó la ficha. (voz/expresión: `5`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t05` / formula `u3-sub-10`)
  - Enunciado exacto: "Comprueba la resta: 0 + 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=1 count=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u3-t05` / formula `u3-sub-10`)
  - Enunciado exacto: "Comprueba la resta: 0 + 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=2 B=2 count=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u3-t05` / formula `u3-sub-10`)
  - Enunciado exacto: "Comprueba la resta: 0 + 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=3 B=3 count=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u3-t05` / formula `u3-sub-10`)
  - Enunciado exacto: "Comprueba la resta: 0 + 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=4 B=4 count=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C5** (template `u3-t05` / formula `u3-sub-10`)
  - Enunciado exacto: "Comprueba la resta: 0 + 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=5 B=5 count=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 26

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **26** | Unidad: **3** | Nivel Local: **6** | Tipo de nodo: **LESSON**
- Título oficial: **El signo negativo a la izquierda**
- Subtítulo/descripción pedagógica: Identifica -1 a -9 bajo cero en la recta y resuelve 6+(-2)=4 u 8+(-5)=3.
- Operation: `SUB` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t06`: formulaId=`u3-sub-10` op=`SUB` visualKind=`TENS_ONES` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Resta decenas: {a} − {b} = ?`
  - variables_json: a: min=10 max=90; b: min=10 max=90; diff: min=0 max=80 expr=`a - b`
  - tags: ['decenas', 'resta']
- Formula `u3-sub-10`: Resta en la recta | expr=`9 − 4 = 5` | desc=Retroceder pasos en la recta numérica.
  - Paso 1: Coloca la ficha en el primer número. (voz/expresión: `9`)
  - Paso 2: Retrocede tantos pasos como el segundo número. (voz/expresión: `9 → 5`)
  - Paso 3: Lee dónde quedó la ficha. (voz/expresión: `5`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t06` / formula `u3-sub-10`)
  - Enunciado exacto: "Resta decenas: 10 − 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=0, total=0
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u3-t06` / formula `u3-sub-10`)
  - Enunciado exacto: "Resta decenas: 13 − 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=3, total=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C3** (template `u3-t06` / formula `u3-sub-10`)
  - Enunciado exacto: "Resta decenas: 16 − 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=0, unidades=6, total=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 27

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **27** | Unidad: **3** | Nivel Local: **7** | Tipo de nodo: **LESSON**
- Título oficial: **Restas que cruzan el cero**
- Subtítulo/descripción pedagógica: Resuelve 3-5=-2 o 4-7=-3; el signo menos indica cuántos pasos a la izquierda del cero quedó.
- Operation: `SUB` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t07`: formulaId=`u3-cross-zero` op=`SUB` visualKind=`NUMBER_LINE` expectedTemplate=`{negative}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Cruza el cero: {a} − {b} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9; negative: min=-9 max=8 expr=`a - b`
  - tags: ['negativos', 'resta']
- Formula `u3-cross-zero`: Cruzar el cero | expr=`3 − 5 = −2` | desc=Si retrocedes más allá del cero, el resultado es negativo.
  - Paso 1: Empieza en 3 y retrocede 5 pasos. (voz/expresión: `3 → 0 → −2`)
  - Paso 2: Pasar el cero cambia el signo. (voz/expresión: `−2`)
  - Paso 3: El resultado es negativo. (voz/expresión: `3 − 5 = −2`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t07` / formula `u3-cross-zero`)
  - Enunciado exacto: "Cruza el cero: 1 − 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=1 count=0
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u3-t07` / formula `u3-cross-zero`)
  - Enunciado exacto: "Cruza el cero: 1 − 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=2 count=-1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-1` (expectedCount=0)
- **C3** (template `u3-t07` / formula `u3-cross-zero`)
  - Enunciado exacto: "Cruza el cero: 1 − 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=3 count=-2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-2` (expectedCount=0)
- **C4** (template `u3-t07` / formula `u3-cross-zero`)
  - Enunciado exacto: "Cruza el cero: 1 − 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=4 count=-3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-3` (expectedCount=0)
- **C5** (template `u3-t07` / formula `u3-cross-zero`)
  - Enunciado exacto: "Cruza el cero: 1 − 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=5 count=-4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-4` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 28

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **28** | Unidad: **3** | Nivel Local: **8** | Tipo de nodo: **LESSON**
- Título oficial: **Mixtos positivos y negativos**
- Subtítulo/descripción pedagógica: Combina -3+5=2, 2-6=-4 y 9+(-4)=5 moviéndote por la recta numérica.
- Operation: `SUB` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t08`: formulaId=`u3-two-digit` op=`SUB` visualKind=`TENS_ONES` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Resta sin llevar: {a} − {b} = ?`
  - variables_json: a: min=20 max=99; b: min=10 max=49; diff: min=10 max=89 expr=`a - b`
  - tags: ['resta', 'dos cifras']
- Formula `u3-two-digit`: Resta de dos cifras | expr=`42 − 11 = 31` | desc=Restamos decenas y unidades por separado.
  - Paso 1: Resta las unidades. (voz/expresión: `2 − 1 = 1`)
  - Paso 2: Resta las decenas. (voz/expresión: `40 − 10 = 30`)
  - Paso 3: Junta ambos resultados. (voz/expresión: `30 + 1 = 31`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t08` / formula `u3-two-digit`)
  - Enunciado exacto: "Resta sin llevar: 20 − 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=0, total=10
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)
- **C2** (template `u3-t08` / formula `u3-two-digit`)
  - Enunciado exacto: "Resta sin llevar: 23 − 10 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=3, total=13
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `13` (expectedCount=13)
- **C3** (template `u3-t08` / formula `u3-two-digit`)
  - Enunciado exacto: "Resta sin llevar: 23 − 11 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=2, total=12
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `12` (expectedCount=12)
- **C4** (template `u3-t08` / formula `u3-two-digit`)
  - Enunciado exacto: "Resta sin llevar: 23 − 12 = ?"
  - Dibujo (`ProceduralArtCanvas`): Valor posicional (bloques/barras). decenas=1, unidades=1, total=11
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `11` (expectedCount=11)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 29

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **29** | Unidad: **3** | Nivel Local: **9** | Tipo de nodo: **LAB**
- Título oficial: **Laboratorio 3: Explorador Positivo y Negativo**
- Subtítulo/descripción pedagógica: Mueve una ficha de -10 a +10 en la recta: derecha para sumar, izquierda para restar.
- Operation: `SUB` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t09`: formulaId=`u3-cross-zero` op=`SUB` visualKind=`NUMBER_LINE` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Sumar un negativo es restar: {a} + (-{b}) = ?`
  - variables_json: a: min=1 max=20; b: min=1 max=20; diff: min=-19 max=19 expr=`a - b`
  - tags: ['negativos', 'resta']
- Formula `u3-cross-zero`: Cruzar el cero | expr=`3 − 5 = −2` | desc=Si retrocedes más allá del cero, el resultado es negativo.
  - Paso 1: Empieza en 3 y retrocede 5 pasos. (voz/expresión: `3 → 0 → −2`)
  - Paso 2: Pasar el cero cambia el signo. (voz/expresión: `−2`)
  - Paso 3: El resultado es negativo. (voz/expresión: `3 − 5 = −2`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t09` / formula `u3-cross-zero`)
  - Enunciado exacto: "Sumar un negativo es restar: 1 + (-1) = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=1 count=0
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u3-t09` / formula `u3-cross-zero`)
  - Enunciado exacto: "Sumar un negativo es restar: 1 + (-2) = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=2 count=-1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-1` (expectedCount=0)
- **C3** (template `u3-t09` / formula `u3-cross-zero`)
  - Enunciado exacto: "Sumar un negativo es restar: 1 + (-3) = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=3 count=-2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-2` (expectedCount=0)
- **C4** (template `u3-t09` / formula `u3-cross-zero`)
  - Enunciado exacto: "Sumar un negativo es restar: 1 + (-4) = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=4 count=-3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-3` (expectedCount=0)
- **C5** (template `u3-t09` / formula `u3-cross-zero`)
  - Enunciado exacto: "Sumar un negativo es restar: 1 + (-5) = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=5 count=-4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-4` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 30

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **30** | Unidad: **3** | Nivel Local: **10** | Tipo de nodo: **CHEST_BOSS**
- Título oficial: **Cofre Unidad 3: Guardián del Signo Menos**
- Subtítulo/descripción pedagógica: Resuelve ocho retos mixtos de restas con llevada y operaciones con números negativos.
- Operation: `SUB` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `SUB` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u3-t10`: formulaId=`u3-two-digit` op=`SUB` visualKind=`NUMBER_LINE` expectedTemplate=`{diff}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Reto final de resta: {a} − {b} = ?`
  - variables_json: a: min=1 max=20; b: min=1 max=20; diff: min=-19 max=19 expr=`a - b`
  - tags: ['resta', 'reto']
- Formula `u3-two-digit`: Resta de dos cifras | expr=`42 − 11 = 31` | desc=Restamos decenas y unidades por separado.
  - Paso 1: Resta las unidades. (voz/expresión: `2 − 1 = 1`)
  - Paso 2: Resta las decenas. (voz/expresión: `40 − 10 = 30`)
  - Paso 3: Junta ambos resultados. (voz/expresión: `30 + 1 = 31`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u3-t10` / formula `u3-two-digit`)
  - Enunciado exacto: "Reto final de resta: 1 − 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=1 count=0
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `0` (expectedCount=0)
- **C2** (template `u3-t10` / formula `u3-two-digit`)
  - Enunciado exacto: "Reto final de resta: 1 − 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=2 count=-1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-1` (expectedCount=0)
- **C3** (template `u3-t10` / formula `u3-two-digit`)
  - Enunciado exacto: "Reto final de resta: 1 − 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=3 count=-2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-2` (expectedCount=0)
- **C4** (template `u3-t10` / formula `u3-two-digit`)
  - Enunciado exacto: "Reto final de resta: 1 − 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=4 count=-3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-3` (expectedCount=0)
- **C5** (template `u3-t10` / formula `u3-two-digit`)
  - Enunciado exacto: "Reto final de resta: 1 − 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Recta numérica. A=1 B=5 count=-4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `-4` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5).

## Nivel 31

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **31** | Unidad: **4** | Nivel Local: **1** | Tipo de nodo: **LESSON**
- Título oficial: **Anatomía de A × B**
- Subtítulo/descripción pedagógica: Explica con filas y columnas que en 5×3 el 3 de la derecha indica cuántas veces se suma el 5.
- Operation: `MUL` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t01`: formulaId=`u4-equal-groups` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Hay {groups} grupos de {per} objetos. ¿Cuántos hay en total?`
  - variables_json: groups: min=2 max=5; per: min=2 max=5; product: min=4 max=25 expr=`groups * per`
  - tags: ['multiplicación', 'grupos']
- Formula `u4-equal-groups`: Grupos iguales | expr=`3 × 2 = 6` | desc=Multiplicar es sumar grupos del mismo tamaño.
  - Paso 1: Cuenta cuántos grupos hay. (voz/expresión: `3 grupos`)
  - Paso 2: Cuenta cuántos hay en cada grupo. (voz/expresión: `2 objetos`)
  - Paso 3: Suma los grupos. (voz/expresión: `2 + 2 + 2 = 6`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t01` / formula `u4-equal-groups`)
  - Enunciado exacto: "Hay 2 grupos de 2 objetos. ¿Cuántos hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=2 total=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C2** (template `u4-t01` / formula `u4-equal-groups`)
  - Enunciado exacto: "Hay 2 grupos de 3 objetos. ¿Cuántos hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=3 total=6
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C3** (template `u4-t01` / formula `u4-equal-groups`)
  - Enunciado exacto: "Hay 2 grupos de 4 objetos. ¿Cuántos hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=4 total=8
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `8` (expectedCount=8)
- **C4** (template `u4-t01` / formula `u4-equal-groups`)
  - Enunciado exacto: "Hay 2 grupos de 5 objetos. ¿Cuántos hay en total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=5 total=10
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 32

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **32** | Unidad: **4** | Nivel Local: **2** | Tipo de nodo: **LESSON**
- Título oficial: **Suma repetida y multiplicación**
- Subtítulo/descripción pedagógica: Convierte 4+4+4 en 4×3=12 y reconoce la equivalencia entre suma repetida y multiplicación.
- Operation: `MUL` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t02`: formulaId=`u4-repeated-add` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Suma repetida: {per} + {per} + {per} = {groups} × {per} = ?`
  - variables_json: groups: min=2 max=5 expr=`3`; per: min=2 max=5; product: min=4 max=25 expr=`groups * per`
  - tags: ['suma repetida', 'multiplicación']
- Formula `u4-repeated-add`: Suma repetida | expr=`3 + 3 + 3 = 3 × 3` | desc=La multiplicación abrevia una suma repetida.
  - Paso 1: Escribe la suma de grupos iguales. (voz/expresión: `3 + 3 + 3`)
  - Paso 2: Cuenta cuántas veces se repite. (voz/expresión: `3 veces`)
  - Paso 3: Escribe la multiplicación. (voz/expresión: `3 × 3 = 9`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t02` / formula `u4-repeated-add`)
  - Enunciado exacto: "Suma repetida: 2 + 2 + 2 = 3 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=2 total=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C2** (template `u4-t02` / formula `u4-repeated-add`)
  - Enunciado exacto: "Suma repetida: 3 + 3 + 3 = 3 × 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=3 total=9
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `9` (expectedCount=9)
- **C3** (template `u4-t02` / formula `u4-repeated-add`)
  - Enunciado exacto: "Suma repetida: 4 + 4 + 4 = 3 × 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=4 total=12
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `12` (expectedCount=12)
- **C4** (template `u4-t02` / formula `u4-repeated-add`)
  - Enunciado exacto: "Suma repetida: 5 + 5 + 5 = 3 × 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=5 total=15
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `15` (expectedCount=15)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 33

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **33** | Unidad: **4** | Nivel Local: **3** | Tipo de nodo: **LESSON**
- Título oficial: **Tablas amigables: el 2 y el 4**
- Subtítulo/descripción pedagógica: Usa la duplicación para resolver la tabla del 2 y el 4 como el doble del doble.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t03`: formulaId=`u4-tables` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cuánto es {a} × 2?`
  - variables_json: a: min=1 max=9; product: min=2 max=18 expr=`a * 2`
  - tags: ['tabla del 2']
- Formula `u4-tables`: Tablas del 2, 5 y 10 | expr=`5 × 4 = 20` | desc=Patrones para recordar las tablas.
  - Paso 1: Cuenta de cinco en cinco cuatro veces. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: El resultado es 20. (voz/expresión: `5 × 4 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t03` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 1 × 2?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C2** (template `u4-t03` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 2 × 2?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=1 total=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C3** (template `u4-t03` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 3 × 2?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=1 total=6
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C4** (template `u4-t03` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 4 × 2?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=4 porGrupo=1 total=8
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `8` (expectedCount=8)
- **C5** (template `u4-t03` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 5 × 2?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=5 porGrupo=1 total=10
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 34

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **34** | Unidad: **4** | Nivel Local: **4** | Tipo de nodo: **LESSON**
- Título oficial: **El 8 como doble del 4**
- Subtítulo/descripción pedagógica: Resuelve 8×2 a 8×6 duplicando sucesivamente a partir de la tabla del 4.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t04`: formulaId=`u4-tables` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cuánto es {a} × 5?`
  - variables_json: a: min=1 max=9; product: min=5 max=45 expr=`a * 5`
  - tags: ['tabla del 5']
- Formula `u4-tables`: Tablas del 2, 5 y 10 | expr=`5 × 4 = 20` | desc=Patrones para recordar las tablas.
  - Paso 1: Cuenta de cinco en cinco cuatro veces. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: El resultado es 20. (voz/expresión: `5 × 4 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t04` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 1 × 5?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=5
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)
- **C2** (template `u4-t04` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 2 × 5?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=1 total=10
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)
- **C3** (template `u4-t04` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 3 × 5?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=1 total=15
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `15` (expectedCount=15)
- **C4** (template `u4-t04` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 4 × 5?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=4 porGrupo=1 total=20
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `20` (expectedCount=20)
- **C5** (template `u4-t04` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 5 × 5?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=5 porGrupo=1 total=25
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `25` (expectedCount=25)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 35

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **35** | Unidad: **4** | Nivel Local: **5** | Tipo de nodo: **LESSON**
- Título oficial: **Tablas redondeables: el 5 y el 10**
- Subtítulo/descripción pedagógica: Reconoce patrones terminados en 0 o 5 en las tablas del 5 y del 10.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t05`: formulaId=`u4-tables` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cuánto es {a} × 10?`
  - variables_json: a: min=1 max=9; product: min=10 max=90 expr=`a * 10`
  - tags: ['tabla del 10']
- Formula `u4-tables`: Tablas del 2, 5 y 10 | expr=`5 × 4 = 20` | desc=Patrones para recordar las tablas.
  - Paso 1: Cuenta de cinco en cinco cuatro veces. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: El resultado es 20. (voz/expresión: `5 × 4 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t05` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 1 × 10?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=10
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)
- **C2** (template `u4-t05` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 2 × 10?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=1 total=20
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `20` (expectedCount=20)
- **C3** (template `u4-t05` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 3 × 10?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=1 total=30
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `30` (expectedCount=30)
- **C4** (template `u4-t05` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 4 × 10?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=4 porGrupo=1 total=40
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `40` (expectedCount=40)
- **C5** (template `u4-t05` / formula `u4-tables`)
  - Enunciado exacto: "¿Cuánto es 5 × 10?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=5 porGrupo=1 total=50
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `50` (expectedCount=50)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 36

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **36** | Unidad: **4** | Nivel Local: **6** | Tipo de nodo: **LESSON**
- Título oficial: **Tablas intermedias: el 3 y el 6**
- Subtítulo/descripción pedagógica: Multiplica por 3 y por 6 viendo que 6×N es el doble de 3×N, con lápiz y papel.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t06`: formulaId=`u4-arrays` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Cuenta filas y columnas: {rows} filas de {cols}. ¿Cuál es el total?`
  - variables_json: rows: min=1 max=9; cols: min=1 max=9; product: min=1 max=81 expr=`rows * cols`
  - tags: ['matriz', 'multiplicación']
- Formula `u4-arrays`: Filas y columnas | expr=`filas × columnas = total` | desc=Una cuadrícula muestra la multiplicación visualmente.
  - Paso 1: Cuenta las filas. (voz/expresión: `filas`)
  - Paso 2: Cuenta las columnas. (voz/expresión: `columnas`)
  - Paso 3: Multiplica ambos números. (voz/expresión: `filas × columnas`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t06` / formula `u4-arrays`)
  - Enunciado exacto: "Cuenta filas y columnas: 1 filas de 1. ¿Cuál es el total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u4-t06` / formula `u4-arrays`)
  - Enunciado exacto: "Cuenta filas y columnas: 1 filas de 2. ¿Cuál es el total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=2 total=2
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u4-t06` / formula `u4-arrays`)
  - Enunciado exacto: "Cuenta filas y columnas: 1 filas de 3. ¿Cuál es el total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=3 total=3
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u4-t06` / formula `u4-arrays`)
  - Enunciado exacto: "Cuenta filas y columnas: 1 filas de 4. ¿Cuál es el total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=4 total=4
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C5** (template `u4-t06` / formula `u4-arrays`)
  - Enunciado exacto: "Cuenta filas y columnas: 1 filas de 5. ¿Cuál es el total?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=5 total=5
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 37

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **37** | Unidad: **4** | Nivel Local: **7** | Tipo de nodo: **LESSON**
- Título oficial: **Números difíciles 1: tablas del 7 y del 8**
- Subtítulo/descripción pedagógica: Resuelve 7×6, 7×7, 7×8, 8×6 y 8×8 descomponiendo, con lápiz y papel.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t07`: formulaId=`u4-equal-groups` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Dobla el número: {a} × 2 = ?`
  - variables_json: a: min=1 max=9; product: min=2 max=18 expr=`a * 2`
  - tags: ['doblar', 'multiplicación']
- Formula `u4-equal-groups`: Grupos iguales | expr=`3 × 2 = 6` | desc=Multiplicar es sumar grupos del mismo tamaño.
  - Paso 1: Cuenta cuántos grupos hay. (voz/expresión: `3 grupos`)
  - Paso 2: Cuenta cuántos hay en cada grupo. (voz/expresión: `2 objetos`)
  - Paso 3: Suma los grupos. (voz/expresión: `2 + 2 + 2 = 6`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t07` / formula `u4-equal-groups`)
  - Enunciado exacto: "Dobla el número: 1 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C2** (template `u4-t07` / formula `u4-equal-groups`)
  - Enunciado exacto: "Dobla el número: 2 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=2 porGrupo=1 total=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C3** (template `u4-t07` / formula `u4-equal-groups`)
  - Enunciado exacto: "Dobla el número: 3 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=3 porGrupo=1 total=6
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C4** (template `u4-t07` / formula `u4-equal-groups`)
  - Enunciado exacto: "Dobla el número: 4 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=4 porGrupo=1 total=8
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `8` (expectedCount=8)
- **C5** (template `u4-t07` / formula `u4-equal-groups`)
  - Enunciado exacto: "Dobla el número: 5 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=5 porGrupo=1 total=10
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `10` (expectedCount=10)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 38

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **38** | Unidad: **4** | Nivel Local: **8** | Tipo de nodo: **LESSON**
- Título oficial: **Números difíciles 2: tabla del 9**
- Subtítulo/descripción pedagógica: Resuelve 9×6, 9×7, 9×8, 9×9 y 8×9 usando el truco 10×N - N.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t08`: formulaId=`u4-tables` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Multiplica: {a} × {b} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9; product: min=1 max=81 expr=`a * b`
  - tags: ['multiplicación']
- Formula `u4-tables`: Tablas del 2, 5 y 10 | expr=`5 × 4 = 20` | desc=Patrones para recordar las tablas.
  - Paso 1: Cuenta de cinco en cinco cuatro veces. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: El resultado es 20. (voz/expresión: `5 × 4 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t08` / formula `u4-tables`)
  - Enunciado exacto: "Multiplica: 1 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u4-t08` / formula `u4-tables`)
  - Enunciado exacto: "Multiplica: 1 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=2 total=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u4-t08` / formula `u4-tables`)
  - Enunciado exacto: "Multiplica: 1 × 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=3 total=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u4-t08` / formula `u4-tables`)
  - Enunciado exacto: "Multiplica: 1 × 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=4 total=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C5** (template `u4-t08` / formula `u4-tables`)
  - Enunciado exacto: "Multiplica: 1 × 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=5 total=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 39

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **39** | Unidad: **4** | Nivel Local: **9** | Tipo de nodo: **LAB**
- Título oficial: **Laboratorio 4: Fábrica de Grupos**
- Subtítulo/descripción pedagógica: Elige filas y columnas del 1 al 10 y observa en vivo los bloques agrupados y su suma repetida.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t09`: formulaId=`u4-arrays` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Propiedad conmutativa: {b} × {a} = ?`
  - variables_json: a: min=1 max=9; b: min=1 max=9; product: min=1 max=81 expr=`a * b`
  - tags: ['conmutativa', 'multiplicación']
- Formula `u4-arrays`: Filas y columnas | expr=`filas × columnas = total` | desc=Una cuadrícula muestra la multiplicación visualmente.
  - Paso 1: Cuenta las filas. (voz/expresión: `filas`)
  - Paso 2: Cuenta las columnas. (voz/expresión: `columnas`)
  - Paso 3: Multiplica ambos números. (voz/expresión: `filas × columnas`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t09` / formula `u4-arrays`)
  - Enunciado exacto: "Propiedad conmutativa: 1 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u4-t09` / formula `u4-arrays`)
  - Enunciado exacto: "Propiedad conmutativa: 2 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=2 total=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u4-t09` / formula `u4-arrays`)
  - Enunciado exacto: "Propiedad conmutativa: 3 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=3 total=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u4-t09` / formula `u4-arrays`)
  - Enunciado exacto: "Propiedad conmutativa: 4 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=4 total=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C5** (template `u4-t09` / formula `u4-arrays`)
  - Enunciado exacto: "Propiedad conmutativa: 5 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=5 total=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 40

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **40** | Unidad: **4** | Nivel Local: **10** | Tipo de nodo: **CHEST_BOSS**
- Título oficial: **Cofre Unidad 4: Campeón de las Tablas**
- Subtítulo/descripción pedagógica: Resuelve ocho multiplicaciones de las tablas intermedias y difíciles 6, 7, 8 y 9.
- Operation: `MUL` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `MUL` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u4-t10`: formulaId=`u4-arrays` op=`MUL` visualKind=`GROUP_ROWS` expectedTemplate=`{product}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Reto final: {a} × {b} × {c} = ?`
  - variables_json: a: min=1 max=5; b: min=1 max=5; c: min=1 max=5; product: min=1 max=125 expr=`a * b * c`
  - tags: ['multiplicación', 'reto']
- Formula `u4-arrays`: Filas y columnas | expr=`filas × columnas = total` | desc=Una cuadrícula muestra la multiplicación visualmente.
  - Paso 1: Cuenta las filas. (voz/expresión: `filas`)
  - Paso 2: Cuenta las columnas. (voz/expresión: `columnas`)
  - Paso 3: Multiplica ambos números. (voz/expresión: `filas × columnas`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u4-t10` / formula `u4-arrays`)
  - Enunciado exacto: "Reto final: 1 × 1 × 1 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u4-t10` / formula `u4-arrays`)
  - Enunciado exacto: "Reto final: 1 × 1 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=2
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C3** (template `u4-t10` / formula `u4-arrays`)
  - Enunciado exacto: "Reto final: 1 × 1 × 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=3
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C4** (template `u4-t10` / formula `u4-arrays`)
  - Enunciado exacto: "Reto final: 1 × 1 × 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=4
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C5** (template `u4-t10` / formula `u4-arrays`)
  - Enunciado exacto: "Reto final: 1 × 1 × 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Grupos/filas. grupos=1 porGrupo=1 total=5
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5).

## Nivel 41

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **41** | Unidad: **5** | Nivel Local: **1** | Tipo de nodo: **LESSON**
- Título oficial: **¿Qué es dividir?**
- Subtítulo/descripción pedagógica: Reparte 6÷2, 9÷3 u 8÷4 en grupos iguales y comprueba que dividir deshace la multiplicación.
- Operation: `DIV` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `DIV` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t01`: formulaId=`u5-sharing` op=`DIV` visualKind=`PIE` expectedTemplate=`{share}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Reparte {total} objetos en {groups} grupos. ¿Cuántos por grupo?`
  - variables_json: total: min=2 max=20; groups: min=2 max=5; share: min=1 max=10 expr=`total / groups`
  - tags: ['división', 'reparto']
- Formula `u5-sharing`: Reparto en partes iguales | expr=`12 ÷ 3 = 4` | desc=Dividir es repartir en grupos iguales.
  - Paso 1: Reparte un objeto en cada grupo por turnos. (voz/expresión: `12 objetos → 3 grupos`)
  - Paso 2: Sigue hasta agotar los objetos. (voz/expresión: `4 por grupo`)
  - Paso 3: Cada grupo recibe 4. (voz/expresión: `12 ÷ 3 = 4`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t01` / formula `u5-sharing`)
  - Enunciado exacto: "Reparte 2 objetos en 2 grupos. ¿Cuántos por grupo?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u5-t01` / formula `u5-sharing`)
  - Enunciado exacto: "Reparte 4 objetos en 2 grupos. ¿Cuántos por grupo?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 42

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **42** | Unidad: **5** | Nivel Local: **2** | Tipo de nodo: **LESSON**
- Título oficial: **La división como operación inversa**
- Subtítulo/descripción pedagógica: Relaciona 4×3=12 con 12÷3=4 y explica la división como operación inversa.
- Operation: `DIV` | ScaffoldLevel: `FAINT_HINT` | TopicKey: `DIV` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t02`: formulaId=`u5-exact-div` op=`DIV` visualKind=`PIE` expectedTemplate=`{quotient}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Divide en partes iguales: {total} ÷ {divisor} = ?`
  - variables_json: total: min=2 max=20; divisor: min=2 max=5; quotient: min=1 max=10 expr=`total / divisor`
  - tags: ['división']
- Formula `u5-exact-div`: División exacta | expr=`20 ÷ 5 = 4` | desc=Buscamos cuántas veces cabe el divisor.
  - Paso 1: Pregunta cuántas veces cabe 5 en 20. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: Son 4 veces. (voz/expresión: `20 ÷ 5 = 4`)
  - Paso 3: Comprueba multiplicando. (voz/expresión: `4 × 5 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t02` / formula `u5-exact-div`)
  - Enunciado exacto: "Divide en partes iguales: 2 ÷ 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u5-t02` / formula `u5-exact-div`)
  - Enunciado exacto: "Divide en partes iguales: 4 ÷ 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 43

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **43** | Unidad: **5** | Nivel Local: **3** | Tipo de nodo: **LESSON**
- Título oficial: **Divisiones exactas ÷2 y ÷5**
- Subtítulo/descripción pedagógica: Resuelve divisiones exactas hasta 20÷2 y 50÷5 usando divisor 2 o 5.
- Operation: `DIV` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `DIV` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t03`: formulaId=`u5-exact-div` op=`DIV` visualKind=`PIE` expectedTemplate=`{quotient}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Cuántas veces cabe {divisor} en {total}?`
  - variables_json: total: min=2 max=30; divisor: min=2 max=6; quotient: min=1 max=15 expr=`total / divisor`
  - tags: ['división', 'cociente']
- Formula `u5-exact-div`: División exacta | expr=`20 ÷ 5 = 4` | desc=Buscamos cuántas veces cabe el divisor.
  - Paso 1: Pregunta cuántas veces cabe 5 en 20. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: Son 4 veces. (voz/expresión: `20 ÷ 5 = 4`)
  - Paso 3: Comprueba multiplicando. (voz/expresión: `4 × 5 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t03` / formula `u5-exact-div`)
  - Enunciado exacto: "¿Cuántas veces cabe 2 en 2?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u5-t03` / formula `u5-exact-div`)
  - Enunciado exacto: "¿Cuántas veces cabe 2 en 4?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 44

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **44** | Unidad: **5** | Nivel Local: **4** | Tipo de nodo: **LESSON**
- Título oficial: **Divisiones exactas con divisores 3, 4, 6, 7, 8 y 9**
- Subtítulo/descripción pedagógica: Resuelve 42÷7, 56÷8 o 63÷9 apoyándote en las tablas de la Unidad 4 y en papel.
- Operation: `DIV` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `DIV` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t04`: formulaId=`u5-exact-div` op=`DIV` visualKind=`PIE` expectedTemplate=`{total}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Comprueba la división: {quotient} × {divisor} = ?`
  - variables_json: quotient: min=1 max=10; divisor: min=2 max=6; total: min=2 max=60 expr=`quotient * divisor`
  - tags: ['división', 'comprobación']
- Formula `u5-exact-div`: División exacta | expr=`20 ÷ 5 = 4` | desc=Buscamos cuántas veces cabe el divisor.
  - Paso 1: Pregunta cuántas veces cabe 5 en 20. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: Son 4 veces. (voz/expresión: `20 ÷ 5 = 4`)
  - Paso 3: Comprueba multiplicando. (voz/expresión: `4 × 5 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t04` / formula `u5-exact-div`)
  - Enunciado exacto: "Comprueba la división: 1 × 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)
- **C2** (template `u5-t04` / formula `u5-exact-div`)
  - Enunciado exacto: "Comprueba la división: 1 × 3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C3** (template `u5-t04` / formula `u5-exact-div`)
  - Enunciado exacto: "Comprueba la división: 1 × 4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `4` (expectedCount=4)
- **C4** (template `u5-t04` / formula `u5-exact-div`)
  - Enunciado exacto: "Comprueba la división: 1 × 5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `5` (expectedCount=5)
- **C5** (template `u5-t04` / formula `u5-exact-div`)
  - Enunciado exacto: "Comprueba la división: 1 × 6 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir respuesta en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 45

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **45** | Unidad: **5** | Nivel Local: **5** | Tipo de nodo: **LESSON**
- Título oficial: **Notaciones ÷ y /**
- Subtítulo/descripción pedagógica: Lee 15÷3 y 15/3 como la misma división, identificando arriba/izquierda el dividendo y abajo/derecha el divisor.
- Operation: `DIV` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `DIV` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t05`: formulaId=`u5-fraction-intro` op=`FRACTION` visualKind=`PIE` expectedTemplate=`{num}/{den}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `El pastel se corta en {den} partes. ¿Cómo se llama cada parte?`
  - variables_json: num: min=1 max=1; den: min=2 max=8
  - tags: ['fracciones']
- Formula `u5-fraction-intro`: Introducción a fracciones | expr=`1/4` | desc=Una fracción representa partes de un todo.
  - Paso 1: El denominador indica en cuántas partes se divide el todo. (voz/expresión: `4 partes`)
  - Paso 2: El numerador indica cuántas partes tomamos. (voz/expresión: `1 parte`)
  - Paso 3: La fracción es un cuarto. (voz/expresión: `1/4`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t05` / formula `u5-fraction-intro`)
  - Enunciado exacto: "El pastel se corta en 2 partes. ¿Cómo se llama cada parte?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/2` (expectedCount=0)
- **C2** (template `u5-t05` / formula `u5-fraction-intro`)
  - Enunciado exacto: "El pastel se corta en 3 partes. ¿Cómo se llama cada parte?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=3 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/3` (expectedCount=0)
- **C3** (template `u5-t05` / formula `u5-fraction-intro`)
  - Enunciado exacto: "El pastel se corta en 4 partes. ¿Cómo se llama cada parte?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=4 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/4` (expectedCount=0)
- **C4** (template `u5-t05` / formula `u5-fraction-intro`)
  - Enunciado exacto: "El pastel se corta en 5 partes. ¿Cómo se llama cada parte?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=5 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/5` (expectedCount=0)
- **C5** (template `u5-t05` / formula `u5-fraction-intro`)
  - Enunciado exacto: "El pastel se corta en 6 partes. ¿Cómo se llama cada parte?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=6 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/6` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ C1 template u5-t05 operation FRACTION != spec DIV
- ❌ C2 template u5-t05 operation FRACTION != spec DIV
- ❌ C3 template u5-t05 operation FRACTION != spec DIV
- ❌ C4 template u5-t05 operation FRACTION != spec DIV
- ❌ C5 template u5-t05 operation FRACTION != spec DIV

## Nivel 46

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **46** | Unidad: **5** | Nivel Local: **6** | Tipo de nodo: **LESSON**
- Título oficial: **Práctica mixta de ambas notaciones**
- Subtítulo/descripción pedagógica: Resuelve divisiones exactas de dos cifras presentadas al azar como a÷b o como a/b.
- Operation: `DIV` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `DIV` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t06`: formulaId=`u5-fraction-intro` op=`FRACTION` visualKind=`PIE` expectedTemplate=`{num}/{den}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Colorea {num} de {den} partes. Escribe la fracción.`
  - variables_json: num: min=1 max=5; den: min=2 max=8
  - tags: ['fracciones', 'partes']
- Formula `u5-fraction-intro`: Introducción a fracciones | expr=`1/4` | desc=Una fracción representa partes de un todo.
  - Paso 1: El denominador indica en cuántas partes se divide el todo. (voz/expresión: `4 partes`)
  - Paso 2: El numerador indica cuántas partes tomamos. (voz/expresión: `1 parte`)
  - Paso 3: La fracción es un cuarto. (voz/expresión: `1/4`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t06` / formula `u5-fraction-intro`)
  - Enunciado exacto: "Colorea 1 de 2 partes. Escribe la fracción."
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/2` (expectedCount=0)
- **C2** (template `u5-t06` / formula `u5-fraction-intro`)
  - Enunciado exacto: "Colorea 1 de 3 partes. Escribe la fracción."
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=3 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/3` (expectedCount=0)
- **C3** (template `u5-t06` / formula `u5-fraction-intro`)
  - Enunciado exacto: "Colorea 1 de 4 partes. Escribe la fracción."
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=4 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/4` (expectedCount=0)
- **C4** (template `u5-t06` / formula `u5-fraction-intro`)
  - Enunciado exacto: "Colorea 1 de 5 partes. Escribe la fracción."
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=5 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/5` (expectedCount=0)
- **C5** (template `u5-t06` / formula `u5-fraction-intro`)
  - Enunciado exacto: "Colorea 1 de 6 partes. Escribe la fracción."
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=6 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/6` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ C1 template u5-t06 operation FRACTION != spec DIV
- ❌ C2 template u5-t06 operation FRACTION != spec DIV
- ❌ C3 template u5-t06 operation FRACTION != spec DIV
- ❌ C4 template u5-t06 operation FRACTION != spec DIV
- ❌ C5 template u5-t06 operation FRACTION != spec DIV

## Nivel 47

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **47** | Unidad: **5** | Nivel Local: **7** | Tipo de nodo: **LESSON**
- Título oficial: **Introducción a las fracciones**
- Subtítulo/descripción pedagógica: Identifica numerador y denominador en 1/2, 1/3, 1/4, 3/4 y 2/5 usando pasteles y barras.
- Operation: `FRACTION` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `FRACTION` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t07`: formulaId=`u5-fraction-division` op=`FRACTION` visualKind=`PIE` expectedTemplate=`{num}/{den}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Una fracción también es una división: {num}/{den} = ?`
  - variables_json: num: min=1 max=5; den: min=2 max=8
  - tags: ['fracciones', 'división']
- Formula `u5-fraction-division`: Fracción como división | expr=`3/4 = 3 ÷ 4` | desc=Toda fracción puede escribirse como una división.
  - Paso 1: El numerador es el dividendo. (voz/expresión: `3`)
  - Paso 2: El denominador es el divisor. (voz/expresión: `4`)
  - Paso 3: La fracción equivale a esa división. (voz/expresión: `3 ÷ 4`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t07` / formula `u5-fraction-division`)
  - Enunciado exacto: "Una fracción también es una división: 1/2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/2` (expectedCount=0)
- **C2** (template `u5-t07` / formula `u5-fraction-division`)
  - Enunciado exacto: "Una fracción también es una división: 1/3 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=3 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/3` (expectedCount=0)
- **C3** (template `u5-t07` / formula `u5-fraction-division`)
  - Enunciado exacto: "Una fracción también es una división: 1/4 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=4 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/4` (expectedCount=0)
- **C4** (template `u5-t07` / formula `u5-fraction-division`)
  - Enunciado exacto: "Una fracción también es una división: 1/5 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=5 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/5` (expectedCount=0)
- **C5** (template `u5-t07` / formula `u5-fraction-division`)
  - Enunciado exacto: "Una fracción también es una división: 1/6 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=6 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/6` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 48

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **48** | Unidad: **5** | Nivel Local: **8** | Tipo de nodo: **LESSON**
- Título oficial: **Fracciones como división indicada**
- Subtítulo/descripción pedagógica: Explica 4/2=2, 6/3=2 y 2/4=1/2 como divisiones y equivalencias.
- Operation: `FRACTION` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `FRACTION` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t08`: formulaId=`u5-fraction-division` op=`FRACTION` visualKind=`PIE` expectedTemplate=`{num}/{den}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `¿Qué fracción del pastel está coloreada?`
  - variables_json: num: min=1 max=5; den: min=2 max=8
  - tags: ['fracciones']
- Formula `u5-fraction-division`: Fracción como división | expr=`3/4 = 3 ÷ 4` | desc=Toda fracción puede escribirse como una división.
  - Paso 1: El numerador es el dividendo. (voz/expresión: `3`)
  - Paso 2: El denominador es el divisor. (voz/expresión: `4`)
  - Paso 3: La fracción equivale a esa división. (voz/expresión: `3 ÷ 4`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t08` / formula `u5-fraction-division`)
  - Enunciado exacto: "¿Qué fracción del pastel está coloreada?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/2` (expectedCount=0)
- **C2** (template `u5-t08` / formula `u5-fraction-division`)
  - Enunciado exacto: "¿Qué fracción del pastel está coloreada?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=3 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/3` (expectedCount=0)
- **C3** (template `u5-t08` / formula `u5-fraction-division`)
  - Enunciado exacto: "¿Qué fracción del pastel está coloreada?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=4 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/4` (expectedCount=0)
- **C4** (template `u5-t08` / formula `u5-fraction-division`)
  - Enunciado exacto: "¿Qué fracción del pastel está coloreada?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=5 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/5` (expectedCount=0)
- **C5** (template `u5-t08` / formula `u5-fraction-division`)
  - Enunciado exacto: "¿Qué fracción del pastel está coloreada?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=6 seleccionadas=1
  - Acción del usuario: Escribir fracción en pizarra
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1/6` (expectedCount=0)

### 4) Auditoría de Coherencia del Nivel
- Estado: **✅ COHERENTE**
- ✅ Sin incoherencias detectadas por esta auditoría estática.

## Nivel 49

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **49** | Unidad: **5** | Nivel Local: **9** | Tipo de nodo: **LAB**
- Título oficial: **Laboratorio 5: Cortador de Fracciones y Reparto**
- Subtítulo/descripción pedagógica: Parte un pastel o barra en 2 a 10 porciones, colorea partes y observa a/b, a÷b y su multiplicación inversa.
- Operation: `FRACTION` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `FRACTION` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t09`: formulaId=`u5-fraction-division` op=`DIV` visualKind=`PIE` expectedTemplate=`{part}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Tres cuartos de {total} objetos. ¿Cuántos son?`
  - variables_json: total: min=4 max=20; part: min=1 max=15 expr=`total * 3 / 4`
  - tags: ['fracciones', 'división']
- Formula `u5-fraction-division`: Fracción como división | expr=`3/4 = 3 ÷ 4` | desc=Toda fracción puede escribirse como una división.
  - Paso 1: El numerador es el dividendo. (voz/expresión: `3`)
  - Paso 2: El denominador es el divisor. (voz/expresión: `4`)
  - Paso 3: La fracción equivale a esa división. (voz/expresión: `3 ÷ 4`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t09` / formula `u5-fraction-division`)
  - Enunciado exacto: "Tres cuartos de 4 objetos. ¿Cuántos son?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `3` (expectedCount=3)
- **C2** (template `u5-t09` / formula `u5-fraction-division`)
  - Enunciado exacto: "Tres cuartos de 8 objetos. ¿Cuántos son?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `6` (expectedCount=6)
- **C3** (template `u5-t09` / formula `u5-fraction-division`)
  - Enunciado exacto: "Tres cuartos de 12 objetos. ¿Cuántos son?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `9` (expectedCount=9)
- **C4** (template `u5-t09` / formula `u5-fraction-division`)
  - Enunciado exacto: "Tres cuartos de 16 objetos. ¿Cuántos son?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `12` (expectedCount=12)
- **C5** (template `u5-t09` / formula `u5-fraction-division`)
  - Enunciado exacto: "Tres cuartos de 20 objetos. ¿Cuántos son?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `15` (expectedCount=15)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ C1 template u5-t09 operation DIV != spec FRACTION
- ❌ C2 template u5-t09 operation DIV != spec FRACTION
- ❌ C3 template u5-t09 operation DIV != spec FRACTION
- ❌ C4 template u5-t09 operation DIV != spec FRACTION
- ❌ C5 template u5-t09 operation DIV != spec FRACTION

## Nivel 50

### 1) Identificación Curricular (CurriculumRepository)
- Nivel Global: **50** | Unidad: **5** | Nivel Local: **10** | Tipo de nodo: **CHEST_BOSS**
- Título oficial: **Cofre Final: Gran Graduación Matemática con Haru**
- Subtítulo/descripción pedagógica: Integra valor posicional, suma conmutativa y acarreo, resta con negativos, multiplicación difícil y división/fracciones en ocho retos finales.
- Operation: `COUNT` | ScaffoldLevel: `FREE_DRAW` | TopicKey: `COUNT` (no existe campo TopicKey separado; se usa Operation)

### 2) Contenido Crudo en math_seed.json / Room
- Template `u5-t10`: formulaId=`u5-exact-div` op=`DIV` visualKind=`PIE` expectedTemplate=`{quotient}` single_digit=depende (numérico/símbolo)
  - promptTemplate: `Reto final: {total} ÷ {divisor} = ?`
  - variables_json: total: min=2 max=30; divisor: min=2 max=6; quotient: min=1 max=15 expr=`total / divisor`
  - tags: ['división', 'reto']
- Formula `u5-exact-div`: División exacta | expr=`20 ÷ 5 = 4` | desc=Buscamos cuántas veces cabe el divisor.
  - Paso 1: Pregunta cuántas veces cabe 5 en 20. (voz/expresión: `5, 10, 15, 20`)
  - Paso 2: Son 4 veces. (voz/expresión: `20 ÷ 5 = 4`)
  - Paso 3: Comprueba multiplicando. (voz/expresión: `4 × 5 = 20`)

### 3) Ejercicios Reales que se Muestran al Niño (CatalogExerciseFactory + FiveConditionEngine)
- **C1** (template `u5-t10` / formula `u5-exact-div`)
  - Enunciado exacto: "Reto final: 2 ÷ 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `1` (expectedCount=1)
- **C2** (template `u5-t10` / formula `u5-exact-div`)
  - Enunciado exacto: "Reto final: 4 ÷ 2 = ?"
  - Dibujo (`ProceduralArtCanvas`): Pastel. partes=2 seleccionadas=1
  - Acción del usuario: Contar (tocar objetos opcional, muestra ordinal grande en objeto) y escribir número en pizarra; flujo unificado acepta trazo correcto
  - Pizarra muestra guía punteada: NO
  - Valor esperado exacto (`expectedResult`): `2` (expectedCount=2)

### 4) Auditoría de Coherencia del Nivel
- Estado: **❌ ERROR DE CONTENIDO**
- ❌ C1 template u5-t10 operation DIV != spec COUNT
- ❌ C2 template u5-t10 operation DIV != spec COUNT
- ❌ Spec declara exercisesRequired=8 pero el motor actual limita a 5 condiciones por nivel (N<=5).
