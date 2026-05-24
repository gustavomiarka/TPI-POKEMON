# 📋 REQUISITOS.md - Pokémon TCG Digital
**Versión:** 3.0.0 | **Fecha:** 2026-04-19

## 🎮 Requerimientos Funcionales (RF)

### RF-01. Reglas del juego
Define el núcleo del motor de juego. Es el requerimiento más crítico del proyecto: cubre la preparación de la partida, el ciclo completo de un turno, la resolución de ataques, el proceso de knockout, las condiciones especiales y las condiciones de victoria y derrota. **Todo debe ser validado y ejecutado exclusivamente en el backend.**

**a. Preparación de la partida:**
- Ambos jugadores barajan sus mazos y roban 7 cartas iniciales.
- **Mulligan (Segunda Oportunidad):** si un jugador no tiene ningún Pokémon Básico en su mano inicial, debe mostrar su mano al rival, barajar y volver a robar 7 cartas. Por cada mulligan que declare un jugador, su oponente puede robar 1 carta adicional. Se repite hasta que ambos tengan al menos un Básico.
- Cada jugador coloca su Pokémon Activo boca abajo y hasta 5 Pokémon Básicos en Banca, también boca abajo.
- Cada jugador toma las primeras 6 cartas de su mazo y las coloca boca abajo como sus cartas de Premio.
- Se lanza una moneda para determinar quién comienza. Ambos jugadores revelan sus Pokémon y comienza la partida.

**b. Estructura del turno:**
- **Fase 1 – Robo obligatorio:** el jugador roba 1 carta del mazo. El jugador que empieza no roba en su primer turno. Si al intentar robar el mazo está vacío, ese jugador pierde.
- **Fase 2 – Acciones** (en cualquier orden, todas opcionales): colocar Pokémon Básicos en Banca, evolucionar Pokémon con las restricciones correspondientes (no en el turno en que entró en juego, no en el primer turno del jugador), unir 1 carta de Energía por turno a cualquier Pokémon propio, jugar cartas de Entrenador (Objetos sin límite; 1 Partidario por turno; 1 Estadio por turno), retirar el Pokémon Activo pagando su costo de retirada (1 vez por turno), usar Habilidades de Pokémon propios.
- **Fase 3 – Ataque:** el jugador puede atacar con su Pokémon Activo. No disponible en el primer turno del jugador que empieza. El ataque finaliza el turno automáticamente.

**c. Sistema de ataque — secuencia de resolución:**
1. El jugador anuncia el ataque y verifica que su Pokémon Activo tenga la Energía requerida.
2. Si el Pokémon Activo está `Confundido`, lanzar moneda: cruz → el ataque falla, el atacante recibe 3 contadores de daño y el turno termina.
3. El jugador realiza todas las selecciones que exija el ataque (elegir objetivo, etc.).
4. Se ejecutan los requisitos previos del ataque (lanzamientos de moneda indicados en el texto de la carta, etc.).
5. Se aplican efectos que puedan modificar o cancelar el ataque (efectos de ataques del turno anterior del rival, etc.).
6. **Cálculo y aplicación del daño:**
   - Daño base indicado en la carta.
   - Modificadores por efectos de Entrenadores u otros efectos activos sobre el atacante.
   - Aplicar Debilidad del defensor (`×2` al daño).
   - Aplicar Resistencia del defensor (`−20` al daño). Mínimo: `0`.
   - Modificadores por efectos activos sobre el defensor.
   - Colocar `1` contador de daño por cada `10` puntos de daño resultantes.
7. Aplicar efectos posteriores al daño: condiciones especiales infligidas, descartes de Energía, daño a Pokémon en Banca, curación, etc.

**d. Proceso de Knockout:**
- Un Pokémon queda Fuera de Combate cuando sus contadores de daño `× 10 ≥ sus HP`.
- El Pokémon y todas las cartas unidas a él se descartan.
- El oponente toma `1` carta de Premio (o `2` cartas de Premio si el Pokémon derrotado es un Pokémon-EX).
- El dueño debe reemplazar el Pokémon Activo con uno de su Banca. Si no tiene Pokémon en Banca, pierde la partida.

**e. Condiciones especiales:**
- `Dormido`: el Pokémon no puede atacar ni retirarse. Entre turnos, lanzar moneda: cara → despierta; cruz → sigue dormido.
- `Quemado`: entre turnos, lanzar moneda: cruz → 2 contadores de daño sobre el Pokémon Quemado.
- `Confundido`: al intentar atacar, lanzar moneda: cruz → el ataque falla y el atacante recibe 3 contadores de daño.
- `Paralizado`: el Pokémon no puede atacar ni retirarse. Se cura automáticamente entre turnos al final del turno en que fue paralizado.
- `Envenenado`: entre turnos se coloca automáticamente 1 contador de daño (sin lanzar moneda).

**Gestión de incompatibilidades y procesamiento entre turnos:**
- `Dormido`, `Confundido` y `Paralizado` son mutuamente excluyentes: la condición más reciente reemplaza a la anterior.
- `Quemado` y `Envenenado` usan marcadores independientes y pueden coexistir entre sí y con cualquiera de las otras tres. Un Pokémon puede estar `Quemado + Envenenado + Paralizado` simultáneamente.
- El procesamiento entre turnos sigue este orden fijo: `(1) Envenenado → (2) Quemado → (3) Dormido → (4) Paralizado`. Luego se verifican efectos de Habilidades y se comprueba si algún Pokémon quedó Fuera de Combate.
- Todas las condiciones especiales se eliminan cuando el Pokémon se retira a la Banca o evoluciona.

