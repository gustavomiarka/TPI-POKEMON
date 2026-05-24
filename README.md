# 🎮 Pokémon TCG Digital (Set XY1)

Este proyecto es una plataforma digital multijugador para el juego de cartas **Pokémon TCG**, enfocada en la expansión base **Set XY (XY1 Unlimited)**. Combina un **Game Engine puro y aislado** en el backend con una interfaz interactiva de alta fidelidad en el frontend y soporte para **duelos de entrenamiento contra Bots de Inteligencia Artificial con memoria adaptativa persistente**.

Desarrollado para la materia **Programación III** de la **Tecnicatura Universitaria en Programación (UTN)**.

---

## 🏗️ Arquitectura del Sistema (Clean Architecture)

El sistema sigue los principios de **Clean Architecture**, asegurando que el **Game Engine (núcleo del juego) esté completamente aislado** del transporte (REST, WebSockets), la persistencia (JPA, SQL) y cualquier framework externo.

```mermaid
graph TD
    subgraph Presentation ["Capa de Presentación (Frontend - Angular 21+)"]
        UI[UI Components & Signals]
        WS_Client[WebSocket Client - STOMP]
    end

    subgraph Infrastructure ["Capa de Infraestructura (Spring Boot / DB)"]
        Controller[Game REST Controllers]
        WS_Broker[STOMP Message Broker]
        Repo[JPA Repositories]
        DB[(PostgreSQL / MySQL)]
        Flyway[Flyway Migrations]
    end

    subgraph Application ["Capa de Aplicación (Servicios)"]
        GameService[GameService / Lobby Manager]
        BotService[Bot AI Service - Easy/Medium/Hard]
        MemoryService[Bot Persistent Memory Manager]
    end

    subgraph Domain ["🚨 Game Engine (Núcleo Puro Aislado) 🚨"]
        Facade[GameEngineFacade]
        Rules[RuleValidator]
        Damage[DamageCalculator]
        Status[StatusEffectManager]
        Turn[TurnManager - State Pattern]
        Pipeline[AttackPipeline - CoR Pattern]
        Victory[VictoryConditionChecker]
    end

    UI -->|HTTP Requests| Controller
    UI -->|WebSockets| WS_Broker
    WS_Client -->|STOMP Events| WS_Broker
    Controller --> GameService
    WS_Broker --> GameService
    GameService --> Facade
    BotService --> Facade
    MemoryService --> Repo
    Facade --> Rules
    Facade --> Damage
    Facade --> Status
    Facade --> Turn
    Facade --> Pipeline
    Facade --> Victory
    Repo --> DB
    Flyway --> DB
```

---

## 🛠️ Stack Tecnológico

### Backend
*   **Lenguaje:** Java 21
*   **Framework:** Spring Boot 3.2.5 (Starter Web, Starter WebSocket, Starter Security, Starter Data JPA)
*   **Base de Datos:** H2 (para pruebas en memoria) / PostgreSQL y MySQL (producción)
*   **Migraciones de DB:** Flyway Migrations (esquemas versionados)
*   **Seguridad:** Autenticación JWT y Hasheo de contraseñas con BCrypt
*   **Pruebas unitarias y de integración:** JUnit 5, Mockito
*   **Métricas de Cobertura:** JaCoCo (Umbral $\ge 80\%$ global y $\ge 90\%$ en componentes críticos)

### Frontend
*   **Framework:** Angular 21+ (Componentes Standalone, Signals reactivas, Directivas)
*   **Estilos:** CSS Glassmorphism moderno con micro-animaciones dinámicas de neón
*   **Comunicación:** STOMP WebSocket Client y peticiones REST API
*   **Drag & Drop:** `@angular/cdk/drag-drop` nativo

---

## ⚙️ Componentes Críticos & Patrones de Diseño

