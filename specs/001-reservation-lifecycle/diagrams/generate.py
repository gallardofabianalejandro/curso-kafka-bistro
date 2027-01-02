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
             "Spring Boot 4.2 + Modulith\nmodulos reservations y tables", 350, 200, 320, 90)
db = a.card("postgresql", "#4169E1", "PostgreSQL", "schemas reservations y tables", 350, 380, 320, 80)
a.card("openjdk", "#437291", "Java 25", "runtime", 40, 160)
a.card("apachemaven", "#C71A36", "Maven", "starters de la suite 2.29.0", 40, 260)
a.card("flyway", "#CC0200", "Flyway", "migraciones", 40, 380)
a.card("docker", "#2496ED", "Local y tests", "PostgreSQL en Docker\nTestcontainers", 730, 320)
a.card("docker", "#2496ED", "Deploy de la app", "Render (Ohio)\nimagen de CI en ghcr.io", 730, 430)
a.card("postgresql", "#4169E1", "Deploy de la base", "Neon aws-us-east-2\n(pooled y directa)", 730, 540)
a.link(client, app, "POST y GET /api/v1/reservations", extra=DOWN)
a.link(app, db, "JPA", extra=DOWN)
a.guide("Tarjetas: tecnologias. Flecha: quien llama a quien.",
        "Sin Kafka. Detalle de cada modulo en las paginas Hexagonal.")

# 2. Hexagonal
b = Page("Hexagonal", "Modulo reservations - arquitectura hexagonal")
client = b.box("Cliente HTTP", 360, 60, 300, 40, "client")
b.box("modulo reservations", 20, 130, 980, 500, "group", group=True)
api = b.box("api\nReservationController - request / response\nReservationExceptionHandler", 300, 170, 420, 70, "api")
inp = b.box("domain.port.in\nCreateReservationUseCase - GetReservationUseCase", 300, 280, 420, 55, "port")
use = b.box("application.usecase\nCreateReservationService - GetReservationService", 300, 380, 420, 55, "app")
model = b.box("domain.model\nReservation - ReservationStatus - TableCandidate", 750, 380, 230, 70, "port")
repo = b.box("domain.port.out\nReservationRepository", 150, 480, 300, 50, "port")
codes = b.box("domain.port.out\nReservationCodeGenerator", 30, 280, 230, 55, "port")
config = b.box("infrastructure.config\nCodigo aleatorio - Clock de Argentina", 30, 170, 230, 55, "infra")
catalog = b.box("domain.port.out\nTableCatalog", 570, 480, 300, 50, "port")
jpa = b.box("infrastructure.persistence\nAdaptador JPA (MapStruct)", 150, 560, 300, 55, "infra")
empty = b.box("infrastructure.tables\nAdaptador hacia el modulo tables", 570, 560, 300, 55, "infra")
db = b.box("PostgreSQL\nreservations.reservation", 200, 680, 200, 90, "db",
           extra="shape=cylinder3;size=12;rounded=0;")
tables_in = b.box("modulo tables\ndomain.port.in", 590, 690, 260, 60, "ext")
b.link(client, api, extra=DOWN)
b.link(api, inp, extra=DOWN)
b.link(use, inp, "implementa", True, UP)
b.link(use, model)
b.link(use, codes)
b.link(config, codes, "implementa", True, DOWN)
b.link(use, repo, extra="exitX=0.25;exitY=1;entryX=0.5;entryY=0;")
b.link(use, catalog, extra="exitX=0.75;exitY=1;entryX=0.5;entryY=0;")
b.link(jpa, repo, "implementa", True, UP)
b.link(empty, catalog, "implementa", True, UP)
b.link(jpa, db, extra=DOWN)
b.link(empty, tables_in, "llama", False, DOWN)
b.guide("api recibe HTTP; application coordina; los puertos son interfaces; infrastructure habla con la tecnologia.",
        "Flecha llena: llama o usa. Flecha punteada: implementa una interfaz.")

# Hexagonal de tables
t = Page("Hexagonal tables", "Modulo tables - arquitectura hexagonal")
user = t.box("modulo reservations\nTableCatalog", 300, 60, 420, 50, "ext")
t.box("modulo tables (sin api)", 20, 140, 980, 390, "group", group=True)
tin = t.box("domain.port.in\nFindCandidateTablesUseCase - LockTableUseCase", 300, 180, 420, 55, "port")
tuse = t.box("application.usecase\nel bloqueo exige transaccion abierta", 300, 280, 420, 55, "app")
tmodel = t.box("domain.model\nDiningTable", 750, 280, 230, 55, "port")
tout = t.box("domain.port.out\nDiningTableRepository", 300, 370, 420, 50, "port")
tjpa = t.box("infrastructure.persistence\nAdaptador JPA - PESSIMISTIC_WRITE", 300, 450, 420, 55, "infra")
tdb = t.box("PostgreSQL\ntables.dining_table", 410, 570, 200, 90, "db", extra="shape=cylinder3;size=12;rounded=0;")
t.link(user, tin, "llama", extra=DOWN)
t.link(tuse, tin, "implementa", True, UP)
t.link(tuse, tmodel)
t.link(tuse, tout, extra=DOWN)
t.link(tjpa, tout, "implementa", True, UP)
t.link(tjpa, tdb, extra=DOWN)
t.guide("Otros modulos solo usan domain.model y domain.port.in.", "No hay alta ni edicion de mesas.")

