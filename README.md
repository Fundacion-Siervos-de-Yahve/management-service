# management-service
Backend service for the management system of Fundación Siervos de Yahvé

## API Documentation (Swagger UI)
Once the Spring Boot application is running, you can access the interactive API documentation via Swagger UI.

* **Local URL:** `http://localhost:${SERVER_PORT}/v1/management/swagger-ui/index.html`
  *(Note: Replaced `${SERVER_PORT}` with `8055` if you are using the default local configuration).*

The OpenAPI documentation automatically detects and displays all available endpoints under the `/v1/management` context path.

---

## Users and login
Every endpoint needs a logged-in user (except `/auth/login` and the API description). `/users` and `/changes` are for administrators.

Set the first users in `.env`; only the ones that do not exist yet are created on start:

```bash
APP_INITIAL_USERS="maria:María Pérez:a-long-password;juan:Juan Vera:another-password"
```

Administrators use the same format in `APP_ADMIN_USERS`; an existing user listed there is promoted. They manage users and see the change history.

```bash
APP_ADMIN_USERS="admin:Administrador:a-long-password"
```

* The format is `username:Full name:password`, separated by `;`. A password may contain `:` but not `;`.
* Changing the password in `.env` does **not** change an existing user.
* Scripts log in first and reuse the session cookie:

```bash
curl -c cookies.txt -H 'Content-Type: application/json' \
  -d '{"username":"maria","password":"a-long-password"}' http://localhost:8055/v1/management/auth/login
curl -b cookies.txt http://localhost:8055/v1/management/suppliers
```

* Behind HTTPS, set `SESSION_COOKIE_SECURE=true`. The session lasts `SESSION_TIMEOUT` (12h) without activity.
* The frontend and the API must be on the same site (the cookie is `SameSite=Strict`).

---

## Receipts and backups
| What | Where (default) | Setting |
|---|---|---|
| Receipt files (photos, PDF) | `../inventario-datos/comprobantes` | `DATA_DIR` |
| Backups | `../inventario-respaldos` | `BACKUP_DIR` |

Both are normal folders next to this project. The database keeps only the name of each receipt file, so **the database and the folder always go together**. When the API runs outside Docker it uses `RECEIPTS_DIR` (same default).

The `backup` service starts with `docker compose up -d`. It keeps one file per day, saved when the computer is turned on and refreshed every hour:

* `base/base-YYYY-MM-DD.sql.gz`: the whole database. All of the last 30 days and the first of each of the last 12 months are kept.
* `comprobantes/`: a copy of every receipt. Nothing is removed from it.

```bash
docker compose logs backup                          # what was saved, or why it failed
docker compose run --rm --no-deps backup once       # a backup right now
./scripts/restore.sh base-2026-12-23.sql.gz         # put a backup back (asks for confirmation)
```

If a new copy is less than half the size of the one it replaces, the old one is kept as `antes-de-reducirse-*.sql.gz`.

`restore.sh` first saves the current data as `antes-de-restaurar-*.sql.gz`. It needs `bash` (on Windows, Git Bash).

**The backups are on the same computer as the data:** if its disk fails, both are lost. Copy `inventario-respaldos` to a USB drive now and then. Also keep a copy of `.env`.


---

## Numbering
To continue the paper books, set in `.env` before saving the first document:

```bash
SALES_FIRST_NUMBER=726     # next sales note
NUMBERING_YEAR=2026        # year the three values below apply to; later years start at 1
FIRST_ENTRY_NUMBER=88      # IMC 26-088
FIRST_EXIT_NUMBER=14       # EMC 26-014
```

`FIRST_PROFORMA_NUMBER` works the same way. Once a document exists, its sequence continues from the database.

---

## Printed documents
`/documents/*?format=PDF|XLSX` builds the sales note, proforma, stock entry and exit, sales sheets, Quito report, inventory annex and kardex. Each one is described once in `document/service` and written as Excel (Apache POI) and PDF (openhtmltopdf), so both match. Fonts (Carlito and Liberation Sans, open licences) and the logo are in `src/main/resources/documents`.

