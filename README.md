# management-service
Backend service for the management system of Fundación Siervos de Yahvé

## API Documentation (Swagger UI)
Once the Spring Boot application is running, you can access the interactive API documentation via Swagger UI.

* **Local URL:** `http://localhost:${SERVER_PORT}/v1/management/swagger-ui/index.html`
  *(Note: Replaced `${SERVER_PORT}` with `8055` if you are using the default local configuration).*

The OpenAPI documentation automatically detects and displays all available endpoints under the `/v1/management` context path.

---

## Local Development Environment

### Database Management (Docker Compose)
To manage the local MySQL environment, run the following commands from the project root directory:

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

### Database Migration Convention (Flyway)
To maintain structural consistency, the project uses a strict sequential naming convention managed automatically by Spring Boot during application startup:

* **Migration files path:** `src/main/resources/db/migration/`
* **Naming pattern:** `V{Sequential_Number}__{TICKET}{Short_Description}.sql`
    * *Critical requirement:* Ensure a **double underscore (`__`)** is placed immediately after the sequential number.
* **Examples:**
    * `V1__SG-42_initial_products_configuration.sql`
    * `V2__SG-45_create_users_table.sql`

**Rule of engagement:** Never modify or edit a `.sql` migration file that has already been merged into the `main` branch. If a table structure needs modification, create a new sequential migration file instead (e.g., `V3`).
