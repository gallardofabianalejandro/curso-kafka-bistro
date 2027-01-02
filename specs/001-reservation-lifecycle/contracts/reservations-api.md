# Contrato: reservas

## POST /api/v1/reservations

```json
{"customerName": "Ana Pérez", "customerEmail": "ana@example.com",
 "reservationTime": "2027-03-10T21:00:00", "partySize": 4}
```

**201 Created**, con `Location: /api/v1/reservations/{reservationCode}`

```json
{"reservationCode": "K7M2QX9D", "status": "CONFIRMED"}
```

`status` puede ser `REJECTED`; también es 201.

## GET /api/v1/reservations/{reservationCode}

**200 OK**: `{"reservationCode": "K7M2QX9D", "status": "CONFIRMED"}`

## Errores (ProblemDetail, RFC 9457)

| Caso | Status | errorCode |
|---|---|---|
| Campo faltante o inválido | 422 | `VALIDATION_ERROR` |
| Fecha y hora no posterior a la actual | 422 | `RESERVATION_TIME_IN_PAST` |
| Fecha a más de un año | 422 | `RESERVATION_TIME_TOO_FAR` |
| Fallo al decidir (la reserva queda `PENDING`) | 500, sin código de reserva | `INTERNAL_SERVER_ERROR` |
| Cuerpo ilegible o fecha mal formada | 400 | `BAD_REQUEST` |
| Código inexistente | 404 | `RESERVATION_NOT_FOUND` |

Límites: `customerName` 1 a 100, `customerEmail` hasta 254, `partySize` >= 1, `reservationTime` con
precisión de minutos, futura y a no más de un año. El código del GET no distingue mayúsculas.

No se exponen nombre, email ni mesa asignada. Los logs no incluyen nombre ni email.