**f. Condiciones de victoria y derrota:**
- **Victoria por Premios:** un jugador toma su última carta de Premio.
- **Victoria por knockout total:** el oponente no tiene ningún Pokémon en el campo para reemplazar al que fue derrotado.
- **Derrota por mazo vacío:** al intentar robar al inicio del turno, el mazo está vacío.
- **Muerte Súbita:** si ambas condiciones de victoria se cumplen simultáneamente, se inicia una nueva partida con 1 sola carta de Premio cada uno. Se repite hasta que haya un ganador.

---

### RF-02. Tipos de cartas
El sistema debe reconocer, modelar y aplicar correctamente las reglas de cada tipo de carta del juego. Cada tipo tiene comportamiento, restricciones y ciclo de vida propios que el motor de juego debe respetar.
- **Pokémon:** cartas con HP, ataques, debilidad, resistencia y costo de retirada. Pueden ser Básico, Fase 1 o Fase 2. Las cartas de Fase 1 y Fase 2 son cartas de evolución: no se puede evolucionar en el primer turno en que el Pokémon entra en juego, ni en el primer turno del jugador.
- **Pokémon-EX:** Pokémon Básico con mayor HP y ataques más poderosos. Regla especial: cuando un Pokémon-EX queda Fuera de Combate, el oponente toma 2 cartas de Premio en lugar de 1. El sufijo `-EX` forma parte del nombre del Pokémon.
- **Energía Básica:** sin límite de copias en el mazo; se puede unir 1 por turno a cualquier Pokémon en juego.
- **Energía Especial:** máximo 4 copias en el mazo; con efectos adicionales según el texto de la carta.
- **Entrenador – Objeto:** se puede jugar ilimitadas veces por turno; efecto inmediato y luego se descarta.
- **Entrenador – AS TÁCTICO:** subtipo especial de Objeto de alto impacto. *(Nota: Ignorado en este proyecto ya que el set XY1 no contiene cartas de este subtipo).*
- **Entrenador – Partidario:** solo 1 por turno; efecto inmediato y luego se descarta.
- **Entrenador – Estadio:** solo 1 por turno; permanece en juego (zona compartida); reemplaza al Estadio anterior si lo hubiera.
- **Entrenador – Herramienta Pokémon:** se une a un Pokémon (máximo 1 por Pokémon); permanece hasta que el Pokémon sea descartado.
- **(Opcional) Pokémon Megaevolución:** evolución de un Pokémon-EX. Regla especial: al convertir un Pokémon en Megaevolución, el turno del jugador termina inmediatamente. Al quedar Fuera de Combate, el oponente toma 2 cartas de Premio. Su implementación será considerada mejora y sumará puntos extra en la evaluación.

---

### RF-03. Gestión del juego
Define el ciclo de vida completo de una partida: desde su creación hasta la detección del ganador. Establece los estados del sistema, la responsabilidad exclusiva del backend como fuente de verdad, y los requisitos de persistencia y trazabilidad en tiempo de ejecución.
- Gestión del ciclo completo de una partida: creación, matchmaking entre dos jugadores, gestión de turnos y su orden, y detección de la condición de finalización.
- **Gestión de los estados del juego:**
  - `WAITING` — esperando que un segundo jugador se una.
  - `SETUP` — preparación del tablero (mulligan, colocación inicial, cartas de Premio).
  - `ACTIVE` — partida en curso; incluye el ciclo de turnos con sus fases (`DRAW → MAIN → ATTACK → BETWEEN_TURNS`).
  - `FINISHED` — partida finalizada con un ganador determinado.
- El backend es la única fuente de verdad del estado del juego en todo momento. El frontend es únicamente una capa de presentación.
- El juego debe mantener un log completo de todos los eventos y acciones de cada partida (turno, jugador, acción, resultado), utilizable para auditoría, revisión y reconexión.
- Persistencia automática del estado completo del juego luego de cada acción relevante, suficiente para reconstruir la partida ante cualquier eventualidad o desconexión.
- Los datos de cartas se obtienen del caché local en base de datos (cargado por el Deck Builder vía `pokemontcg.io`). El motor del juego **no debe realizar llamadas directas a la API externa durante una partida**.
- **Entrenamiento contra Bot con Memoria Adaptativa:**
  - Permite a los jugadores jugar partidas individuales contra un oponente virtual (bot).
  - Tres niveles de dificultad con comportamientos y tácticas diferenciadas:
    - **Fácil (EASY):** realiza movimientos básicos aleatorios de forma ágil y secuencial.
    - **Medio (MEDIUM):** presenta una táctica defensiva y conservadora; prioriza cartas de curación (Poción), retira Pokémon activos dañados con HP < 30%, y distribuye energía selectivamente para minimizar bajas.
    - **Difícil (HARD):** presenta una táctica altamente agresiva que maximiza el daño del oponente mientras minimiza pérdidas. Implementa un motor heurístico estocástico utilizando la distribución probabilística **Softmax** para evitar patrones predecibles.
  - **Memoria Persistente y Aprendizaje Dinámico:** registra las métricas de juego del usuario (curación, agresividad, acumulación de energías) y, mediante un hilo asíncrono `@Async` al finalizar el duelo, actualiza un perfil dinámico del jugador en base de datos aplicando un **Suavizado Exponencial Móvil (EMA)** para anticipar futuras jugadas.
  - Las partidas de entrenamiento contra el bot clonan el mazo actual del jugador (Opción A) y se excluyen del ranking competitivo global para evitar farmear victorias de forma deshonesta.
- *(Opcional)* Chat de comunicación entre los dos jugadores durante la partida.
- *(Opcional)* Sistema de ranking o historial de partidas por jugador.

---

