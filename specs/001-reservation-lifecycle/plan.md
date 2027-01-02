# Implementation Plan: Ciclo de vida de una reserva

**Branch**: `001-reservation-lifecycle` | **Date**: 2027-01-01 | **Spec**: [spec.md](./spec.md)

## Summary

Dos operaciones HTTP: crear una reserva, que se decide en la misma solicitud, y consultar su estado.
`reservations` decide; `tables` aporta las mesas candidatas y las bloquea mientras se decide.

## Technical Context

**Language/Version**: Java 25

**Primary Dependencies**: Spring Boot 4.2, Spring Modulith 2.2, suite `spring-boot-ecosystem-4x`
release 2.29.0 (`core`, `errors`, `observability`, `openapi`, `persistence`, `modules`,
`module-schemas`, `db-neon`)

**Storage**: PostgreSQL (Docker en local y tests; Neon en deploy), Flyway, un schema por módulo

**Testing**: JUnit, Testcontainers, ArchUnit, Taikai, Spring Modulith

**Target Platform**: servicio HTTP en JVM

**Project Type**: web-service, monolito modular

**Performance Goals**: no se definen en esta etapa

**Constraints**: sin autenticación, sin Kafka, sin métricas de negocio

**Scale/Scope**: un restaurante; 2 endpoints

## Constitution Check

| Principio | Antes del diseño | Después del diseño |
|---|---|---|
| I. Hexagonal | Cumple | Cumple |
| II. Monolito modular | Cumple | Cumple: `reservations` usa `tables` solo por `domain.port.in` |
| III. Comunicación | Cumple | Cumple: consulta en memoria, sin eventos ni Kafka |
| IV. TDD | Cumple | Cumple: test en rojo antes de cada pieza |
| V. Persistencia | Cumple | Cumple: bloqueo de fila, índice único parcial y test de concurrencia |
| VI. Convenciones | Cumple | Cumple |

Excepción al principio I: `tables` no tiene capa `api` porque no expone endpoints.

## Project Structure

```text
specs/001-reservation-lifecycle/
├── plan.md, research.md, data-model.md, quickstart.md
└── contracts/reservations-api.md

src/main/java/com/fabiangallardo/bistro/
├── reservations/
│   ├── domain/{model, exception, port/in, port/out}
│   ├── application/usecase
│   ├── infrastructure/{persistence, tables, config}
│   └── api/{rest, request, response}
├── tables/
│   ├── domain/{model, port/in, port/out}
│   ├── application/usecase
│   └── infrastructure/persistence
└── shared/

src/main/resources/db/migration/{reservations, tables}/
src/main/resources/db/seed/          # solo perfil local
```

**Structure Decision**: layout `modules` del archetype. `notifications` no se crea en esta feature.
Los módulos se crean con `task new_module`. `tables` no tiene capa `api`.

## Diseño

1. `api` valida el formato de la entrada y llama a `CreateReservationUseCase`.
2. El caso de uso rechaza una fecha no futura o a más de un año según un `Clock` de Argentina.
3. **Transacción 1**: guarda la reserva como `PENDING` y confirma.
4. **Transacción 2**:
   1. Pide a `TableCatalog` las candidatas, ordenadas por capacidad e identificador.
   2. Por cada una: la bloquea y **después** consulta si ya tiene una reserva `CONFIRMED`.
   3. Con la primera libre confirma; si no queda ninguna, rechaza.
5. Responde con el código y el estado.

### Bloqueo

- `tables` expone `FindCandidateTablesUseCase` y `LockTableUseCase`, sin anotaciones de Spring en el
  dominio. El repositorio usa `@Lock(PESSIMISTIC_WRITE)`.
- La implementación del bloqueo exige una transacción abierta (`Propagation.MANDATORY`).
- El método que orquesta no es transaccional; la transacción 2 se abre con `TransactionTemplate`.
- Aislamiento `READ COMMITTED`. Todas las solicitudes bloquean en el mismo orden, sin deadlocks.
- Respaldo: índice único parcial sobre `assigned_table_id` para reservas `CONFIRMED`. Habrá que
  reemplazarlo cuando existan franjas.
- La espera del bloqueo vence a los 5 segundos (`lock_timeout`).
- Si la transacción 2 falla o vence la espera, responde 500 y la reserva queda `PENDING`.
- `TableCatalog` trabaja con `TableCandidate` (id y capacidad), modelo propio de `reservations`, y
  ofrece dos operaciones: buscar candidatas y bloquear una.
- Los datos de ejemplo van en `db/seed/`, en un script repetible e idempotente sobre
  `tables.dining_table`, que solo se carga con el perfil `local`.

## Suite: starters y piezas

### Dependencias

| Artefacto | Capacidad | Para qué | Librerías que acompañan |
|---|---|---|---|
| `platform-parent` (parent) | base | Java 25, Spotless, NullAway, cobertura | — |
| `platform-bom` (import) | base | versiones de los starters | — |
| `core-spring-boot-starter` | `core` | correlation id, apagado ordenado | — |
| `error-handling-spring-boot-starter` | `errors` | `ProblemDetail` | — |
| `observability-spring-boot-starter` | `observability` | logs, trazas, probes | `spring-boot-starter-opentelemetry` |
| `openapi-spring-boot-starter` | `openapi` | Swagger UI y contrato | `springdoc-openapi-starter-webmvc-ui` |
| `persistence-spring-boot-starter` | `persistence` | JPA, auditoría, Flyway | `data-jpa`, `flyway`, `flyway-database-postgresql`, `postgresql` |
| `testing-spring-boot-starter` (test) | base | `HexagonalRules`, `PlatformTaikai` | — |
| Spring Modulith y jMolecules | `modules` | fronteras entre módulos | — |

