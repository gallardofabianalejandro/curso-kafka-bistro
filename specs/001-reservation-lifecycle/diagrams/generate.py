"""Diagramas de la feature 001. Regenerar: python specs/001-reservation-lifecycle/diagrams/generate.py"""
import pathlib
import sys

HERE = pathlib.Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parents[2] / "tools" / "diagrams"))
from drawio_kit import Page, save  # noqa: E402

DOWN = "exitX=0.5;exitY=1;entryX=0.5;entryY=0;"
UP = "exitX=0.5;exitY=0;entryX=0.5;entryY=1;"

# 1. Vista general
a = Page("Vista general", "bistro - vista general (feature 001)")
client = a.box("Cliente HTTP\nsin autenticacion", 360, 70, 300, 60, "client")
app = a.card("springboot", "#6DB33F", "bistro (un solo deployable)",
             "Spring Boot 4.2 + Modulith\nmodulo reservations", 350, 200, 320, 90)
db = a.card("postgresql", "#4169E1", "PostgreSQL", "schema reservations", 350, 380, 320, 80)
a.card("openjdk", "#437291", "Java 25", "runtime", 40, 160)
a.card("apachemaven", "#C71A36", "Maven", "starters de la suite 2.29.0", 40, 260)
a.card("flyway", "#CC0200", "Flyway", "migraciones", 40, 380)
a.card("docker", "#2496ED", "Local y tests", "PostgreSQL en Docker\nTestcontainers", 730, 320)
a.card("postgresql", "#4169E1", "Deploy", "Neon (pooled y directa)", 730, 430)
a.link(client, app, "POST y GET /api/v1/reservations", extra=DOWN)
a.link(app, db, "JPA", extra=DOWN)
a.guide("Tarjetas: tecnologias. Flecha: quien llama a quien.",
        "Sin Kafka. El modulo tables no existe todavia: ver la pagina Hexagonal.")

# 2. Hexagonal
b = Page("Hexagonal", "Modulo reservations - arquitectura hexagonal")
client = b.box("Cliente HTTP", 360, 60, 300, 40, "client")
b.box("modulo reservations", 20, 130, 980, 500, "group", group=True)
api = b.box("api\nReservationController - request / response\nReservationExceptionHandler", 300, 170, 420, 70, "api")
inp = b.box("domain.port.in\nCreateReservationUseCase - GetReservationUseCase", 300, 280, 420, 55, "port")
use = b.box("application.usecase\nCreateReservation - GetReservation", 300, 380, 420, 55, "app")
model = b.box("domain.model\nReservation - ReservationStatus - TableCandidate", 750, 380, 230, 70, "port")
repo = b.box("domain.port.out\nReservationRepository", 150, 480, 300, 50, "port")
catalog = b.box("domain.port.out\nTableCatalog", 570, 480, 300, 50, "port")
jpa = b.box("infrastructure.persistence\nAdaptador JPA (MapStruct)", 150, 560, 300, 55, "infra")
empty = b.box("infrastructure.tables\nPor ahora no devuelve mesas", 570, 560, 300, 55, "infra")
db = b.box("PostgreSQL\nreservations.reservation", 200, 680, 200, 90, "db",
           extra="shape=cylinder3;size=12;rounded=0;")
future = b.box("modulo tables (otra feature)", 590, 690, 260, 60, "ext", extra="dashed=1;")
b.link(client, api, extra=DOWN)
b.link(api, inp, extra=DOWN)
b.link(use, inp, "implementa", True, UP)
b.link(use, model)
b.link(use, repo, extra="exitX=0.25;exitY=1;entryX=0.5;entryY=0;")
b.link(use, catalog, extra="exitX=0.75;exitY=1;entryX=0.5;entryY=0;")
b.link(jpa, repo, "implementa", True, UP)
b.link(empty, catalog, "implementa", True, UP)
b.link(jpa, db, extra=DOWN)
b.link(empty, future, "a futuro", True, DOWN)
b.guide("api recibe HTTP; application coordina; los puertos son interfaces; infrastructure habla con la tecnologia.",
        "Flecha llena: llama o usa. Flecha punteada: implementa una interfaz, o algo que todavia no existe.")

# 3. Secuencia: crear
c = Page("Secuencia crear", "Crear una reserva - POST /api/v1/reservations")
x = c.lifelines([("cli", "Cliente", "client", 110), ("api", "Controller", "api", 310),
                 ("uc", "CreateReservation", "app", 520), ("rep", "ReservationRepository", "port", 750),
                 ("cat", "TableCatalog", "port", 960), ("db", "PostgreSQL", "db", 1160)], 700)
