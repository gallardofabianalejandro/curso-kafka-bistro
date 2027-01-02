# bistro

Reservas de un restaurante. Monolito modular hexagonal (Java 25, Spring Boot 4.2, Spring Modulith,
PostgreSQL), generado con `microservice-hexagonal-archetype` 2.29.0 de `spring-boot-ecosystem-4x`.

## Requisitos

- [mise](https://mise.jdx.dev) (`winget install jdx.mise`) y `mise install` en la raíz: instala Java,
  Maven y Task según `.mise.toml`.
- Docker en ejecución (PostgreSQL local y Testcontainers).
- Los starters de la suite, release 2.29.0 (siguiente sección).

## Obtener los starters

`platform-parent`, `platform-bom` y los starters no están en Maven Central. Hay dos formas:

1. **GitHub Packages** (privado; lo usa CI): definir `GH_PACKAGES_USER` y `GH_PACKAGES_TOKEN` (token
   clásico con `read:packages`). `.mvn/settings.xml` ya declara el repositorio. En CI el token sale del
   secreto `PACKAGES_TOKEN`.
2. **Instalación local de la suite**:

   ```powershell
   git clone https://github.com/gallardofabianalejandro/spring-boot-ecosystem-4x
   cd spring-boot-ecosystem-4x
   git checkout v2.29.0
   mvn install -DskipTests
   ```

## Arrancar

```powershell
task run       # perfil local; levanta PostgreSQL desde compose.yml
task run_tc    # alternativa: PostgreSQL con Testcontainers
```

`http://localhost:8080/actuator/health` debe responder `UP`.

La configuración local opcional va en `.env.properties` (ver `.env.example`). No se versionan credenciales.

## Probarlo a mano

Con la aplicación levantada (perfil `local`, que carga cinco mesas de ejemplo):

```powershell
$r = Invoke-RestMethod -Method Post http://localhost:8080/api/v1/reservations -ContentType application/json `
  -Body '{"customerName":"Ana Perez","customerEmail":"ana@example.com","reservationTime":"2027-03-10T21:00:00","partySize":4}'
Invoke-RestMethod "http://localhost:8080/api/v1/reservations/$($r.reservationCode)"
```

La fecha debe ser futura y a no más de un año. Los mismos pedidos están en
[http/reservations.http](http/reservations.http). Una mesa con una reserva confirmada queda tomada
(todavía no hay franjas horarias); `task db_reset` vuelve a empezar.

Fuera del perfil `local` no se carga ninguna mesa: hasta insertarlas, toda reserva sale `REJECTED`.

## Tests

```powershell
task verify    # compilación, tests y cobertura por capa; lo mismo que corre CI
task test      # formatea con Spotless y corre todo
task format    # solo formato
```

La integración usa Testcontainers: Docker tiene que estar en ejecución.

## Desplegar (Neon + Render)

Render y Neon van en la misma región (Ohio). Los pasos con valores secretos los hace una persona.

1. **Neon**: crear el proyecto en `aws-us-east-2`. Con la CLI: `neon auth` y después
   `task neon_env NEON_PROJECT=<id>`, que escribe `.env.neon` (ignorado por git) con la conexión
   pooled (`DB_URL`) y la directa (`DB_MIGRATION_URL`).
2. **CI**: cargar el secreto `PACKAGES_TOKEN`. Al subir la rama `release`, CI compila, testea y publica
   la imagen en `ghcr.io/gallardofabianalejandro/bistro`.
3. **Imagen**: dejar público el paquete en GitHub, o cargar en Render una credencial de registro
   (token con `read:packages`) y referenciarla en `render.yaml`.
4. **Render**: crear el servicio desde `render.yaml` (Blueprint) y cargar en el panel `DB_URL`,
   `DB_MIGRATION_URL`, `DB_USERNAME` y `DB_PASSWORD`. Flyway crea las tablas al arrancar.
5. **Mesas**: insertarlas en Neon (ver `db/seed/` como ejemplo); sin mesas todo sale `REJECTED`.

6. **Comprobar**: `task smoke -- https://<servicio>.onrender.com`.

Una imagen nueva no redespliega sola: usar "Deploy latest reference" o el deploy hook.

En un ensayo local de la imagen, el arranque tardó unos 3,5 minutos con 0,1 CPU y 33 segundos con 0,5 CPU.

Límites del plan gratuito de Render: 512 MB, 0,1 CPU y se duerme a los 15 minutos sin tráfico, así que
el primer pedido posterior tarda. Sirve para pruebas, no para producción.

## Diseño

- Principios: [constitution.md](.specify/memory/constitution.md)
- Features: [specs/](specs/)