`module-schemas` y `db-neon` son opciones del archetype, no agregan un starter propio de la suite.
No se usan `kafka`, `outbox`, `security` ni `redis`.

### Generación

```powershell
mvn -B archetype:generate "-DarchetypeGroupId=com.nacionservicios.emv" `
  "-DarchetypeArtifactId=microservice-hexagonal-archetype" "-DarchetypeVersion=2.29.0" `
  "-DgroupId=com.fabiangallardo" "-DartifactId=bistro" "-Dpackage=com.fabiangallardo.bistro" `
  "-Dversion=0.1.0-SNAPSHOT" "-DincludeSample=false" "-DimageName=gallardofabian/bistro" `
  "-Dcapabilities=core,errors,observability,openapi,persistence,modules,module-schemas,db-neon" `
  "-DinteractiveMode=false"
```

### Piezas que unen todo

| Pieza | Qué une |
|---|---|
| `.platform.json` | versión de la suite y capacidades elegidas |
| `pom.xml` | parent, BOM y starters |
| `application.yml` | propiedades `app.infra.*` y perfiles `local` / `production` |
| `compose.yml` | PostgreSQL y pila de observabilidad en local |
| `TestcontainersConfig`, `TestApplication` | la misma base en tests y en `task run_tc` |
| `ArchitectureTest` y tests de módulos | reglas hexagonales y fronteras |
| `db/migration/<módulo>/` | un schema por módulo |
| `TableCatalog` | `reservations` con los puertos de entrada de `tables` |
| `db/seed/` | mesas de ejemplo en el perfil local |
| `render.yaml`, `Dockerfile`, `deployment/`, `.github/` | imagen, despliegue y CI |

### Herramientas

| Herramienta | Uso |
|---|---|
| `mise` | `mise install` instala Java, Maven y Task según `.mise.toml` |
| `task` | `setup`, `up`, `down`, `run`, `run_tc`, `test`, `verify`, `format`, `arch_check` |
| `task` (andamiaje) | `new_module`, `new_aggregate`, `new_usecase`: el esqueleto no se escribe a mano |
| `task` (entrega) | `neon_env`, `build_image`, `push_image` |
| `task arch_review` | revisión de diseño con agente; opcional, consume tokens |

Cobertura mínima que exige el build: `domain` 90 %, `application` 80 %, `api` 70 %,
`infrastructure` 60 %.

## Despliegue

- La aplicación va en Render (`ohio`) y la base en Neon (`aws-us-east-2`), en la misma región.
- CI publica la imagen en `ghcr.io/gallardofabianalejandro/bistro` al subir la rama `release`; Render la
  descarga y no compila. Pasos en el `README.md`.
- `task push_image`, `skaffold.yaml` y `deployment/` vienen del archetype y no forman parte de este camino.

## Diagramas

[reservas.drawio](./diagrams/reservas.drawio): vista general, hexagonal, secuencias, tablas y
estados.

## Orden de implementación

1. Generar el proyecto con el archetype 2.29.0 (`includeSample=false`, capacidades de la
   constitución) en una carpeta temporal y pasarlo a la raíz del repo, combinando `CLAUDE.md`,
   `.gitignore`, `.gitattributes`, `.claude/` y `docs/` sin pisar lo existente. Los commits siguen
   la constitución (`clase-NN-slug`), no la convención del `CLAUDE.md` generado.
2. Test de integración con Testcontainers en verde, junto con `ArchitectureTest`,
   `ModularityTest`, `ModuleBoundariesTest` y `ModuleSchemasTest`.
3. `README.md` (obtener los starters, arrancar, testear) y `.env.example`.
4. Módulo `tables`: modelo, migración, consulta de candidatas y bloqueo, exponiendo `domain.model`
   y `domain.port.in`.
5. Módulo `reservations`: crear y consultar, cada pieza con su test en rojo primero.
6. Test de concurrencia y datos de ejemplo del perfil local.

## Cuidados a cubrir con tests

- El 404 y la fecha pasada no deben terminar en 500: el handler del módulo tiene prioridad sobre el
  del starter.
- La hora guardada se comprueba leyendo la columna, porque el GET no la devuelve.
- Un `reservationTime` con zona (`Z` u offset) o un año fuera de rango no debe dar 500.
- Si el código generado ya existe, se genera otro. Alfabeto: `ABCDEFGHJKMNPQRSTUVWXYZ23456789`.
- `partySize` es `Integer` obligatorio y `4.5` no se trunca.
- Los mensajes de validación salen en español sin depender del idioma de la máquina.
- Los logs no incluyen nombre ni email.
- Los tests de integración crean sus mesas por SQL y limpian las tablas entre sí; los unitarios usan
  un `TableCatalog` de prueba.
- Dos solicitudes simultáneas por la última mesa dan una `CONFIRMED` y una `REJECTED`.
- El bloqueo sin transacción abierta falla en vez de liberarse en silencio.
- Mapeo dominio ↔ entidad con MapStruct.