### RF-04. Construcción de mazos
Cubre la implementación del Deck Builder: interfaz para armar mazos, integración con la API de cartas, validación según las reglas oficiales y persistencia por jugador. Es el punto de entrada al juego y el único lugar donde se consume la API externa.
- **Restricción de expansiones (base obligatoria):** el Deck Builder debe trabajar con el set XY (XY Unlimited, código `xy1`, lanzamiento 05/02/2014, 146 cartas) como expansión base. Todas las funcionalidades de construcción, validación y juego deben funcionar correctamente con las cartas de este set. Si un equipo incorpora expansiones adicionales y el juego funciona correctamente con ellas, se considerará una mejora opcional con puntaje extra.
- Implementar un Deck Builder que permita buscar cartas de la API `pokemontcg.io` (v2) filtrando por el set `xy1`, agregar cartas al mazo y gestionar los mazos guardados del jugador.
- **Validación del mazo según las reglas oficiales:**
  - Exactamente 60 cartas.
  - Máximo 4 copias del mismo nombre (excepto Energía Básica, sin límite de copias).
  - *(La restricción de AS TÁCTICO no aplica porque no existen en el set XY1).*
  - Al menos 1 Pokémon Básico.
- Persistencia de mazos en base de datos: crear, editar, eliminar y listar mazos por jugador.
- Interfaz visual clara que muestre: contador de cartas (`0/60`), límites de copias por carta, y errores de validación con mensajes descriptivos y accionables.

---

### RF-05. Guardado y persistencia del estado
Especifica qué datos deben persistirse y con qué nivel de detalle, de forma que la partida pueda reconstruirse completamente ante cualquier falla o desconexión.
- El estado persistido después de cada acción relevante debe incluir como mínimo: estado del tablero (Pokémon Activo y Banca de cada jugador con sus cartas unidas), manos de ambos jugadores, mazos (orden incluido), pilas de descarte, cartas de Premio, contadores de daño sobre cada Pokémon, condiciones especiales activas, y flags del turno (fase actual, acciones ya realizadas: si ya unió Energía, si ya retiró, si ya jugó Partidario, etc.).
- El estado guardado debe ser suficiente para reconstruir la partida completa en cualquier momento sin pérdida de información.
- El registro de acciones (log) debe ser completo e inmutable: cada entrada debe indicar turno, jugador, tipo de acción y resultado. Este log es la fuente para auditoría, revisión de partidas y reconexión de jugadores desconectados.

---

### RF-06. Comunicación en tiempo real
Establece los requisitos de sincronización entre clientes y servidor durante la partida. El uso de WebSockets es obligatorio y su implementación es responsabilidad investigativa del equipo.
- El juego debe implementar comunicación bidireccional en tiempo real entre clientes y servidor utilizando WebSockets.
- Sincronizar el estado del juego entre ambos jugadores después de cada acción válida, enviando actualizaciones a ambos clientes.
- Notificar a los jugadores sobre eventos relevantes: inicio de turno, knockout, toma de carta de Premio, condiciones especiales aplicadas y fin de partida.
- Manejo robusto de reconexiones: si un cliente se desconecta, debe poder reconectarse y recibir el estado actualizado de la partida para continuar jugando.
- El backend es la única fuente de verdad del estado del juego. El frontend **no debe tomar decisiones de juego ni modificar el estado localmente** — solo presenta lo que el servidor indica.

---

### RF-07. Interfaz de usuario
Define la experiencia visual del juego: el lobby, el tablero interactivo, los controles disponibles por fase y la información que debe mostrarse en tiempo real a cada jugador.
- El juego debe tener una landing page con: título del proyecto, breve descripción del juego, botón para iniciar sesion y botón para ver reglas.
- El usuario debe poder iniciar sesion con su correo y contraseña. 
- El usuario debe poder registrarse con su correo, nombre de usuario y contraseña, y se debe validar que el correo no exista en la base de datos. Ademas debe tener un sistema de confirmacion de correo mediante un enlace enviado al mismo, validar formato de correo. El nombre de usuario no debe repetirse.
- La contraseña debe ser hasheada con BCrypt y debe tener 8 caracteres como minimo entre ellos una mayuscula y un numero.
- Debe tener una pantalla de perfil para cada usuario, donde se muestren sus partidas ganadas y perdidas y estadisticas generales del jugador.
- Debe tener una pantalla de configuracion para cada usuario, donde se muestren sus configuraciones actuales y se pueda configurar el idioma, notificaciones, modo oscuro/claro, modificar contraseña, antes de salir de dicha pantalla debe guardar los cambios.
- Debe tener una pantalla de construccion de mazos, donde el usuario pueda crear, editar y eliminar mazos.
- Debe tener una pantalla principal donde se muestren los mazos del usuario y un boton para ingresar al lobby. Al entrar a un mazo se debe poder editar, borrar y seleccionar como mazo activo.
- Implementar un lobby donde los jugadores puedan crear partidas nuevas y unirse a partidas disponibles.
- Implementar una pantalla de juego con tablero interactivo dividido en zonas: zona del oponente (Pokémon Activo, Banca, mazo, cartas de Premio, pila de descarte), zona del jugador (ídem), zona compartida para el Estadio activo, y mano del jugador.
- Sistema de `drag & drop` para: colocar Pokémon Básicos en Banca, unir Energías a un Pokémon específico, equipar Herramientas, y jugar cartas de Entrenador (con selección de target cuando la carta lo requiera).
- Visualización en tiempo real de: HP actual vs HP máximo, contadores de daño, Energías unidas, Herramienta equipada, condición especial activa (rotación de carta para Dormido, Confundido y Paralizado; marcador para Quemado y Envenenado), cantidad de cartas de Premio restantes de cada jugador, y cantidad de cartas en la mano del oponente (sin revelar el contenido).
- Panel de acciones con botones habilitados o deshabilitados según la fase del turno y las acciones ya realizadas: Evolucionar, Unir Energía, Jugar Entrenador, Retirar, Atacar, Finalizar Turno.
- Log de acciones visible durante la partida con el historial cronológico de eventos.
- Notificaciones visuales para eventos relevantes: inicio de turno, ataques resueltos, knockouts, toma de cartas de Premio, condiciones especiales aplicadas y fin de partida.
- Visualizar y permitir el uso de Habilidades de Pokémon (Abilities) desde el tablero.
- **(Opcional)** Animaciones para ataques, evoluciones y knockouts.

