# Implementation Plan: Ciclo de vida de una reserva

**Branch**: `001-reservation-lifecycle` | **Date**: 2027-01-01 | **Spec**: [spec.md](./spec.md)

## Summary

Dos operaciones HTTP: crear una reserva, que se decide en la misma solicitud, y consultar su estado.
Solo se implementa el módulo `reservations`. Las mesas se piden a un puerto, sin módulo `tables`.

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
| II. Monolito modular | Cumple | Cumple: solo `reservations`; las mesas quedan detrás de un puerto propio |
| III. Comunicación | Cumple | Cumple: consulta en memoria, sin eventos ni Kafka |
| IV. TDD | Cumple | Cumple: test en rojo antes de cada pieza |
| V. Persistencia | **Excepción** | **Excepción** (ver Complexity Tracking) |
| VI. Convenciones | Cumple | Cumple |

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
└── shared/

src/main/resources/db/migration/reservations/
```

**Structure Decision**: layout `modules` del archetype. `tables` y `notifications` no se crean en esta
feature. El módulo se crea con `task new_module`.

## Diseño

1. `api` valida el formato de la entrada y llama a `CreateReservationUseCase`.
2. El caso de uso rechaza una fecha no futura o a más de un año según un `Clock` de Argentina.
3. Pide a su puerto `TableCatalog` las mesas con capacidad suficiente. Por ahora el adaptador
   (`infrastructure/tables`) no devuelve ninguna; los tests lo reemplazan con mesas de prueba.
4. Consulta en su propio repositorio qué mesas ya tienen una reserva `CONFIRMED`, sin importar la
   fecha y hora.
5. Las candidatas vienen ordenadas por capacidad; el dominio toma la primera libre: confirma con esa mesa o rechaza.
6. Actualiza la reserva a su estado final y responde.

Antes del paso 3, la reserva se guarda como `PENDING` en una transacción propia. La decisión y la
actualización van en una segunda transacción.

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
| `TableCatalog` | punto de unión con la futura feature de mesas |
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
4. Módulo `reservations`: crear y consultar, cada pieza con su test en rojo primero.

## Cuidados a cubrir con tests

- El 404 y la fecha pasada no deben terminar en 500: el handler del módulo tiene prioridad sobre el
  del starter.
- La hora guardada se comprueba leyendo la columna, porque el GET no la devuelve.
- Un `reservationTime` con zona (`Z` u offset) o un año fuera de rango no debe dar 500.
- Si el código generado ya existe, se genera otro. Alfabeto: `ABCDEFGHJKMNPQRSTUVWXYZ23456789`.
- `partySize` es `Integer` obligatorio y `4.5` no se trunca.
- Los mensajes de validación salen en español sin depender del idioma de la máquina.
- Los logs no incluyen nombre ni email.
- Las mesas de prueba salen de un `TableCatalog` de test; los tests limpian las reservas entre sí.
- Mapeo dominio ↔ entidad con MapStruct.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| Principio V: la regla de no duplicar mesa no se garantiza en la base | El usuario dejó la concurrencia fuera de esta feature | Garantizarlo en la base implica tratar la concurrencia, que está fuera de alcance |
