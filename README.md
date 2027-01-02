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

## Tests

```powershell
task verify    # compilación, tests y cobertura por capa; lo mismo que corre CI
task test      # formatea con Spotless y corre todo
task format    # solo formato
```

La integración usa Testcontainers: Docker tiene que estar en ejecución.

## Diseño

- Principios: [constitution.md](.specify/memory/constitution.md)
- Features: [specs/](specs/)
