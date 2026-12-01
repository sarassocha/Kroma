# Kroma Cosmetics S.A.S. — Plataforma E-commerce

Plataforma E-commerce en **Java 21 (Spring Boot 3.4.3 + Web MVC + Thymeleaf + Spring Data JPA + MySQL)** para **Kroma Cosmetics S.A.S.** (*skin-first* y *cruelty-free*).

Incluye catálogo con filtros, *Tone Matcher* interactivo, carrito, checkout con Ley 1480, historial de pedidos, garantía de tono y panel de administrador con CRUD de productos.

## Requisitos

- Java 21 (JDK)
- MySQL 8 (o cualquier instancia compatible)
- No se requiere instalar Maven: el proyecto incluye **Maven Wrapper**

## Puesta en marcha

```bash
# 1. Configurar variables de entorno
cp .env.example .env      # editar DB_PASSWORD y ADMIN_PASSWORD

# 2. Compilar, probar y verificar cobertura
./mvnw verify             # Windows: mvnw.cmd verify

# 3. Arrancar la aplicación
./mvnw spring-boot:run    # http://localhost:8080
```

En Windows PowerShell:

```powershell
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```

## Estructura

```
src/main/java/com/kroma/ecommerce/
├── model/            Entidades de dominio (POO)
│   └── repository/   Repositorios Spring Data JPA
├── controller/       Controladores MVC y API REST
├── dto/              Objetos de entrada validados
└── config/           Interceptor de admin, seeder, configuración MVC

src/main/resources/
├── views/            Plantillas Thymeleaf
├── static/           CSS, JS e imágenes
└── application*.properties
```

## Configuración

| Variable | Descripción | Por defecto |
|---|---|---|
| `SERVER_PORT` | Puerto HTTP | `8080` |
| `DB_HOST` / `DB_PORT` | Host y puerto de MySQL | `localhost` / `3306` |
| `DB_NAME` | Nombre de la base | `kroma_cosmetics` |
| `DB_USER` / `DB_PASSWORD` | Credenciales de MySQL | `root` / *(vacío)* |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Administrador inicial | ver `.env.example` |
| `SPRING_PROFILES_ACTIVE` | Perfil (`dev` o `prod`) | `dev` |

### Perfiles

- **`dev`** (por defecto): recarga de plantillas, SQL visible, `ddl-auto=update`.
- **`prod`**: plantillas en caché, sin SQL en consola, `ddl-auto=validate`, sin stacktraces al cliente.

```bash
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

## Pruebas y calidad

```bash
./mvnw test      # solo pruebas
./mvnw verify    # pruebas + umbral de cobertura JaCoCo (60 % de líneas)
```

| Suite | Pruebas |
|---|---|
| `PooModelosTest` | 5 |
| `ValidacionesNegativasTest` | 14 |
| `MvcIntegracionTest` | 3 |
| `ApiErroresControladosTest` | 11 |
| **Total** | **33** |

Reporte de cobertura: `target/site/jacoco/index.html`

La integración continua (`.github/workflows/ci.yml`) ejecuta `./mvnw -B verify` en cada push a `main`.

## Endpoints principales

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/` | Catálogo con filtros |
| `GET` | `/tone-matcher` | Diagnóstico interactivo de subtono |
| `POST` | `/api/tone-matcher` | Diagnóstico + recomendaciones (JSON) |
| `GET/POST/PUT/DELETE` | `/api/carrito*` | Gestión del carrito |
| `GET/POST` | `/checkout` | Checkout y confirmación de pedido |
| `GET` | `/mis-pedidos` | Historial y garantías |
| `POST` | `/api/garantias` | Solicitud de garantía de tono |
| `GET` | `/admin` | Panel de administrador |
| `GET` | `/actuator/health` | Estado de la aplicación |

## Credenciales de demostración

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@kroma.com.co` | `KromaAdmin2026!` |
| Cliente | `camila@ejemplo.com.co` | `Cliente123!` |

> Cambiar ambas credenciales antes de cualquier despliegue real.

## Documentación

- `docs/fase-4-desarrollo-y-pruebas.md` — codificación, POO y pruebas
- `docs/fase-5-control-cambios-y-mantenimiento.md` — control de cambios, escalabilidad y mantenibilidad
- `docs/diagrama-clases.md` — diagrama de clases (Mermaid y PlantUML)
- `docs/kroma-diagrama-clases.puml` / `docs/diagrama-clases-kroma.png`
- `CHANGELOG.md` — historial de versiones

## Seguridad

- Las credenciales se inyectan por variables de entorno; `.env` está excluido de git.
- Las contraseñas se almacenan cifradas con BCrypt.
- El acceso a `/admin` está protegido por `AdminAuthInterceptor`.
