# Bug Report

> Session date: 2026-12-26. Severity: P0 (blocker), P1 (functional/security),
> P2 (UX), P3 (quality).

## Bugs discovered and fixed

### BUG-01 — Application and tests fail to start (P0) — FIXED
- **Symptom:** `mvn clean test` → 24 context-load errors; app startup fails.
- **Error:** `Unknown column 'RESERVED' in 'WHERE'` from
  `DatabaseMetaData#getSQLKeywords()` (MySQL Connector/J), then
  `Unable to determine Dialect without JDBC metadata`.
- **Cause:** the local MariaDB's `information_schema.KEYWORDS` has no `RESERVED`
  column; MySQL Connector/J 8.x/9.x fails; Hibernate cannot read metadata.
- **Fix:** use `org.mariadb.jdbc:mariadb-java-client` (local/test profiles),
  `jdbc:mariadb://` URLs, explicit `hibernate.dialect=MariaDBDialect`. MySQL
  Connector kept for the Docker/MySQL profile.
- **Files:** `pom.xml`, `application.properties`, `application-test.properties`,
  `StageRepositoryTest.java`.
- **Verification:** 55 legacy tests pass; app boots; schema created.

### BUG-02 — Broken access control (IDOR) on stage sub-resources (P1) — FIXED
- **Symptom:** a teacher could delete a meeting or validate a step belonging to
  another stage by combining their own stage id with a foreign sub-resource id.
- **Cause:** `StageMvcController` checked stage ownership but not that the
  meeting/step actually belonged to that stage.
- **Fix:** `appartientAuStage(...)` verifies membership before delete/validate.
- **Files:** `StageMvcController.java`.
- **Verification:** new regression test
  `unEnseignantNePeutPasSupprimerUneReunionDUnAutreStage`.

### BUG-03 — `StatistiquesEnseignantDto` NullPointerException (P1) — FIXED
- **Symptom:** `GET /api/statistiques/enseignant` → 500.
- **Cause:** record field `int dernierAvancementDeclare` unboxed a null
  (student with no progress declaration).
- **Fix:** field type changed to `Integer`.
- **Files:** `StatistiquesEnseignantDto.java`.

### BUG-04 — `/etudiant/avancement` returns 500 (P1) — FIXED
- **Symptom:** student progress page fails to render.
- **Error:** `Method call: Method reverse(ArrayList) cannot be found on type
  org.thymeleaf.expression.Lists`.
- **Cause:** `#lists.reverse(...)` is not available in this Thymeleaf version.
- **Fix:** iterate the chronological list directly.
- **Files:** `etudiants/avancement.html`.

### BUG-05 — `favicon.ico` 404 console error (P3) — FIXED
- **Fix:** added `static/favicon.svg` and `<link rel="icon">` in layout, login,
  register and CSR pages.

## Bugs / risks identified but NOT changed (documented)

### RISK-01 — Docker runtime not verified here (P2)
Docker CLI is not installed on this machine, so `docker compose up --build`
could not be executed. The compose file builds a `maven:3.9-eclipse-temurin-21`
image and a MySQL 8.4 service. The Docker profile keeps the MySQL driver to
avoid regressing that (untestable) path. **Do not treat Docker as validated.**

### RISK-02 — `open-in-view=true` (P2)
Lazy collections are rendered in Thymeleaf thanks to `spring.jpa.open-in-view`.
This is acceptable for the academic scope but is a known N+1/perf risk; a future
improvement is read-only DTO projections / fetch joins.

### RISK-03 — Advanced analytics filters (P2)
The analytics page exposes real aggregates and status links, but the full filter
set from the brief (academic year, department, progress range) is not implemented
because the data model has no academic-year/department dimension. A note is shown
on the page.

### RISK-04 — Student "next meeting" (P3)
The student dashboard shows the most recent meeting ("Derniere reunion"), not a
computed future meeting, because meetings are stored as past follow-ups. A
dedicated `status`/`scheduledAt` field would be needed for true "upcoming"
semantics.

### RISK-05 — Tests depend on a running MySQL (P2)
Integration tests require MySQL on `localhost:3306` (no embedded DB). CI must
provide a MySQL service (a GitHub Actions workflow is included but unverified
here).
