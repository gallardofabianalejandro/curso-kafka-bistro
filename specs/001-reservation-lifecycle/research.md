# Research

## Versión de la suite
- **Decision**: release 2.29.0.
- **Rationale**: versión publicada y reproducible; está instalada en el repositorio Maven local.
- **Alternatives**: `2.0.0-SNAPSHOT`, que figura en el catálogo pero cambia sin aviso.

## Errores
- **Decision**: `GlobalExceptionHandler` del starter para validación; un handler propio de
  `reservations` solo para sus excepciones (reserva inexistente, fecha pasada).
- **Rationale**: no reimplementar lo que el starter resuelve.
- **Alternatives**: handler propio que fuerce 400 en validaciones.

## Fecha y hora
- **Decision**: `LocalDateTime` en la API y el dominio, columna `timestamp` sin zona, y un `Clock`
  en `America/Argentina/Buenos_Aires` para saber si es pasada.
- **Rationale**: un solo restaurante, una sola zona; el `Clock` permite tests deterministas.
- **Alternatives**: `Instant` con zona. La fecha pasada no se valida con `@Future`, que usa la zona
  de la JVM.
- **A verificar con test**: el archetype fija `hibernate.jdbc.time_zone: UTC`; el valor guardado y
  leído debe ser el pedido.

## Consulta de mesas
- **Decision**: módulo `tables` sin `api`; `reservations` lo usa desde `TableCatalog` por sus puertos
  de entrada. Nombres `DiningTable` y `dining_table`; id `Long`, como en el curso.
- **Rationale**: `table` es palabra reservada y choca con `jakarta.persistence.Table`.
- **Alternatives**: join entre schemas (prohibido por el principio II).

## Concurrencia
- **Decision**: bloqueo pesimista de la mesa dentro de la transacción que decide, más un índice único
  parcial como respaldo.
- **Rationale**: es el enfoque del curso; el índice garantiza la regla aunque algún código no bloquee.
- **Alternatives**: bloquear las reservas (no existe fila que bloquear), versión optimista.

## Precisión y límites
- **Decision**: minutos; con segundos se rechaza. El código se normaliza a mayúsculas al consultar.
- **Rationale**: fija el formato desde ahora, para cuando existan franjas.

## Ocupación de mesas
- **Decision**: una mesa con reserva `CONFIRMED` queda tomada, sin franjas por ahora.
- **Alternatives**: ocupación por fecha y hora exacta, o por duración.

## Código de reserva
- **Decision**: 8 caracteres aleatorios (`SecureRandom`), sin caracteres confundibles, con
  restricción única en la base.
- **Rationale**: público y sin autenticación, no debe ser adivinable por secuencia.
- **Alternatives**: UUID (largo para dictar), secuencial (adivinable).

## Estado PENDING
- **Decision**: se persiste antes de decidir, en una transacción propia, y luego se actualiza.
- **Rationale**: el usuario quiere que quede registrada toda solicitud recibida.
- **Alternatives**: guardar solo el estado final; o ambas escrituras en una transacción, donde
  `PENDING` nunca llegaría a verse.
