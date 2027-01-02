# Bistro Constitution

## Core Principles

### I. Calidad del código y arquitectura hexagonal

- Cada módulo usa arquitectura hexagonal: `domain`, `application`, `infrastructure` y
  `api`. No se organiza por capas controller → service → repository.
- Las dependencias apuntan hacia el dominio. El dominio NO DEBE depender de Spring, JPA
  ni Kafka (salvo los marcadores de Spring Modulith y jMolecules).
- Los casos de uso son puertos de entrada (`domain.port.in`); la persistencia y la
  mensajería se usan a través de puertos de salida (`domain.port.out`).
- La capa `api` NO DEBE tener lógica de negocio.
- La inyección de dependencias DEBE ser por constructor.
- Los DTOs DEBEN ser records y los de entrada DEBEN validarse con Bean Validation.
- Los errores se devuelven como `ProblemDetail` (RFC 9457) con el starter `errors`, sin
  exponer stack traces ni detalles internos; cada módulo tiene su propio handler.
- Estas reglas DEBEN verificarse con ArchUnit y Taikai (`ArchitectureTest`).

**Razón**: el dominio se prueba sin infraestructura y el transporte o la base de datos
se pueden cambiar sin tocar el negocio.

### II. Monolito modular

- La aplicación es un solo deployable con los módulos `reservations`, `tables` y
  `notifications`, más `shared`, sin lógica de negocio.
- Desde afuera, un módulo solo se usa por su `domain.model` y su `domain.port.in`.
- Cada módulo es dueño de su dominio, sus repositorios y su propio schema en la base.
- NO DEBE haber relaciones JPA ni consultas entre módulos: se referencian por ID.
- Las fronteras DEBEN verificarse en tests que rompen el build (`ModularityTest` de
  Spring Modulith y `ModuleBoundariesTest` de ArchUnit).

**Razón**: una frontera que no se verifica automáticamente se termina perdiendo.

### III. Comunicación entre módulos (evolutiva)

- Las consultas entre módulos usan la interfaz pública, en memoria.
- Los efectos secundarios (como notificar) se comunican con eventos de dominio de
  Spring Modulith, dentro de la aplicación.
- Por ahora NO DEBE desarrollarse nada de Kafka: ni dependencias, ni configuración, ni
  código. Incorporarlo requiere enmendar esta constitución.
- El código de negocio NO DEBE depender del transporte, para que incorporar Kafka más
  adelante no requiera cambios en la lógica.
- Los eventos NO DEBEN perderse si un listener falla: se usa el registro de
  publicaciones de Spring Modulith y los listeners DEBEN ser idempotentes.

**Razón**: primero se aprende a escribir a mano los módulos y sus eventos; Kafka se suma
cuando esa base esté clara.

### IV. TDD obligatorio (NO NEGOCIABLE)

- Todo código de producción nace de un test: escribirlo, verlo fallar, implementar lo
  mínimo para que pase y refactorizar.
- Toda regla de negocio DEBE tener tests unitarios.
- La integración se prueba con Testcontainers (PostgreSQL). NO DEBE usarse
  Neon ni H2 en los tests.
- El primer test de integración con Testcontainers DEBE existir desde el arranque del
  proyecto, antes de la primera funcionalidad.
- Una tarea está terminada solo cuando `mvn verify` pasa.

**Razón**: los tests definen el comportamiento esperado y se ejecutan contra la misma
tecnología que se usa al desplegar.

### V. Persistencia y seguridad de datos

- El esquema cambia solo mediante migraciones Flyway; Hibernate queda en `validate`.
- Las reglas de concurrencia (no reservar dos veces una mesa) DEBEN garantizarse en la
  base de datos, no solo en Java, y probarse con un test de integración.
- NO DEBE haber credenciales en el repositorio, que es público: se usan variables de
  entorno y un `.env.example` sin valores reales.

**Razón**: la base de datos es el único punto que ve todas las operaciones concurrentes.

### VI. Convenciones de código y API