# 3. Secuencia: crear
c = Page("Secuencia crear", "Crear una reserva - POST /api/v1/reservations")
x = c.lifelines([("cli", "Cliente", "client", 110), ("api", "Controller", "api", 310),
                 ("uc", "CreateReservation", "app", 520), ("rep", "ReservationRepository", "port", 750),
                 ("cat", "TableCatalog\n(modulo tables)", "port", 960), ("db", "PostgreSQL", "db", 1160)], 760)
c.arrow(x["cli"], 150, x["api"], 150, "POST datos")
c.box("Campos invalidos o fecha fuera de rango: 422\n(400 si no se puede leer). No se guarda nada.", 60, 168, 400, 55, "error")
c.arrow(x["api"], 240, x["uc"], 240, "crear")
c.arrow(x["uc"], 250, x["rep"], 250, "codigo libre?")
c.arrow(x["uc"], 280, x["rep"], 280, "guardar PENDING")
c.arrow(x["rep"], 310, x["db"], 310, "INSERT (transaccion 1, commit)")
c.box("Transaccion 2", 420, 340, 830, 380, "group", group=True, extra="fillColor=none;dashed=1;")
c.arrow(x["uc"], 390, x["cat"], 390, "candidatas")
c.arrow(x["cat"], 405, x["db"], 405, "SELECT mesas")
c.arrow(x["cat"], 420, x["uc"], 420, "por capacidad e id", True, "open")
c.box("Por cada candidata, hasta hallar una libre", 550, 440, 320, 30, "app")
c.arrow(x["uc"], 500, x["cat"], 500, "bloquear mesa")
c.arrow(x["cat"], 525, x["db"], 525, "SELECT FOR UPDATE")
c.arrow(x["uc"], 565, x["rep"], 565, "mesa tomada?")
c.arrow(x["rep"], 590, x["db"], 590, "SELECT CONFIRMED")
c.box("Libre: CONFIRMED + mesa. Ninguna: REJECTED", 550, 610, 320, 35, "client")
c.arrow(x["uc"], 675, x["rep"], 675, "actualizar estado")
c.arrow(x["rep"], 700, x["db"], 700, "UPDATE y commit")
c.arrow(x["uc"], 760, x["api"], 760, "codigo y estado", True, "open")
c.arrow(x["api"], 800, x["cli"], 800, "201 + Location", True, "open")
c.guide("El tiempo corre hacia abajo. Linea llena: llamada. Punteada: respuesta.",
        "El bloqueo dura hasta el commit de la transaccion 2: otro pedido por la misma mesa espera.",
        "La espera del bloqueo vence a los 5 segundos.",
        "Si la transaccion 2 falla o vence la espera: 500, y la reserva queda PENDING sin ocupar mesa.")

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
e = Page("Tablas", "Modelo de datos - schemas reservations y tables")
e.table("reservations.reservation", [
    ("id", "uuid", "PK"),
    ("reservation_code", "varchar(8)", "UNIQUE, obligatorio"),
    ("customer_name", "varchar(100)", "obligatorio"),
    ("customer_email", "varchar(254)", "obligatorio"),
    ("reservation_time", "timestamp", "obligatorio, precision de minutos"),
    ("party_size", "integer", "obligatorio, mayor o igual a 1"),
    ("status", "varchar(10)", "PENDING, CONFIRMED o REJECTED"),
    ("assigned_table_id", "bigint", "solo si CONFIRMED; sin FK"),
], 40, 70)
e.table("tables.dining_table", [
    ("id", "bigint", "PK, identity"),
    ("table_number", "varchar(10)", "UNIQUE, obligatorio"),
    ("capacity", "integer", "obligatorio, mayor o igual a 1"),
], 40, 380)
e.guide("PK: clave primaria. Indice unico parcial: assigned_table_id cuando status es CONFIRMED.",
        "Son schemas separados: no hay clave foranea entre ellos.",
        "Aparte, la plataforma crea public.event_publication (Spring Modulith), sin uso en esta feature.")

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

save(HERE / "reservas.drawio", [a, b, t, c, d, e, f])