El backend implementa los siguientes patrones de diseño recomendados por la cátedra para garantizar la mantenibilidad y modularidad:
1.  **State Pattern (`TurnManager`)**: Controla las transiciones reactivas de las fases del turno (`DRAW`, `MAIN`, `ATTACK`, `BETWEEN_TURNS`) y estados de la partida (`WAITING`, `SETUP`, `ACTIVE`, `FINISHED`).
2.  **Chain of Responsibility (`AttackPipeline`)**: Ejecuta secuencialmente los 7 pasos obligatorios de la resolución del ataque (verificación de energía, chequeo de confusión, selección de objetivo, aplicación de modificadores, debilidades, resistencias y colocación de contadores de daño).
3.  **Strategy Pattern (`AttackEffect` / `TrainerCardEffect`)**: Permite extender el juego con nuevas cartas de entrenador, energías especiales y habilidades de Pokémon sin modificar el motor de reglas existente (OCP).
4.  **Observer Pattern (`WS StatePublisher`)**: Sincroniza en tiempo real de forma reactiva y segura el estado del juego (`GameStateSnapshot`) a ambos jugadores cada vez que se produce una acción legítima auditada por el backend.
5.  **Facade (`GameEngineFacade`)**: Oculta la complejidad interna del motor y provee un único punto de entrada unificado para los controladores y gestores de red.

---

## 🤖 Sistema de Entrenamiento contra Bots con Memoria IA

El sistema incorpora un **Coliseo de Entrenamiento** contra oponentes virtuales con tres niveles de dificultad:
*   **Fácil (`EASY`)**: Realiza movimientos aleatorios válidos y secuenciales.
*   **Medio (`MEDIUM`)**: Táctica puramente defensiva. Prioriza curaciones con Poción, retira al Pokémon Activo a la banca si su HP cae por debajo del $30\%$, y distribuye energías con cautela.
*   **Difícil (`HARD`)**: Táctica agresiva avanzada. Utiliza un motor de simulación heurístico para estimar la utilidad del estado de juego futuro y aplica una distribución estocástica **Softmax** ($T=15.0$) para evitar jugadas predecibles.
*   **Memoria Adaptativa y Aprendizaje EMA**: Al finalizar la partida contra un Bot difícil, un proceso asíncrono (`@Async`) analiza las bitácoras y actualiza un perfil persistente en la tabla `bot_memories` utilizando un **Suavizado Exponencial Móvil (EMA)** con factor $\alpha = 0.25$, ajustando su comportamiento en partidas futuras contra el mismo jugador.

---

## 🚀 Instrucciones de Instalación y Ejecución Local

### Prerrequisitos
*   **Java Development Kit (JDK) 21**
*   **Node.js v20+** y **npm v10+**
*   **Maven 3.9+** (opcional, incluido vía `./mvnw`)

### 1. Clonar el Repositorio
```bash
git clone <URL_REPOSITORIO>
cd PROYECTO-POKEMON
```

### 2. Ejecutar y Probar el Backend (Spring Boot)
El backend utiliza una base de datos integrada H2 con migraciones de datos semilla de Flyway pre-cargadas (incluye el mazo temático oficial de la expansión XY1).

```bash
cd pokemon-tcg-backend
# Ejecutar los tests de JUnit con cobertura JaCoCo
./mvnw clean test

# Levantar el servidor backend (puerto 8080 por defecto)
./mvnw spring-boot:run
```

### 3. Ejecutar el Frontend (Angular 21+)
El cliente de Angular está preconfigurado para redirigir las peticiones y WebSockets al servidor local a través de proxies reactivos.

```bash
cd ../pokemon-tcg-frontend
# Instalar las dependencias
npm install

# Iniciar el servidor de desarrollo
npm start
# O bien: npx ng serve
```

Abre tu navegador en `http://localhost:4200` para iniciar a jugar.

---

## 🧪 Pruebas y Cobertura (JaCoCo)

Para verificar que el motor de reglas funciona con total precisión matemática y determinista, ejecuta:
```bash
cd pokemon-tcg-backend
./mvnw jacoco:report
```
El reporte detallado se generará en `target/site/jacoco/index.html`. Todos los componentes del núcleo (`RuleValidator`, `DamageCalculator`, `StatusEffectManager`) cumplen con el umbral obligatorio de **cobertura $\ge 90\%$**.
