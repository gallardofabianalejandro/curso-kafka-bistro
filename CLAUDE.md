# bistro

Los principios del proyecto están en `.specify/memory/constitution.md`.

## Features nuevas

Ante un pedido de feature nueva o un cambio de alcance, y siempre antes de ejecutar
`/speckit-specify` (ver `docs/adr/ADR-001-revision-de-features.md`):

1. Invocar el subagente `spec-reviewer` con el texto del pedido, completo y sin reescribirlo.
2. Mostrar su veredicto y todas sus preguntas en una sola tanda, y esperar las respuestas.
3. No responder las preguntas por el usuario ni dar por aceptadas las propuestas.
4. Ejecutar `/speckit-specify` con el pedido y las respuestas recién cuando el usuario confirme.

## Después del plan

Terminado `/speckit-plan`, invocar `spec-reviewer` en modo documentación para generar o actualizar
los diagramas, y en modo revisión para validar el plan.

Ante cualquier cambio en una spec, un plan o el diseño, actualizar en el mismo cambio los diagramas
afectados (`generate.py`, `.drawio` y PNG).

Se puede saltear solo si el usuario lo pide explícitamente. No aplica a consultas, bugs ni
refactors que no cambian el alcance.

## Servicio

Servicio generado con `microservice-hexagonal-archetype` (Spring Boot 4.2 / Java 25). Capacidades: `core,errors,observability,openapi,persistence,modules,module-schemas,db-neon` (ver `.platform.json`).

## Comandos
- `task test` formatea y corre todo - `task run` levanta con perfil `local` + `compose.yml`
- `task format` Spotless - `task build_image` / `task push_image` (`IMAGE_NAME` configurable)

## Reglas (las hace cumplir `ArchitectureTest`)
- Hexagonal: `domain` no depende de `application`/`infrastructure`/`api` ni de Spring, Lombok o JPA; `application` solo de `domain`.
- Constructor injection (nunca `@Autowired` en campos), DTOs como records, `@ConfigurationProperties` con record (no `@Value`).
- Sin `System.out.println` (SLF4J), sin excepciones genericas, sin `Thread.sleep` en tests (Awaitility).
- Clientes HTTP salientes: interfaz `@HttpExchange` sobre el `RestClient` del starter `httpclient`; **`RestTemplate` prohibido** (ADR-006).
- Versiones de starters siempre desde `platform-bom`, nunca a mano.
- TDD: test rojo primero para todo codigo de produccion nuevo.
- Commits: `clase-NN-slug` (constitución), no Conventional Commits.

## Modulos
- Cada subpaquete del base es un modulo de negocio con sus capas; `shared` es transversal y sin logica de negocio.
- Un modulo no usa clases internas de otro ni lee sus tablas; agregados referenciados por ID; eventos entre modulos.
- CRUD simple: `task new_entity -- Curso titulo:String --module=cursos`. Con reglas: `new_module`, `new_aggregate`,
  `new_usecase`, `new_event`. Generar el esqueleto siempre con la task, nunca a mano.

## Criterio detras de las reglas
Skill `.claude/skills/spring-boot-hexagonal`: estrategia de testing, donde va cada clase y reglas de persistencia.
