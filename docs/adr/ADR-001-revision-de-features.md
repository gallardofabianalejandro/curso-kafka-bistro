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