---

## ⚙️ Requerimientos No Funcionales (RNF)

### RNF-01. Rendimiento y optimización
- Las acciones de juego deben tener un tiempo de respuesta promedio menor a `200ms`.
- La búsqueda de cartas en la API o en el caché local debe responder en menos de `500ms`.
- El frontend debe renderizar el tablero y procesar acciones interactivas con tiempos de respuesta acordes al juego.
- Optimizar la carga de recursos visuales (imágenes de cartas) utilizando formatos eficientes.

### RNF-02. Calidad del código y buenas prácticas
- El código backend debe seguir las convenciones de Java 21 y mantener alta calidad en términos de legibilidad, mantenibilidad y escalabilidad.
- Aplicar los principios SOLID, en particular el de responsabilidad única, para garantizar una arquitectura modular y robusta.
- El Game Engine debe estar completamente aislado del resto de la aplicación, con componentes independientes y testeables: `RuleValidator`, `DamageCalculator`, `StatusEffectManager`, `VictoryConditionChecker` y `TurnManager`.
- Utilizar Maven como herramienta de gestión de dependencias y construcción del proyecto.
- El código frontend debe seguir las mejores prácticas de Angular 21+, con TypeScript tipado estrictamente y arquitectura por componentes y servicios, siguiendo la guía de estilo oficial de Angular.
- La interfaz debe ser funcional y usable en dispositivos de escritorio y tablet, accesible desde Chrome, Firefox, Safari y Edge.

### RNF-03. Pruebas unitarias y cobertura de código
- Implementar pruebas unitarias con JUnit y Mockito para garantizar la calidad y el correcto funcionamiento del código.
- Lograr una cobertura de código con JaCoCo de al menos `80%` sobre el total del proyecto.
- Los componentes `RuleValidator`, `DamageCalculator` y `StatusEffectManager` deben alcanzar una cobertura mayor al `90%`, dado que concentran la lógica crítica del juego.
- Implementar tests de integración que cubran los casos de uso principales: partida completa, mulligan múltiple, evolución, knockout y victoria.
- Implementar al menos tests E2E básicos en el frontend cubriendo el flujo completo: crear mazo, unirse a partida y ejecutar un turno.

### RNF-04. Diseño de software y patrones de diseño
- Aplicar un enfoque de diseño modular y bien estructurado, utilizando patrones de diseño apropiados para mejorar la calidad y mantenibilidad del código.
- **Patrones recomendados para este dominio:**
  - `State` — para los estados del turno (`DRAW, MAIN, ATTACK, BETWEEN_TURNS`) y los estados de la partida (`WAITING, SETUP, ACTIVE, FINISHED`).
  - `Strategy` — para los efectos de cada tipo de carta de Entrenador y para los efectos de cada ataque.
  - `Chain of Responsibility` — para el pipeline de resolución del ataque (los 7 pasos definidos en RF-01c).
  - `Observer` — para notificar eventos de juego a ambos clientes vía WebSocket.
  - `Repository` — para la capa de acceso a datos de cartas, mazos y estado de partida.
  - `Facade` — para el GameEngine, exponiendo una API interna simple al resto de la aplicación y ocultando la complejidad del motor de reglas.
- Se valorará especialmente que el Game Engine esté completamente aislado e independiente del transporte (REST/WebSocket), siguiendo el principio de inversión de dependencias.

### RNF-05. Seguridad
- Evitar el uso de librerías con vulnerabilidades críticas o altas conocidas.
- Todas las acciones de juego deben ser validadas en el backend; las validaciones del frontend son complementarias y no reemplazan a las del servidor.
- La mano del oponente **nunca debe enviarse al cliente** — solo la cantidad de cartas.
- El orden del mazo y el contenido de las cartas de Premio deben permanecer ocultos hasta el momento que las reglas indiquen.
- Implementar validaciones en todas las entradas de usuario y un manejo adecuado de errores en todas las interacciones con el backend.
- **(Opcional)** Implementar autenticación mediante JWT para identificar a los jugadores.

### RNF-06. Usabilidad y experiencia de usuario
- La interfaz debe ser intuitiva y fácil de usar, con una experiencia de usuario agradable.
- Los mensajes de error deben ser claros, descriptivos y accionables. Ejemplo: en lugar de `"Error de validación"`, mostrar `"No puedes atacar: te falta 1 Energía de Fuego para usar este ataque"`.
- Los elementos de la interfaz deben tener feedback visual inmediato ante cada acción: botones habilitados/deshabilitados según el contexto, highlights de targets válidos y retroalimentación ante cada acción relevante.
- Las transiciones entre los diferentes estados del juego deben ser fluidas.

---

## ✅ Criterios de Aceptación