c.arrow(x["cli"], 150, x["api"], 150, "POST datos")
c.box("Datos invalidos: 422 (400 si no se puede leer). No se guarda nada.", 40, 170, 400, 40, "error")
c.arrow(x["api"], 240, x["uc"], 240, "crear")
c.arrow(x["uc"], 280, x["rep"], 280, "guardar PENDING")
c.arrow(x["rep"], 310, x["db"], 310, "INSERT (transaccion 1)")
c.arrow(x["uc"], 360, x["cat"], 360, "mesas con capacidad")
c.arrow(x["cat"], 390, x["uc"], 390, "candidatas (menor primero)", True, "open")
c.arrow(x["uc"], 430, x["rep"], 430, "mesas ya tomadas")
c.arrow(x["rep"], 460, x["db"], 460, "SELECT CONFIRMED")
c.box("Si hay una mesa libre: CONFIRMED + mesa asignada", 360, 500, 320, 40, "client")
c.box("Si no hay mesa: REJECTED sin mesa", 360, 560, 320, 40, "error")
c.arrow(x["uc"], 650, x["rep"], 650, "actualizar estado")
c.arrow(x["rep"], 680, x["db"], 680, "UPDATE (transaccion 2)")
c.arrow(x["uc"], 720, x["api"], 720, "codigo y estado", True, "open")
c.arrow(x["api"], 760, x["cli"], 760, "201 + Location", True, "open")
c.guide("El tiempo corre hacia abajo. Linea llena: llamada. Punteada: respuesta.",
        "Si algo falla entre las dos transacciones, la reserva queda PENDING y no ocupa mesa.")

# 4. Secuencia: consultar
d = Page("Secuencia consultar", "Consultar una reserva - GET /api/v1/reservations/{reservationCode}")
x = d.lifelines([("cli", "Cliente", "client", 110), ("api", "Controller", "api", 340),
                 ("uc", "GetReservation", "app", 570), ("rep", "ReservationRepository", "port", 800),
                 ("db", "PostgreSQL", "db", 1030)], 380)
d.arrow(x["cli"], 150, x["api"], 150, "GET codigo")
d.arrow(x["api"], 190, x["uc"], 190, "consultar")
d.arrow(x["uc"], 230, x["rep"], 230, "buscar (en mayusculas)")
d.arrow(x["rep"], 270, x["db"], 270, "SELECT")
d.arrow(x["db"], 310, x["uc"], 310, "reserva o nada", True, "open")
d.arrow(x["api"], 360, x["cli"], 360, "200 codigo y estado", True, "open")
d.arrow(x["api"], 420, x["cli"], 420, "404 RESERVATION_NOT_FOUND", True, "open")
d.guide("200 si el codigo existe; 404 si no. La respuesta no incluye nombre, email ni mesa.")

# 5. Tabla
e = Page("Tablas", "Modelo de datos - schema reservations")
e.table("reservations.reservation", [
    ("id", "uuid", "PK"),
    ("reservation_code", "varchar(8)", "UNIQUE, obligatorio"),
    ("customer_name", "varchar(100)", "obligatorio"),
    ("customer_email", "varchar(254)", "obligatorio"),
    ("reservation_time", "timestamp", "obligatorio, precision de minutos"),
    ("party_size", "integer", "obligatorio, mayor o igual a 1"),
    ("status", "varchar(10)", "PENDING, CONFIRMED o REJECTED"),
    ("assigned_table_id", "uuid", "solo si CONFIRMED; sin FK"),
], 40, 70)
e.guide("PK: clave primaria. Indice de consulta: (status, assigned_table_id).",
        "No hay tabla de mesas en esta feature.")

# 6. Estados
f = Page("Estados", "Estados de una reserva")
start = f.box("", 90, 130, 30, 30, "group", extra="ellipse;fillColor=#000000;")
pending = f.box("PENDING", 220, 115, 180, 60, "app")
confirmed = f.box("CONFIRMED\ncon mesa asignada", 620, 60, 200, 60, "client")
rejected = f.box("REJECTED\nsin mesa", 620, 180, 200, 60, "error")
f.link(start, pending, "solicitud")
f.link(pending, confirmed, "hay mesa libre")
f.link(pending, rejected, "no hay mesa")
f.guide("CONFIRMED y REJECTED son finales: no hay cancelacion ni reprogramacion.")

save(HERE / "reservas.drawio", [a, b, c, d, e, f])