To look at samples: `DOCUMENT_SAMPLES=/some/folder ./gradlew test --tests '*DocumentIT' --rerun-tasks`.

---

## Running the tests

### Prerequisites
* **Docker** running locally. Integration tests start a throwaway **MySQL 8.4** container through Testcontainers and apply the Flyway migrations on it.
* No local MySQL, `.env` file or environment variables are needed to run the test suite.

### Commands
```bash
# Whole suite (unit + integration)
./gradlew test

# A single class
./gradlew test --tests '*ProductServiceTest'
```

### Conventions
* Unit tests use Mockito and live next to the class they cover (`*Test`).
* Integration tests extend `support/AbstractIntegrationTest` (`*IT`), share one container for the whole run, and clean every table after each test.
* Tests describe the **desired** business behavior.

---

## Local Development Environment

### Database Management (Docker Compose)
To manage the local MySQL environment, run the following commands from the project root directory (see also "Run the backend with Docker" below):

* **Start the database in the background:**
  ```bash
  docker compose up -d
  ```
* **Stop the database preserving existing data:**
  ```bash
  docker compose down
  ```
* **Reset the database from scratch (Deletes all tables, data, and volumes):**
  ```bash
  docker compose down -v && docker compose up -d
  ```

---

### Run the backend with Docker
Two ways to work, using the same `docker-compose.yml`:

```bash
cp .env.example .env        # once; then fill in the MYSQL_* values

# 1) Only the database (develop the API from your IDE)
docker compose up -d

# 2) Database + API in Docker (to test the frontend without installing Java)
docker compose --profile full up -d --build
```

* **API:** `http://localhost:8055/v1/management` (change the port with `BACKEND_PORT`).
* **Swagger:** `http://localhost:8055/v1/management/swagger-ui/index.html`.
* **Stop:** `docker compose --profile full down`. **Reset (deletes the data):** `docker compose --profile full down -v`.
* The backend service has the `full` profile, so a plain `docker compose up -d` never starts it.
* The `Dockerfile` is the recipe that builds the API image (JDK to compile, small JRE to run, non-root user); `docker-compose.yml` decides which containers run together. All configuration comes from environment variables, so the same image can be deployed elsewhere: set `CORS_ALLOWED_ORIGINS` to the real frontend URL and use a persistent MySQL.

---

### Database Migration Convention (Flyway)
To maintain structural consistency, the project uses a strict sequential naming convention managed automatically by Spring Boot during application startup:

* **Migration files path:** `src/main/resources/db/migration/`
* **Naming pattern:** `V{Sequential_Number}__{TICKET}{Short_Description}.sql`
    * *Critical requirement:* Ensure a **double underscore (`__`)** is placed immediately after the sequential number.
* **Examples:**
    * `V1__SG-42_initial_products_configuration.sql`
    * `V2__SG-45_create_users_table.sql`

**Rule of engagement:** Never modify or edit a `.sql` migration file that has already been merged into the `main` branch. If a table structure needs modification, create a new sequential migration file instead (e.g., `V3`).

---

## Contribution workflow

1. Update `main` (`git pull`) and create a branch: `feature|fix|refactor|test/SG-N-Description-in-english`.
2. Implement the change and run `./gradlew test` (Docker required).
3. Commit with `feat|fix|refactor|test[SG-N]: short description` (lowercase, English).
4. Open a PR titled `SG-N - Description`. The body starts with `**Related ticket:** [SG-N](https://fundacion-siervos.atlassian.net/browse/SG-N)` (the PR template already includes it).
5. Merge with **squash and merge**, using `SG-N - Description (#PR)` as the commit message.

---

## Frontend access (CORS)

The API accepts browser requests from the origins listed in `app.cors.allowed-origins` (`application.yaml`).
By default: `http://localhost:4200` (Angular) and `http://localhost:3000` (React). Override with the
`CORS_ALLOWED_ORIGINS` environment variable (comma-separated).
