# Tasks: Ciclo de vida de una reserva

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[data-model.md](./data-model.md), [contracts/](./contracts/reservations-api.md),
[quickstart.md](./quickstart.md)

**Tests**: obligatorios (TDD, principio IV). Cada test se escribe y se ve fallar antes de su código.

**Formato**: `[P]` se puede hacer en paralelo; `[US1]`, `[US2]` indican la historia.

**Commits**: al cerrar cada fase, con formato `clase-NN-slug`. Sin Kafka.

## Fase 1: Setup

Generar el esqueleto con la suite y dejarlo en la raíz del repo.

- [X] T001 Verificar requisitos (`mise install` de Java, Maven y Task; Docker en ejecución; release 2.29.0 en `~/.m2`) y dejar versiones en `.mise.toml`
- [X] T002 Generar el proyecto con el comando de `specs/001-reservation-lifecycle/plan.md` (sección Generación) en una carpeta temporal fuera del repo, y comprobar que `pom.xml` usa la suite 2.29.0
- [X] T003 Pasar lo generado a la raíz del repo combinando `CLAUDE.md`, `.gitignore`, `.gitattributes`, `.claude/`, `docs/` y `tools/` sin pisar lo existente; mantener los commits `clase-NN-slug` en `CLAUDE.md`
- [X] T004 Crear `.env.example` sin valores reales y verificar que `.env` está ignorado en `.gitignore`
- [X] T005 Documentar en `README.md` cómo obtener los starters, arrancar y correr los tests

## Fase 2: Base y módulo tables

**Bloquea las dos historias.** Termina con la base en verde y `tables` listo para consultar y bloquear.

- [X] T006 Ejecutar `task verify` con `ApplicationContextTest` (Testcontainers), `ArchitectureTest`, `ModularityTest` y `ModuleSchemasTest` en `src/test/java/com/fabiangallardo/bistro/`; dejarlos en verde antes de escribir funcionalidad. `ModuleBoundariesTest` exige un módulo con clases: queda en verde al cerrar la fase
- [X] T007 Crear los módulos con `task new_module -- tables` y `task new_module -- reservations` en `src/main/java/com/fabiangallardo/bistro/`
- [X] T008 [P] Test en rojo: consulta de candidatas (capacidad suficiente, orden por capacidad e id) en `src/test/java/com/fabiangallardo/bistro/tables/application/usecase/FindCandidateTablesTest.java`
- [X] T009 [P] Test de integración en rojo: restricciones, orden, `FOR UPDATE`, fallo del bloqueo sin transacción y vencimiento a los 5 s en `src/test/java/com/fabiangallardo/bistro/tables/infrastructure/persistence/DiningTableRepositoryIntegrationTest.java`
- [X] T010 Migración del schema `tables` en `src/main/resources/db/migration/tables/` (siguiente versión libre) con los campos de data-model.md: `DiningTable.id`, `DiningTable.table_number`, `DiningTable.capacity`
- [X] T011 Crear el record `DiningTable` en `src/main/java/com/fabiangallardo/bistro/tables/domain/model/` y los puertos `FindCandidateTablesUseCase`, `LockTableUseCase` (`domain/port/in`) y `DiningTableRepository` (`domain/port/out`), sin Spring ni JPA, exponiendo `domain.model` y `domain.port.in` como named interfaces
- [X] T012 Implementar los casos de uso en `src/main/java/com/fabiangallardo/bistro/tables/application/usecase/`; el bloqueo con `@Transactional(propagation = MANDATORY)`
- [X] T013 Entidad, repositorio con `@Lock(PESSIMISTIC_WRITE)`, mapper MapStruct y adaptador en `src/main/java/com/fabiangallardo/bistro/tables/infrastructure/persistence/` (`DiningTable.id`, `DiningTable.table_number`, `DiningTable.capacity` de data-model.md), con `lock_timeout` de 5 s en la transacción

## Fase 3: Historia 1 - Pedir una reserva (P1, MVP)

**Objetivo**: `POST /api/v1/reservations` decide y responde `CONFIRMED` o `REJECTED`.

**Prueba independiente**: con mesas creadas por SQL, enviar solicitudes y verificar respuesta y filas.

