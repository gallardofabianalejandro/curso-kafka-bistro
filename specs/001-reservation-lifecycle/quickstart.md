# Quickstart de validación

## Requisitos
Java 25, Maven, Docker en ejecución y los starters de la suite (release 2.29.0).

## Tests
```powershell
mvn verify
```
Debe pasar, con más de 0 tests ejecutados.

## Escenarios que deben cubrir los tests de integración
1. Con una mesa de prueba de 4: pedir para 4 → 201 `CONFIRMED`.
2. Repetir la solicitud → 201 `REJECTED`.
3. Pedir otra fecha u hora → 201 `REJECTED`: la mesa sigue tomada.
4. Grupo de 20 → 201 `REJECTED`.
5. Consultar cada código → mismo estado. Código inventado → 404.
6. Datos inválidos, fecha pasada y fecha a más de un año → error, sin fila nueva.
7. Sin ninguna mesa definida → 201 `REJECTED`.
8. Comensales 0, textos demasiado largos y fecha con zona → error, sin fila nueva.
9. Si falla la decisión, queda una fila `PENDING` sin mesa.
10. Dos solicitudes simultáneas por la única mesa → una `CONFIRMED` y una `REJECTED`.

## Prueba manual
Levantar con `task run` (requiere [Task](https://taskfile.dev)) y enviar el ejemplo del [contrato](./contracts/reservations-api.md). El perfil
`local` carga mesas de ejemplo, así que la respuesta esperada es `CONFIRMED` hasta que se ocupen.