| ID | Condición |
|:---|:---|
| `CA-RF01-01` | Al iniciar, cada jugador recibe exactamente 7 cartas. Si no hay Básico, el sistema fuerza mulligan y otorga +1 carta al rival por cada mulligan. Se repite hasta que ambos tengan ≥1 Básico. |
| `CA-RF01-02` | El jugador inicial no roba en su primer turno. Si el mazo está vacío al intentar robar, se declara derrota inmediata. |
| `CA-RF01-03` | El ataque sigue estrictamente la secuencia de 7 pasos: 1. Validar energía → 2. Confusión (moneda) → 3. Selección objetivo → 4. Pre-requisitos → 5. Modificadores previos → 6. Cálculo daño → 7. Efectos post-daño. |
| `CA-RF01-04` | Fórmula de daño: base + mods_atq → ×2 debilidad → −20 resistencia (mín 0) + mods_def → 1 contador por cada 10 pts. |
| `CA-RF01-05` | Knockout: contadores × 10 ≥ HP → descarta Pokémon + unidas → rival toma 1 Premio (2 si es EX) → si no hay Banca, derrota. |
| `CA-RF01-06` | Condiciones especiales: Dormido/Confundido/Paralizado son excluyentes (última reemplaza). Quemado+Envenenado coexisten. Procesamiento entre turnos: (1) Envenenado → (2) Quemado → (3) Dormido → (4) Paralizado → Habilidades → KO check. |
| `CA-RF01-07` | Victorias: Premios=0, KO total sin reemplazo, mazo vacío al robar. Muerte súbita: si se cumplen ambas, reinicia con 1 Premio. |
| `CA-RF02-01` | Evoluciones: bloqueadas en turno de entrada y turno 1 del jugador. Validación server-side obligatoria. |
| `CA-RF02-02` | Energía Básica: sin límite en mazo, máx 1 por turno. Especial: máx 4 en mazo, efectos según texto. |
| `CA-RF02-03` | Entrenadores: Objeto (ilimitados), Partidario (1/turno), Estadio (1/turno, reemplaza anterior), Herramienta (1/Pokémon, se descarta con él). |
| `CA-RF02-04` | AS TÁCTICO: (N/A - No aplica para set XY1). |
| `CA-RF02-05` **(Opcional)** | Megaevolución: termina turno inmediatamente al jugar. Entrega 2 Premios al KO. Solo evaluable si RF-01 a RF-07 están completos. |
| `CA-RF03-01` | Máquina de estados: `WAITING → SETUP → ACTIVE → FINISHED`. Transiciones validadas y registradas en log. |
| `CA-RF03-02` | Backend es única fuente de verdad. Frontend solo renderiza. Rechazo automático de acciones inválidas con `400 Bad Request` + mensaje descriptivo. |
| `CA-RF03-03` | Log inmutable por acción: `{turno, jugador, acción, parámetros, resultado, timestamp}`. Persistido en DB antes de responder. |
| `CA-RF03-04` | No llamadas a `pokemontcg.io` durante partida. Solo lectura desde caché local. |
| `CA-RF03-05` | **Dificultades del Bot**: Duelo contra Bot con tres niveles. Fácil (aleatorio), Medio (defensivo/curación/retirada oportuna con HP < 30%), y Difícil (agresivo/heurística táctica). |
| `CA-RF03-06` | **Memoria del Bot**: El bot de dificultad Difícil aprende dinámicamente utilizando Suavizado Exponencial Móvil (EMA) asíncrono y guarda perfiles de tendencia de oponentes específicos en la tabla `bot_memories`. |
| `CA-RF03-07` | **Matchmaking y Clonación**: Opción de crear duelo contra Bot duplicando el mazo seleccionado (Opción A) con un retardo visual orgánico programado de 1000ms para simular tiempo de pensamiento del bot. |
| `CA-RF04-01` | Filtro por defecto: `set=xy1`. Expansión base obligatoria. Funcionalidad completa con solo xy1. |
| `CA-RF04-02` | Validación en tiempo real: 60 cartas, máx 4/nombre (excepto Energía Básica), ≥1 Básico. UI muestra errores accionables. |
| `CA-RF04-03` | CRUD de mazos por usuario. Persistencia en PostgreSQL/MySQL con constraints de integridad. |
| `CA-RF04-04` | Búsqueda responde en `<500ms`. Primera carga sincroniza API v2, siguientes usan caché local. |
| `CA-RF05-01` | Snapshot completo tras cada acción: tablero, manos, mazos (orden), descartes, Premios, contadores, condiciones, flags de turno. |
| `CA-RF05-02` | Reconexión: cliente recupera estado exacto sin pérdida. Test de integración simula caída en fase MAIN y valida recuperación. |
| `CA-RF05-03` | Log completo e inmutable utilizado para auditoría y reconstrucción de partida. |
| `CA-RF06-01` | WebSockets obligatorios. Sincronización `<200ms` promedio entre cliente-servidor-cliente. |
| `CA-RF06-02` | Notificaciones push para: inicio turno, KO, Premio, condición aplicada, fin partida. |
| `CA-RF06-03` | Heartbeat/ping-pong cada 5s. Desconexión detectada y reconexión sin reiniciar partida. |
| `CA-RF06-04` | Frontend nunca modifica estado localmente. Solo aplica `applyState(serverSnapshot)`. |
| `CA-RF07-01` | Lobby: crear/unirse a partidas. Panel de juego dividido en zonas claras (propio, rival, compartido, mano). |
| `CA-RF07-02` | Drag & drop funcional para: Banca, Energía, Herramienta, Entrenador. Highlight de targets válidos. |
| `CA-RF07-03` | Visualización: HP, contadores, energía, condiciones (rotación/marcadores), Premios restantes, mano rival (solo cantidad). |
| `CA-RF07-04` | Botones de acción habilitados/deshabilitados según fase y restricciones. Log visible. Notificaciones visuales. |
| `CA-RF07-05` | Responsive: funcional en desktop y tablet. Compatible con Chrome, Firefox, Safari, Edge. |

---

## 🧪 Matriz de Casos de Prueba × Criterios de Aceptación

