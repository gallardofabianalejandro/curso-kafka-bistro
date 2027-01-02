# Data Model

## reservations.reservation

| Campo | Tipo | Regla |
|---|---|---|
| id | uuid | clave primaria |
| reservation_code | varchar(8) | obligatorio, único |
| customer_name | varchar(100) | obligatorio, no vacío |
| customer_email | varchar(254) | obligatorio, formato email |
| reservation_time | timestamp | obligatorio, precisión de minutos, futura y a no más de un año al crear |
| party_size | integer | obligatorio, >= 1 |
| status | varchar(10) | obligatorio: `PENDING`, `CONFIRMED` o `REJECTED` (check) |
| assigned_table_id | bigint | obligatorio si `CONFIRMED`, nulo si `PENDING` o `REJECTED` (check) |

Índice único parcial sobre `assigned_table_id` donde `status = 'CONFIRMED'`. Sin clave foránea
entre schemas.

## tables.dining_table

| Campo | Tipo | Regla |
|---|---|---|
| id | bigint identity | clave primaria |
| table_number | varchar(10) | obligatorio, único |
| capacity | integer | obligatorio, >= 1 (check) |

En el dominio es `DiningTable`. La entidad JPA vive en `infrastructure.persistence`.

## Tabla de la plataforma

`public.event_publication` la crea el archetype para el registro de eventos de Spring Modulith
(`V3__create_event_publication.sql`). Esta feature no publica eventos.

## Transiciones

`PENDING → CONFIRMED` (requiere mesa) | `PENDING → REJECTED`. Los finales no cambian.

Toda reserva se guarda primero en `PENDING` y en la misma solicitud pasa a su estado final. Solo queda
una fila en `PENDING` si la decisión falla a mitad de camino.