- [ ] T014 [P] [US1] Test en rojo del dominio (transiciones, mesa obligatoria si `CONFIRMED`, límites) en `src/test/java/com/fabiangallardo/bistro/reservations/domain/model/ReservationTest.java`
- [ ] T015 [P] [US1] Test en rojo del caso de uso con puertos de prueba (fecha según `Clock`, guarda `PENDING`, bloquea antes de consultar, primera mesa libre, rechazo, fallo deja `PENDING`) en `src/test/java/com/fabiangallardo/bistro/reservations/application/usecase/CreateReservationTest.java`
- [ ] T016 [P] [US1] Test en rojo de contrato (201 y `Location`, 422 con sus `errorCode`, 400, mensajes en español, `4.5` no se trunca, fecha con zona, año fuera de rango, y 500 sin código cuando falla la decisión) según `contracts/reservations-api.md` en `src/test/java/com/fabiangallardo/bistro/reservations/api/rest/ReservationControllerTest.java`
- [ ] T017 [P] [US1] Test de integración en rojo con Testcontainers: escenarios 1 a 4 y 6 a 9 de `quickstart.md`, hora guardada sin corrimiento y logs sin nombre ni email, en `src/test/java/com/fabiangallardo/bistro/reservations/ReservationCreationIntegrationTest.java`
- [ ] T018 [US1] Crear `Reservation`, `ReservationStatus`, `TableCandidate` y excepciones en `src/main/java/com/fabiangallardo/bistro/reservations/domain/`, según data-model.md: `Reservation.id`, `Reservation.reservation_code`, `Reservation.customer_name`, `Reservation.customer_email`, `Reservation.reservation_time`, `Reservation.party_size`, `Reservation.status`, `Reservation.assigned_table_id`
- [ ] T019 [US1] Definir `CreateReservationUseCase` (`domain/port/in`), `ReservationRepository` y `TableCatalog` (`domain/port/out`) en `src/main/java/com/fabiangallardo/bistro/reservations/domain/port/`
- [ ] T020 [US1] Migración del schema `reservations` en `src/main/resources/db/migration/reservations/` con checks e índice único parcial: `Reservation.id`, `Reservation.reservation_code`, `Reservation.customer_name`, `Reservation.customer_email`, `Reservation.reservation_time`, `Reservation.party_size`, `Reservation.status`, `Reservation.assigned_table_id` de data-model.md
- [ ] T021 [US1] Entidad, repositorio, mapper MapStruct y adaptador en `src/main/java/com/fabiangallardo/bistro/reservations/infrastructure/persistence/`
- [ ] T022 [US1] Adaptador de `TableCatalog` hacia los puertos de entrada de `tables` en `src/main/java/com/fabiangallardo/bistro/reservations/infrastructure/tables/`
- [ ] T023 [US1] Generador de `Reservation.reservation_code` (data-model.md), con reintento si ya existe, y `Clock` de Argentina en `src/main/java/com/fabiangallardo/bistro/reservations/infrastructure/config/`, con sus tests en rojo primero en `src/test/java/com/fabiangallardo/bistro/reservations/`
- [ ] T024 [US1] Implementar `CreateReservation` en `src/main/java/com/fabiangallardo/bistro/reservations/application/usecase/` con las dos transacciones (`TransactionTemplate`, `READ COMMITTED`)
- [ ] T025 [US1] `ReservationController`, DTOs record con Bean Validation y `ReservationExceptionHandler` en `src/main/java/com/fabiangallardo/bistro/reservations/api/` (`Reservation.customer_name`, `Reservation.customer_email`, `Reservation.reservation_time`, `Reservation.party_size` de data-model.md)
- [ ] T026 [US1] Test de concurrencia: dos solicitudes simultáneas por la única mesa dan una `CONFIRMED` y una `REJECTED`, en `src/test/java/com/fabiangallardo/bistro/reservations/ReservationConcurrencyIntegrationTest.java`; verlo fallar sin el bloqueo y el índice, y pasar con ellos

## Fase 4: Historia 2 - Consultar el estado (P2)

**Objetivo**: `GET /api/v1/reservations/{reservationCode}`.

**Prueba independiente**: con una reserva insertada, consultarla por código.

- [ ] T027 [P] [US2] Test en rojo del caso de uso (existe, no existe, minúsculas) en `src/test/java/com/fabiangallardo/bistro/reservations/application/usecase/GetReservationTest.java`
- [ ] T028 [P] [US2] Test en rojo de contrato e integración (200 solo con código y estado; 404 `RESERVATION_NOT_FOUND`) en `src/test/java/com/fabiangallardo/bistro/reservations/ReservationQueryIntegrationTest.java`
- [ ] T029 [US2] Implementar `GetReservationUseCase` y la búsqueda por `Reservation.reservation_code` (data-model.md) en `src/main/java/com/fabiangallardo/bistro/reservations/`
- [ ] T030 [US2] Agregar el GET a `src/main/java/com/fabiangallardo/bistro/reservations/api/rest/ReservationController.java` y el 404 a `ReservationExceptionHandler.java`

## Fase 5: Cierre

Lo transversal, con las dos historias completas.

- [ ] T031 Datos de ejemplo (dos mesas de 2, dos de 4 y una de 6) en `src/main/resources/db/seed/R__seed_dining_table.sql`, idempotente, con test que compruebe que solo carga con el perfil `local`
- [ ] T032 Actualizar `README.md` con la prueba manual y `http/` con las dos operaciones
- [ ] T033 Correr `specs/001-reservation-lifecycle/quickstart.md` completo y `task verify` en verde, con cobertura por capa
- [ ] T034 Actualizar los diagramas en `specs/001-reservation-lifecycle/diagrams/` si el diseño cambió, y validar con `spec-reviewer`

## Dependencias

- Fase 1 → Fase 2 → US1 → US2 → Cierre.
- Los tests de integración terminan en `IntegrationTest`, como los del archetype; confirmar que
  `Tests run` es mayor que cero.
- US2 usa el modelo y el repositorio creados en US1.
- Dentro de cada fase: tests en rojo, dominio, persistencia, aplicación y API.

## Paralelismo

- Fase 2: los dos tests de `tables`.
- US1: los cuatro tests en rojo (archivos distintos).
- US2: sus dos tests.

## Estrategia

MVP: fases 1 a 3. Validar US1 antes de seguir con US2.