| ID Caso | Requisito / Criterio | Descripción | Tipo | Pasos Clave | Resultado Esperado | Puntos Rúbrica |
|:---|:---|:---|:---|:---|:---|:---|
| `TC-RF01-01` | RF-01a / CA-RF01-01 | Validación de Mulligan múltiple | Integración | 1. Iniciar partida<br>2. Forzar mano sin Básicos en J1<br>3. Declarar mulligan | J1 baraja y roba 7 nuevas. J2 recibe +1 carta. Repite hasta tener ≥1 Básico. Estado `SETUP` se mantiene. | 10 (Funcionalidad) |
| `TC-RF01-02` | RF-01c / CA-RF01-03 | Secuencia de ataque (7 pasos) + Confusión | Unit + Integración | 1. Pokémon activo con energía suficiente y condición `Confundido`<br>2. Anunciar ataque | Paso 2 ejecuta moneda: cruz → ataque cancelado, J1 recibe 3 contadores, turno finaliza. No se ejecutan pasos 3-7. | 5 (Daño) + 5 (Reglas) |
| `TC-RF01-03` | RF-01c / CA-RF01-04 | Cálculo exacto de daño con modificadores | Unit | 1. Base 60, ModAtq +10, Debilidad ×2, Resistencia −20, ModDef +10<br>2. Resolver cálculo | `(60+10)*2−20+10 = 100` → 10 contadores. Mínimo 0 garantizado. Log registra fórmula aplicada. | 5 (Daño) |
| `TC-RF01-04` | RF-01e / CA-RF01-06 | Procesamiento entre turnos de condiciones | Unit | 1. Aplicar `Quemado` + `Envenenado`<br>2. Finalizar turno del defensor | Orden fijo: `(1) Envenenado → 1 cont` → `(2) Quemado → moneda` → `(3/4) Dormido/Paralizado`. Verifica KO post-condiciones. | 5 (Condiciones) |
| `TC-RF01-05` | RF-01f / CA-RF01-07 | Victoria simultánea → Muerte Súbita | Integración | 1. Ambos jugadores en 1 carta de Premio restante<br>2. Resolver KO o toma de premio | Sistema detecta condición dual, reinicia partida con 1 Premio por jugador. Estado `FINISHED → SETUP`. | 10 (Funcionalidad) |
| `TC-RF02-01` | RF-02 / CA-RF02-01 | Restricción de evolución en turno 1 | Unit | 1. Jugar Básico en turno 1<br>2. Intentar evolucionar a Fase 1 | Backend retorna `400 Bad Request` con mensaje descriptivo. Estado no cambia. | 10 (Validaciones backend) |
| `TC-RF02-02` | RF-02 / CA-RF02-03 | Regla Pokémon-EX (2 Premios) y Partidarios | Unit + Integración | 1. Derrotar Pokémon-EX<br>2. Intentar jugar Partidario 2° vez en mismo turno | J2 toma 2 Premios. Segundo Partidario bloqueado. Log registra ambas acciones. | 10 (Funcionalidad) |
| `TC-RF03-01` | RF-03 / CA-RF03-02 | Backend como única fuente de verdad | Integración / Seguridad | 1. Frontend intenta inyectar acción no autorizada<br>2. Validar contra `RuleValidator` | Acción rechazada, estado intacto, log inmutable generado. Frontend solo refleja snapshot válido. | 10 (Validaciones backend) |
| `TC-RF04-01` | RF-04 / CA-RF04-02 | Validación de Deck Builder | E2E / Unit | 1. Agregar 61 cartas, 0 Básicos<br>2. Intentar guardar | UI muestra errores accionables. DB rechaza insert. Contador `0/60` activo. | 10 (Funcionalidad) |
| `TC-RF05-01` | RF-05 / CA-RF05-02 | Reconexión sin pérdida de estado | Integración | 1. Partida en fase `MAIN`<br>2. Cerrar WebSocket J1<br>3. Reconectar tras 15s | Cliente recibe snapshot completo, UI restaura tablero/manos/flags, partida continúa sin reinicio. | 10 (Funcionalidad) |
| `TC-RF06-01` | RF-06 / CA-RF06-01 | Sincronización WebSocket <200ms | Performance | 1. J1 ejecuta acción<br>2. Medir latencia hasta render en J2 | Latencia media ≤200ms en 10 muestras. Notificación push recibida por ambos. | 5 (Frontend) |
| `TC-RF07-01` | RF-07 / CA-RF07-02 | Drag & Drop + Feedback visual | E2E | 1. Fase `MAIN`<br>2. Arrastrar Energía Básica a Pokémon válido<br>3. Intentar arrastrar segunda Energía | Primera: highlight verde, energía unida, botón se deshabilita. Segunda: drop rechazado, tooltip explicativo. | 6 (Frontend) |
| `TC-RNF-03-01` | RNF-03 / CA-RNF-03 | Cobertura JaCoCo obligatoria | Automatizado | 1. Ejecutar `mvn test jacoco:report`<br>2. Validar thresholds | Global ≥80%. `RuleValidator`, `DamageCalculator`, `StatusEffectManager` ≥90%. Build falla si no cumple. | 5 (Testing) |
| `TC-RNF-05-01` | RNF-05 / CA-RNF-05 | Seguridad: mano rival oculta | Seguridad | 1. Inspeccionar payload WebSocket/REST<br>2. Buscar `opponentHand` | Payload solo incluye `handSize: X`. Nunca IDs, nombres o stats de cartas rivales. | 4 (Manejo errores/seg) |
| `TC-RNF-01-01` | RNF-01 / CA-RNF-01 | Performance búsqueda cartas | Performance | 1. Query a caché local con filtro `set=xy1`<br>2. Medir tiempo respuesta | Respuesta <500ms en p95. Sin llamadas a `pokemontcg.io` durante partida. | RNF-01 |
| `TC-RF03-05` | RF-03 / CA-RF03-05 | Duelo contra Bot (Fácil/Medio/Difícil) | Unit + Integración | 1. Iniciar duelo vs bot Medio/Difícil<br>2. Simular daño a activo del bot | El bot Medio retira activo con HP < 30% y se cura. El bot Difícil evalúa heurísticas estocásticas usando Softmax. | 10 (Bot AI) |
| `TC-RF03-06` | RF-03 / CA-RF03-06 | Memoria y Aprendizaje EMA del Bot | Unit + Integración | 1. Finalizar partida contra Bot difícil<br>2. Verificar cálculo asíncrono | Hilo asíncrono calcula las métricas de juego basándose en la bitácora e incrementa la memoria en la DB usando factor $\alpha = 0.25$. | 10 (Bot Memory) |

