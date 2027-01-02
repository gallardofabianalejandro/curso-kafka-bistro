# Feature Specification: Ciclo de vida de una reserva

**Feature Branch**: `001-reservation-lifecycle`

**Created**: 2027-01-01

**Status**: Draft

**Input**: User description: "Ciclo de vida de una reserva en bistro: el cliente solicita una mesa para
una franja horaria; el sistema la confirma o la rechaza en el momento; el cliente puede consultar
el estado con el código de reserva."

## Contexto

bistro es el sistema de reservas de un único restaurante. No tiene interfaz gráfica: se usa y se
prueba por HTTP. No hay autenticación: cualquier cliente puede pedir una reserva con sus datos.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Pedir una reserva (Priority: P1)

Como cliente, envío mi nombre, email, fecha y hora y cantidad de comensales, y recibo en el momento
un código de reserva y si quedó confirmada o rechazada.

**Why this priority**: es el valor central del sistema.

**Independent Test**: con mesas de prueba disponibles, enviar solicitudes y verificar el código y el
estado devueltos.

**Acceptance Scenarios**:

1. **Given** una mesa libre con capacidad suficiente, **When** el cliente pide una
   reserva, **Then** recibe un código y estado `CONFIRMED`, y la reserva queda con mesa asignada.
2. **Given** que ninguna mesa tiene capacidad suficiente, **When** el cliente pide una reserva,
   **Then** recibe una respuesta exitosa con código y estado `REJECTED`, sin mesa asignada.
3. **Given** que las mesas con capacidad suficiente ya tienen una reserva confirmada, **When** otro
   cliente pide una reserva para cualquier fecha y hora, **Then** recibe estado `REJECTED`.
4. **Given** una sola mesa ya asignada, **When** se pide una reserva para otra fecha u hora,
   **Then** recibe estado `REJECTED`.
5. **Given** una solicitud con datos inválidos, **When** se envía, **Then** recibe un error de
   validación y no se crea ninguna reserva.
6. **Given** una sola mesa libre, **When** llegan dos solicitudes al mismo tiempo, **Then** una queda
   `CONFIRMED` y la otra `REJECTED`.

---

### User Story 2 - Consultar el estado (Priority: P2)

Como cliente, consulto el estado de mi reserva con el código que recibí.

**Why this priority**: permite verificar el resultado más tarde; depende de que existan reservas.

**Independent Test**: con una reserva ya registrada, consultarla por su código.

**Acceptance Scenarios**:

1. **Given** una reserva confirmada o rechazada, **When** el cliente consulta por su código,
   **Then** recibe su estado actual.
2. **Given** un código que no existe, **When** el cliente lo consulta, **Then** recibe un error de
   "reserva no encontrada".

### Edge Cases

- Falta un campo obligatorio o el email no tiene un formato válido: error de validación.
- Cantidad de comensales menor que 1: error de validación.
- Fecha y hora que no sea posterior a la actual (hora de Argentina) o supere un año: error de
  validación.
- Fecha y hora con segundos o fracciones: error de validación.
- Nombre vacío o de más de 100 caracteres, o email de más de 254: error de validación.
- La misma solicitud enviada dos veces crea dos reservas.
- El código se puede consultar en mayúsculas o minúsculas.
- Grupo más grande que cualquier mesa: `REJECTED`, no error.
- No hay ninguna mesa definida: toda solicitud válida queda `REJECTED`.
- Dos solicitudes simultáneas por la última mesa: solo una la obtiene.
- La decisión falla por un error del sistema: la reserva queda registrada como `PENDING` y no ocupa
  mesa. No hay reintento en esta feature.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: El sistema MUST permitir crear una solicitud de reserva mediante
  `POST /api/v1/reservations` con nombre, email, fecha y hora, y cantidad de comensales.
- **FR-002**: El sistema MUST rechazar como error de validación las solicitudes con campos
  faltantes, email con formato inválido, menos de 1 comensal, textos que superen su máximo (nombre
  100, email 254) o una fecha y hora con segundos, no posterior a la actual o a más de un año.
- **FR-003**: Toda reserva MUST nacer en `PENDING` y terminar, dentro de la misma solicitud, en
  `CONFIRMED` o `REJECTED`. No existen otros estados ni transiciones posteriores.
- **FR-004**: El sistema MUST asignar una sola mesa libre, la de menor capacidad que alcance, y marcar la
  reserva como `CONFIRMED`.
- **FR-005**: Una reserva MUST NOT quedar `CONFIRMED` sin mesa asignada.
- **FR-006**: El sistema MUST NOT asignar una mesa que ya tiene una reserva `CONFIRMED`, cualquiera sea su fecha
  y hora, incluso ante solicitudes simultáneas.
- **FR-007**: Si no hay mesa disponible, el sistema MUST registrar la reserva como `REJECTED` y
  responder exitosamente informando el rechazo.
- **FR-008**: La respuesta de creación MUST incluir el código de reserva y el estado final.
- **FR-009**: Cada reserva MUST tener un código público único.
- **FR-010**: El cliente MUST poder consultar el estado actual mediante
  `GET /api/v1/reservations/{reservationCode}`.
- **FR-011**: Los errores MUST informarse con el formato estándar `ProblemDetail` (RFC 9457):
  422 para datos inválidos, 400 si el pedido no se puede leer y 404 para un código inexistente, con
  textos en español.
- **FR-012**: Las fechas y horas MUST interpretarse en la hora de Argentina
  (`America/Argentina/Buenos_Aires`).
- **FR-013**: El sistema MUST conocer las mesas del restaurante, cada una con un número único y una
  capacidad de al menos 1. Esta feature no permite crearlas ni editarlas.

### Key Entities *(include if feature involves data)*

- **Reservation**: código de reserva, nombre y email del cliente, fecha y hora, cantidad de
  comensales, estado y mesa asignada (si la hay).
- **DiningTable** (mesa): identificador, número y capacidad.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: El 100% de las solicitudes válidas recibe, en la misma respuesta, un código y un
  estado final.
- **SC-002**: Ninguna reserva `CONFIRMED` queda sin mesa asignada.
- **SC-003**: Ninguna mesa queda asignada a dos reservas, tampoco con solicitudes simultáneas.
- **SC-004**: Toda reserva creada puede consultarse con su código y muestra el mismo estado.

## Assumptions

- Por ahora no hay franjas horarias ni duración: una mesa con reserva confirmada queda tomada
  para siempre, porque tampoco hay cancelación. Se revisará al avanzar el curso.
- No se juntan mesas. La fecha y hora se expresan con precisión de minutos.
- Evitar reservas duplicadas por reenvío queda para otra feature.
- No se valida el horario de atención.
- Sin gestión de mesas, en el perfil local se cargan datos de ejemplo: dos de 2, dos de 4 y una de 6.
  En el deploy no se carga ninguna. Las pruebas crean las suyas.
- Entre mesas de igual capacidad se asigna la de menor identificador.

## Fuera de alcance

- Autenticación y cuentas de usuario.
- Pagos, menú y pedidos.
- Cancelación y reprogramación.
- Lista de espera.
- Alta, edición y baja de mesas.
- Notificaciones.
- Métricas de negocio.