- Identificadores, clases y métodos en inglés.
- Comentarios, logs, mensajes de excepción y textos al cliente en español.
- Endpoints versionados bajo `/api/v1/`.
- Las entidades JPA NO DEBEN exponerse: request y response usan DTOs, mapeados con
  MapStruct.

**Razón**: un código uniforme y un contrato de API independiente del modelo de datos.

## Stack y entornos

- **Stack**: Java 25, Spring Boot 4.2, Spring Modulith, Maven, PostgreSQL.
- **Local**: PostgreSQL en Docker.
- **Deploy**: PostgreSQL en Neon, con SSL; conexión pooled para la aplicación y directa
  para las migraciones. Neon no se usa para desarrollar ni para probar.
- **Deploy de la aplicación**: Render, como web service, a partir de la imagen que CI
  construye y publica en GitHub Container Registry. Render NO compila el código: así el token
  de los starters queda solo en CI.
- **Región**: Render y Neon DEBEN estar en la misma región; hoy Ohio (`ohio` y
  `aws-us-east-2`).
- El plan gratuito de Render es solo para pruebas y demostración. Usarlo con clientes reales
  exige pasar a un plan pago.

## Suite y starters

- El proyecto se genera con `microservice-hexagonal-archetype` de
  `spring-boot-ecosystem-4x`; el esqueleto NO se escribe a mano.
- Lo que un starter de la suite ya resuelve NO DEBE reimplementarse.
- Capacidades: `core`, `errors`, `observability`, `openapi`, `persistence`,
  `modules`, `module-schemas` y `db-neon`. Agregar otra requiere justificarlo en el plan.
- Las versiones las define el BOM de la suite; no se fijan a mano.
- `groupId`: `com.fabiangallardo`; paquete base: `com.fabiangallardo.bistro`. Es un
  proyecto personal. Los starters conservan sus propias coordenadas.
- El `README.md` DEBE explicar cómo obtener los starters (token de GitHub Packages o
  instalación local de la suite).

## Herramientas y piezas del archetype

- Las versiones de Java, Maven y Task se instalan con `mise` desde `.mise.toml`.
- Las tareas del proyecto se ejecutan con `task`; `task verify` es el control completo.
- Módulos, agregados y casos de uso se crean con `task new_module`, `new_aggregate` y
  `new_usecase`.
- Se conservan y usan las piezas generadas: `.platform.json`, `compose.yml`, Testcontainers,
  tests de arquitectura, Spotless, cobertura por capa, CI y archivos de despliegue.
- Cada plan DEBE listar sus starters con las librerías que los acompañan, las piezas que los unen
  y las herramientas y tareas que usa.

## Documentación de diseño

- Cada feature DEBE tener en `specs/<feature>/diagrams/` un `.drawio` y sus PNG con: vista
  general con íconos, arquitectura hexagonal, secuencias, tablas y estados (si los hay).
- Los diagramas se generan desde el plan con el subagente `spec-reviewer` y se actualizan cuando
  cambia el diseño.

## Flujo de trabajo

- Los commits usan el formato `clase-NN-slug`.
- El `README.md` DEBE explicar cómo arrancar el proyecto y correr los tests, y se
  actualiza cuando eso cambia.

## Governance

- **2.2.0**: se define dónde se despliega la aplicación (Render con imagen construida en CI,
  misma región que Neon), que hasta ahora no estaba escrito.

- **2.1.0**: se agregan las herramientas y piezas del archetype y la documentación de diseño.

- **2.0.0**: se quita Kafka de la etapa inicial, para aprender primero a mano.

- Esta constitución prevalece sobre otras prácticas del proyecto.
- Toda enmienda se hace editando este archivo, con su motivo y nueva versión.
- Versionado semántico: MAJOR al quitar o redefinir principios, MINOR al agregar o
  ampliar, PATCH para aclaraciones.
- Cada spec, plan y revisión DEBE verificar que cumple estos principios; cualquier
  excepción se justifica por escrito en el plan.

**Version**: 2.2.0 | **Ratified**: 2026-12-31 | **Last Amended**: 2027-01-01