---

## Componentes Críticos del Game Engine (Backend)
### 🔍 TC-INT-RV-01 | RuleValidator → Validación de Mazo y Movimientos
| Campo | Detalle |
|-------|---------|
| Tipo | Integración (@SpringBootTest + @DataJpaTest) |
| Precondición | DB con set xy1 cargado en caché. Repositorio CardRepository y DeckRepository activos. |
| Pasos | 
1. Crear mazo con: 61 cartas, 0 Pokémon Básico.
2. Ejecutar deckValidationService.validate(deck).
3. Corregir errores y validar mazo válido (60 cartas, 1 AS, 2 Básicos, ≤4/nombre).|
| Resultado Esperado | Rechazo con 3 mensajes accionables. Aceptación del mazo válido. Persistencia en PostgreSQL/MySQL con constraints CHECK (total_cards = 60), CHECK (count(acronym='AS_TACTICO') ≤ 1).|
| Código Base | java @Test void validateDeck_invalidAndValid() { Deck invalid = buildDeck(61, 0); assertThatThrownBy(() -> validator.validate(invalid)) .isInstanceOf(DeckValidationException.class); Deck valid = buildDeck(60, 2); assertDoesNotThrow(() -> validator.validate(valid)); }|
| Rúbrica | 10 pts (Validaciones backend) + 5 pts (DB constraints) |


### TC-INT-DC-01 | DamageCalculator → Pipeline de 7 Pasos y Fórmula Exacta
| Campo | Detalle |
|-------|---------|
| Tipo | Integración (@ExtendWith(MockitoExtension.class)) |
| Precondición | Instancias de Attack, Pokemon (atacante/defensor), ModifierService. |
| Pasos | 
1. Configurar ataque base 60, mod atacante +10, debilidad ×2, resistencia −20, mod defensor +10.
2. Ejecutar damageCalculator.resolve(attack, attacker, defender).
3. Validar salida de contadores y log inmutable.|
| Resultado Esperado |
(60+10)*2−20+10 = 100 → 10 contadores. Daño mínimo 0 garantizado. Log registra cada paso del CoR. |
| Código Base | java @ParameterizedTest @CsvSource({"80, 0, 0, 8, 60, 0, 6, 0, 5"}) void calculateDamage_exactFormula(...) { DamageResult res = calc.calculate(...); assertEquals(expectedCounters, res.damageCounters()); assertEquals(0, res.minDamageCheck()); }|
| Rúbrica | 5 pts (Cálculo de daño) + 5 pts (CoR + Logs) |

### TC-INT-SE-01 | StatusEffectManager → Incompatibilidades y Orden de Procesamiento
| Campo | Detalle |
|-------|---------|
| Tipo | Integración (@ExtendWith(MockitoExtension.class)) |
| Precondición | Pokemon activo con lista vacía de estados. CoinService mockeado. |
| Pasos |
1. Aplicar POISON + BURN.
2. Ejecutar processBetweenTurns().
3. Aplicar PARALYZED luego SLEEPED. Verificar reemplazo.
4. Evolucionar Pokémon. Verificar limpieza de estados. |
| Resultado Esperado |
Orden fijo: (1) Poison → 1 dmg → (2) Burn → coin: tails → 2 dmg. SLEEPED reemplaza a PARALYZED. Evolución/Retiro elimina todos. |
| Código Base | java @Test void processBetweenTurns_orderAndExclusivity() { manager.apply(pokemon, POISON); manager.apply(pokemon, BURN); when(coin.flip()).thenReturn(false); manager.processBetweenTurns(pokemon); assertEquals(3, pokemon.getDamageCounters()); manager.apply(pokemon, SLEEPED); assertFalse(pokemon.hasStatus(PARALYZED)); }|
| Rúbrica | 5 pts (Condiciones especiales) + 4 pts (State/Observer)

