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
| assigned_table_id | uuid | obligatorio si `CONFIRMED`, nulo si `PENDING` o `REJECTED` (check) |

Índice de consulta por `(status, assigned_table_id)`. Sin clave foránea a mesas.

## Mesas

No hay tabla de mesas en esta feature. `TableCatalog` devuelve identificador y capacidad;
`assigned_table_id` guarda ese identificador.

## Transiciones

`PENDING → CONFIRMED` (requiere mesa) | `PENDING → REJECTED`. Los finales no cambian.

Toda reserva se guarda primero en `PENDING` y en la misma solicitud pasa a su estado final. Solo queda
una fila en `PENDING` si la decisión falla a mitad de camino.
