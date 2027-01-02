# ADR-001: revisar cada feature antes de especificarla

- Estado: aceptada (2027-01-01)

## Contexto

Los pedidos de feature llegan con huecos (reglas de dominio, actor, límites, requisitos no
funcionales). Si se descubren de a uno, la definición lleva muchas idas y vueltas, y
`/speckit-specify` puede completar lo que falta con supuestos.

## Decisión

Antes de `/speckit-specify`, el subagente `spec-reviewer` revisa el pedido y devuelve todas las
preguntas juntas. La activación se indica en el `CLAUDE.md` del proyecto.

## Alternativas descartadas

- Invocarlo a mano: es fácil olvidarse.
- Solo `/speckit-clarify`: actúa sobre la spec ya escrita.
- Hook `before_specify` de Spec Kit: requiere un comando adicional que envuelva al subagente. Se
  puede sumar si la regla del `CLAUDE.md` no alcanza.

## Consecuencias

- Una interacción más antes de cada spec, con definiciones más completas.
- La activación es una instrucción que sigue el asistente, no una garantía técnica.
- El usuario puede saltear la revisión pidiéndolo.

## Ampliación (2027-01-01): documentación complementaria

El mismo subagente es responsable de la documentación de diseño de cada feature: diagramas draw.io
(vista general con íconos, hexagonal, secuencias, tablas y estados) generados después del plan, y
de validar que el plan declare starters, piezas de unión y herramientas.

- Deja de ser de solo lectura: suma `Write`, `Edit` y `Bash`. La restricción de escribir solo en
  `specs/<feature>/diagrams/` es una instrucción, no un límite técnico.
- Los diagramas se generan con `tools/diagrams/drawio_kit.py`, para que se vean igual y se puedan
  regenerar. Exportar a PNG requiere draw.io Desktop.
- Alternativa descartada: un segundo subagente solo para documentar.
