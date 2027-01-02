"""Prueba rápida de un despliegue: python tools/smoke.py https://mi-servicio.onrender.com

Pide un grupo que no entra en ninguna mesa, así no ocupa ninguna (todavía no hay cancelación). Deja una
fila REJECTED en la base.
"""
import json
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timedelta

WAKE_UP_SECONDS = 420  # el plan gratuito de Render puede tardar minutos en despertar


def call(url, body=None):
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(url, data=data, headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=90) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        raw = error.read()
        try:
            return error.code, json.loads(raw)
        except ValueError:
            return error.code, {}


def wait_until_up(base):
    deadline = time.monotonic() + WAKE_UP_SECONDS
    while time.monotonic() < deadline:
        try:
            status, body = call(base + "/actuator/health/readiness")
            if status == 200 and body.get("status") == "UP":
                return
        except (OSError, ValueError):
            pass
        time.sleep(5)
    sys.exit("FALLA: el servicio no respondió UP")


def check(name, condition, detail):
    if not condition:
        sys.exit(f"FALLA: {name}: {detail}")
    print(f"OK: {name}")


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    base = sys.argv[1].rstrip("/")
    api = base + "/api/v1/reservations"
    wait_until_up(base)
    when = (datetime.now() + timedelta(days=30)).strftime("%Y-%m-%dT%H:%M:00")
    status, created = call(api, {"customerName": "Smoke", "customerEmail": "smoke@example.com",
                                 "reservationTime": when, "partySize": 1000})
    check("crear una reserva", status == 201 and created.get("status") == "REJECTED", f"{status} {created}")
    status, found = call(f"{api}/{created['reservationCode']}")
    check("consultarla", status == 200 and found == created, f"{status} {found}")
    status, missing = call(api + "/NOPE2222")
    check("código inexistente", status == 404 and missing.get("errorCode") == "RESERVATION_NOT_FOUND",
          f"{status} {missing}")


if __name__ == "__main__":
    main()
