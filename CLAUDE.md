# bistro

Los principios del proyecto están en `.specify/memory/constitution.md`.

## Features nuevas

Ante un pedido de feature nueva o un cambio de alcance, y siempre antes de ejecutar
`/speckit-specify` (ver `docs/adr/ADR-001-revision-de-features.md`):

1. Invocar el subagente `spec-reviewer` con el texto del pedido, completo y sin reescribirlo.
2. Mostrar su veredicto y todas sus preguntas en una sola tanda, y esperar las respuestas.
3. No responder las preguntas por el usuario ni dar por aceptadas las propuestas.
4. Ejecutar `/speckit-specify` con el pedido y las respuestas recién cuando el usuario confirme.

Se puede saltear solo si el usuario lo pide explícitamente. No aplica a consultas, bugs ni
refactors que no cambian el alcance.