### TC-INT-TM-01 | TurnManager + VictoryConditionChecker → Máquina de Estados y Victoria
| Campo | Detalle |
|-------|---------|
| Tipo | Integración (@SpringBootTest(webEnvironment = RANDOM_PORT)) |
| Precondición | Partida en estado ACTIVE. TurnManager inyectado. |
| Pasos |
1. Ejecutar fase DRAW (skip turno 1).
2. Ejecutar MAIN → ATTACK → fin automático.
3. Vaciar mazo y forzar robo.
4. Eliminar último Pokémon en Banca tras KO. |
| Resultado Esperado |
Transiciones DRAW → MAIN → ATTACK → BETWEEN_TURNS. Vacío en DRAW → FINISHED (derrota). Sin Banca tras KO → FINISHED (victoria rival). |
| Código Base |
java @Test void turnManager_fullCycleAndLossConditions() { manager.startTurn(player1, true); manager.executePhase(DRAW); // skipped manager.executePhase(ATTACK); assertTrue(game.isTurnEnded()); deck.clear(); assertThrows(EmptyDeckLossException.class, () -> manager.executePhase(DRAW)); }|
| Rúbrica | 10 pts (Partida completa) + 6 pts (State Pattern)

### Tests E2E (Frontend + Backend + WebSockets)
🧩 TC-E2E-FLOW-01 | Flujo Completo: Deck Builder → Lobby → Partida → Victoria
| Campo | Detalle |
|-------|---------|
| Herramienta | Cypress / Playwright + Spring @SpringBootTest + WebSocketTestClient |
| Precondición | Angular ng serve, Spring Boot API corriendo, DB con seed xy1, 2 navegadores emulando jugadores. |
| Pasos |
1. J1 crea mazo válido en Deck Builder.
2. Crea partida → espera en WAITING.
3. J2 se une → transición a SETUP.
4. Ambos resuelven mulligan si aplica.
5. J1 coloca Básico en Banca, une Energía, usa Partidario.
6. J1 ataca → resuelve daño → toma 1 Premio.
7. Repite hasta tomar último Premio → FINISHED. |
| Resultado Esperado |
UI actualizada en tiempo real vía WS. Botones habilitados/deshabilitados por fase. Log visible. Estado persistente tras recarga. Victoria declarada. |
| Código Cypress |
js it('full_match_flow', () => { cy.createDeck('xy1-valid.json'); cy.visit('/lobby'); cy.get('#create-match').click(); cy.joinAsPlayer2(); cy.dragPokemonToBench(); cy.dragEnergyToActive(); cy.clickAttack('Tackle'); cy.get('#prize-count').should('contain', '5'); cy.get('#game-log').should('contain', 'Jugador 1 ataca'); cy.get('#winner-banner').should('exist'); }); |
| Rúbrica | 10 pts (Funcionalidad) + 15 pts (Frontend + WS) + 2 pts (E2E) |

### TC-E2E-RECONNECT-01 | Reconexión Robusta y Sincronización de Estado
| Campo | Detalle |
|-------|---------|
| Pasos |
1. Partida en MAIN con J1.
2. Cerrar pestaña J1.
3. Realizar 3 acciones como J2.
4. J1 vuelve a abrir URL de partida.
5. Validar UI y estado vs J2. |
| Resultado Esperado |
J1 recibe snapshot completo vía WS. No hay desincronización. Acciones de J2 aplicadas. Juego continúa sin reinicio. |
| Rúbrica | 5 pts (WebSockets) + 5 pts (Persistencia RF-05) |


### Evaluación y Calificación
- Cumplir con los requerimientos establecidos es el criterio mínimo para aprobar el proyecto. Para obtener una evaluación sobresaliente se valorará adicionalmente la calidad del código, la eficiencia del diseño y la implementación, la cobertura de pruebas, la claridad de la documentación y la capacidad de trabajo en equipo y colaboración demostrada durante el desarrollo del proyecto.
- Se evaluará la calidad, complejidad y presentación del trabajo, así como la oportunidad de entrega en fecha.
- Este práctico tiene carácter obligatorio y deberá aprobarse con un mínimo del 60% (al igual que los parciales) para regularizar la materia.
- La calificación alcanzada por el grupo será la calificación individual de cada uno de sus integrantes.
- Los requerimientos opcionales otorgan puntaje adicional únicamente si los requerimientos obligatorios están cumplidos. No compensan incumplimientos de requerimientos funcionales o no funcionales obligatorios.

#### Funcionalidad

- Reglas del juego implementadas correctamente según RF-01 a RF-07 y el reglamento oficial XY1. **Puntaje: 10**
- Partida completa jugable de inicio a fin (desde crear mazo hasta victoria). **Puntaje: 10**
- Validaciones correctas de movimientos (detección de movimientos inválidos en backend). **Puntaje: 10**
- Condiciones especiales funcionando correctamente (Dormido, Envenenado, Quemado, Confundido, Paralizado), incluyendo incompatibilidades y orden de procesamiento entre turnos. **Puntaje: 5**
- Cálculo de daño correcto (base + debilidad + resistencia + modificadores), según la secuencia definida en RF-01c. **Puntaje: 5**
  **Subtotal: 40**

#### Arquitectura y código

- Separación de responsabilidades clara: Controller / Service / Repository / Engine. **Puntaje: 6**
- Game Engine bien estructurado con componentes independientes y testeables (RuleValidator, DamageCalculator, StatusEffectManager, VictoryConditionChecker, TurnManager). **Puntaje: 6**
- Aplicación correcta de patrones de diseño: State, Strategy, Chain of Responsibility, Observer, Repository y Facade, según RNF-04. **Puntaje: 5**
- Código limpio, legible y con nombres descriptivos. **Puntaje: 4**
- Manejo de errores robusto en todas las capas. **Puntaje: 4**
  **Subtotal: 25**

#### Base de Datos

- Modelo de datos correcto con entidades bien diseñadas y relaciones apropiadas. **Puntaje: 5**
- Queries eficientes con índices y sin problemas de N+1. **Puntaje: 3**
- Integridad de datos con constraints y validaciones en base de datos. **Puntaje: 2**
  **Subtotal: 10**

#### Frontend

- Interfaz funcional y usable: drag & drop, panel de acciones, feedback visual inmediato. **Puntaje: 6**
- Integración con backend: estado sincronizado en tiempo real vía WebSockets. **Puntaje: 5**
- Diseño visual claro y comprensible. **Puntaje: 2**
- Funciona correctamente en desktop y tablet. **Puntaje: 2**
  **Subtotal: 15**

#### Testing

- Tests unitarios del backend con cobertura ≥ 80% global y ≥ 90% en RuleValidator, DamageCalculator y StatusEffectManager. **Puntaje: 5**
- Tests de integración cubriendo los casos principales: partida completa, mulligan, evolución, knockout y victoria. **Puntaje: 3**
- Al menos un test E2E cubriendo el flujo básico: crear mazo, unirse a partida y ejecutar un turno. **Puntaje: 2**
  **Subtotal: 10**

**TOTAL OBLIGATORIO: 100**

#### Opcionales

- Mazo temático 100% funcional incluido como seed data (válido, jugable, basado en set xy1). **Puntaje: 10**
  Animaciones y efectos visuales en el frontend (ataques, evoluciones, knockouts). **Puntaje: 2**
  Sistema de ranking o historial de partidas por jugador. **Puntaje: 1**
  Chat entre jugadores durante la partida. **Puntaje: 2**
  **Subtotal opcionales: +15**

**TOTAL 100 (+ 15 bonus)**