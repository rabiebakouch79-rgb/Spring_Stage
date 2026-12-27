# Implementation Audit — Spring_Stage (University Internship Management)

> Audit date: 2026-12-26
> Reviewer role: senior Java/Spring engineer + QA.
> This document compares the academic specification (Mini-projet-Spring-Boot) with the
> actual implementation, verified by reading the code, running the build/tests and
> loading the pages in a browser (Playwright) against a running instance on port 8099.

Status legend: **COMPLETE** (verified working), **PARTIAL** (present but incomplete),
**MISSING** (not implemented), **BROKEN** (present but failing), **FIXED** (was broken,
repaired during this pass).

---

## 0. Baseline and environment

| Item | Value |
|---|---|
| OS | Windows 11 (amd64) |
| JDK | Temurin 21.0.13.1 |
| Maven | 3.10.3 |
| Database | MariaDB 13.1.2 (`localhost:3306`, user `root`, no password) |
| Build | `mvn clean test` → **64 tests, 0 failures, 0 errors** |
| Package | `mvn clean package` → executable jar (~70 MB) built |
| Browser validation | Chrome via Playwright MCP, live app on `http://localhost:8099` |
| Docker | **Not executed** (Docker CLI not installed on this machine) |

### Critical environment fix (was BROKEN, now FIXED)

The application and the entire test suite **failed to start** on this machine:

```
Caused by: java.sql.SQLSyntaxErrorException: Unknown column 'RESERVED' in 'WHERE'
  at DatabaseMetaData#getSQLKeywords (MySQL Connector/J 9.4.0)
→ org.hibernate.HibernateException: Unable to determine Dialect without JDBC metadata
```

Root cause: this MariaDB exposes `information_schema.KEYWORDS` **without** a `RESERVED`
column, which breaks `getSQLKeywords()` in MySQL Connector/J (8.x and 9.x). Hibernate
then cannot determine the dialect and the Spring context fails to load (24 test errors,
application startup failure).

Fix: local and test profiles now use the official **MariaDB Connector/J**
(`org.mariadb.jdbc:mariadb-java-client`) with `jdbc:mariadb://` URLs and an explicit
`hibernate.dialect=MariaDBDialect`. The MySQL Connector remains for the Docker/MySQL 8.4
profile. Result: schema creation (`ddl-auto=update`) works again, 55 legacy tests pass,
new tests pass (64 total).

Files: `pom.xml`, `application.properties`, `application-test.properties`,
`StageRepositoryTest.java`.

---

## 1. Required features (PDF)

### 1.1 ADMIN

| Requirement | Current implementation | Files / routes | Status |
|---|---|---|---|
| Manage students (CRUD) | SSR create/read/update/delete, search; REST CRUD | `EtudiantMvcController`, `EtudiantRestController`, `/etudiants`, `/api/etudiants` | COMPLETE |
| Manage teachers (CRUD) | SSR + REST CRUD | `EnseignantMvcController`, `EnseignantRestController`, `/enseignants`, `/api/enseignants` | COMPLETE |
| Manage host companies | SSR + REST CRUD, delete blocked if internships exist | `EntrepriseMvcController`, `EntrepriseServiceImpl`, `/entreprises` | COMPLETE |
| Assign teacher to student | From student form, stage form, REST assign endpoint | `EtudiantService.affecterEncadrant`, `PUT /api/etudiants/{id}/encadrant/{enseignantId}`, `StageMvcController.affecterEncadrantSiDemande` | COMPLETE |
| Consult internships and statistics | List/filter + admin dashboard with KPIs and charts | `/stages`, `/admin`, `/admin/analytics`, `/api/statistiques*` | COMPLETE (extended this pass) |
| Edit/delete internship | SSR + REST | `StageMvcController`, `StageRestController`, `/stages/{id}/edit`, `POST /stages/{id}/delete` | COMPLETE |

### 1.2 TEACHER (ENSEIGNANT)

| Requirement | Implementation | Files / routes | Status |
|---|---|---|---|
| Consult assigned students | Scoped list + dashboard | `EnseignantSpaceController`, `/enseignant/espace`, `EtudiantService.findByEncadrant` | COMPLETE |
| Manage supervision meetings | Add/delete in SSR, full CRUD REST | `StageMvcController` (`/stages/{id}/reunions`), `ReunionRestController` | COMPLETE (delete now ownership-checked) |
| Add observations / recommendations | SSR + REST, author forced to connected teacher | `StageMvcController.ajouterObservation`, `ObservationRestController` | COMPLETE |
| Validate progression stages | SSR validate + REST validate, validator forced to connected teacher | `EtapeProgressionServiceImpl.valider`, `/stages/{id}/etapes/{etapeId}/valider`, `PUT /api/etapes/{id}/valider` | COMPLETE (ownership-checked) |
| Teacher analytics | Scoped KPIs, charts, per-student table | `/enseignant/analytics`, `GET /api/statistiques/enseignant` | COMPLETE (new) |

### 1.3 STUDENT (ETUDIANT)

| Requirement | Implementation | Files / routes | Status |
|---|---|---|---|
| Consult internship information | Full workspace + details | `/etudiant/espace`, `/etudiant/stage`, `/etudiants/{id}` | COMPLETE (new workspace) |
| Declare work progress | Form + REST, 0–100 enforced | `/etudiant/avancement`, `POST /etudiants/{id}/avancement`, `POST /api/avancements` | COMPLETE |
| Submit deliverables / links | Form + REST | `/etudiant/livrables`, `POST /etudiants/{id}/livrables`, `POST /api/livrables` | COMPLETE |
| Consult supervisor observations | Read-only list in workspace | `/etudiant/observations`, `/etudiants/{id}` | COMPLETE |
| Progress history & next actions | Real declaration history chart, timeline | `/etudiant/espace`, `/etudiant/avancement`, `GET /api/statistiques/etudiant` | COMPLETE (new) |

### 1.4 Technical requirements

| Requirement | Implementation | Status |
|---|---|---|
| Modular Spring Boot architecture | Layers `model / repository / service(.impl) / dto / controller(.web/.rest) / exception / config` | COMPLETE |
| Spring MVC + Thymeleaf SSR | Controllers in `controller.web`, Layout Dialect, 20+ templates | COMPLETE |
| REST + CSR | `controller.rest` + `static/csr/index.html` (fetch) | COMPLETE |
| Layered architecture & coherent packages | Yes | COMPLETE |
| Git branches / PRs | Branch `copilot/platform-redesign` used; repo on GitHub | PARTIAL (workflow documented, PR history depends on team) |
| Docker + Compose | `Dockerfile`, `docker-compose.yml` present; **not run here** (no Docker CLI) | PARTIAL (unverified in this environment) |
| Architecture report 15–20 pages | `docs/ARCHITECTURE.md` provided (source material); final PDF layout pending | PARTIAL |
| UML diagrams | Described in `ARCHITECTURE.md` (text); rendered diagrams pending | PARTIAL |
| Sequence diagrams SSR/CSR | Described in `ARCHITECTURE.md` | PARTIAL |
| Demonstration video | Not produced | MISSING |

---

## 2. Business rules verification

| Rule | Where enforced | Status |
|---|---|---|
| A student cannot be assigned to multiple active internships | `StageServiceImpl.affecterEtudiant` + unique `etudiant_id` column | COMPLETE (tested) |
| Teacher/student assignment stays consistent on update/delete | `EtudiantServiceImpl`, delete blocked if stage exists | COMPLETE |
| Invalid internship dates rejected | `StageServiceImpl.validerDates` (fin > debut) | COMPLETE (tested) |
| Progress 0–100 | `@Min/@Max` + `DeclarationAvancementServiceImpl` | COMPLETE (tested) |
| Only permitted users submit progress/deliverables/observations | `CurrentUserService.verifierAccesEtudiant`, stage ownership checks | COMPLETE (tested) |
| Only assigned teacher/admin validates progression | `StageMvcController.verifierAccesStage` + forced validator | COMPLETE (tested) |
| Meeting/required fields validated | `@NotNull/@NotBlank` on `Reunion`, `Observation`, `EtapeProgression` | COMPLETE |
| Delete does not leave inconsistent relations | Guards in services; cascade + orphanRemoval | COMPLETE |
| Email uniqueness across students/teachers/accounts | `EtudiantServiceImpl`/`EnseignantServiceImpl`/`UtilisateurServiceImpl` + sync on update | COMPLETE (tested) |
| Update does not overwrite with nulls | Update methods copy fields explicitly | COMPLETE |
| Statistics correct | New `StatistiquesServiceImpl` from DB counts/aggregates; unit tested | COMPLETE (new) |

---

## 3. Security audit

| Check | Result | Evidence |
|---|---|---|
| Anonymous access to protected pages → redirect to `/login` | OK | `SpaceControllerTest`, browser |
| ADMIN full access | OK | browser |
| ENSEIGNANT → `/admin` forbidden | OK | 403 in browser + test |
| ETUDIANT → `/admin` forbidden | OK | 403 in browser + test |
| Cross-student access via URL id | OK | `verifierAccesEtudiant` → 403, tested + browser |
| Cross-teacher access | OK | stage ownership → 403, tested + browser |
| Cross-object (IDOR) on sub-resources | **was BROKEN, now FIXED** | delete reunion / validate step now verify the sub-resource belongs to the stage (`appartientAuStage`), regression test added |
| Public registration cannot become ADMIN | OK | role restricted to ETUDIANT/ENSEIGNANT, tested |
| CSRF protection | OK (cookie + header for API, hidden field for SSR) | browser form submission succeeded |
| Session auth + BCrypt | OK | `SecurityConfig`, `CustomUserDetailsService` |
| Scoped statistics not leaking other users | OK | controller checks `estAdmin`/current user id; browser 403 on cross |
| Logout | OK | POST `/logout` |

---

## 4. What was already working (preserved)

- Full SSR CRUD for students, teachers, companies, internships.
- REST API + CSR page with CSRF handling.
- Session-based authentication, roles, BCrypt, public registration.
- Demo data initialization (idempotent) and persistence.
- 55 legacy automated tests (JUnit, Mockito, MockMvc, DataJpa, Security).
- Responsive sidebar layout, design tokens, Bootstrap 5.3.3, GSAP/Lenis.

## 5. Summary

- Critical blocker (DB driver) fixed → build and tests restored.
- Broken access control (IDOR) fixed.
- Admin/teacher/student analytics and role-specific workspaces added on top of the
  existing backend, without replacing the stack.
- Remaining gaps: Docker runtime verification, advanced analytics filters, purchased
  academic PDF/video deliverables.

---

## 6. Release-2612 delta (post-audit)

Implemented and verified (tests + MockMvc rendering):

- **P0 security — teacher scope on `/stages`**: the list now uses
  `StageService.lister(enseignantId, statut, sujet)`; a teacher only sees stages of
  their assigned students (data leak fixed). Regression test:
  `unEnseignantNeVoitDansLaListeQueSesStages`. Admin-only actions hidden from the list.
- **Deliverable review lifecycle**: `Livrable` gains `statut` (`StatutLivrable`),
  `revuPar`, `dateRevue`, `feedback` (nullable columns, safe for existing rows).
  `LivrableService.changerStatut(...)` persists decisions with reviewer/date/feedback.
  Endpoint `POST /stages/{id}/livrables/{lid}/review` (ownership-checked). Students see
  status/feedback. Tests: `LivrableServiceTest` + MVC review test.
- **Teacher validation centre** `/enseignant/validations`: pending steps + deliverables
  to review + history, scoped to the teacher. Rendered/verified.
- **Admin assignment centre** `/admin/assignments`: unassigned/assigned students,
  (re)assign/unassign, search, DB-aggregated teacher workload. Tests:
  `AdminAssignmentsControllerTest`.
- **Persistent audit log**: `AuditEvent` + `AuditService` (append-only). Events created
  on assignment/unassignment, step validation, deliverable review, meeting/observation
  creation, progress declaration and deliverable submission. Admin page
  `/admin/activities` (read-only). Tests: `AdminActivitiesControllerTest` +
  assignment-generates-event assertion.

Not implemented in this pass (documented as remaining): database notifications,
meeting scheduling fields (time/location/link/status/reschedule/cancel), admin reports
centre + CSV export, file uploads. Statistics still derives progress buckets/attention
lists from loaded entities (counts and workload are DB aggregated).

## 7. Release-2612 delta 2 - reunions + notifications (2026-12-26)

- **Meeting workflow** `/enseignant/reunions`: schedule, reschedule, cancel, mark as
  done; fields heure/lieu/lienVisio/statut on `Reunion`; ownership enforced; student
  notified on schedule/update/cancel.
- **Notifications**: `Notification` entity + `NotificationService` + `/notifications`
  page (unread count, mark one/all). Generated on: observation added, step validated,
  deliverable reviewed, progress declared, deliverable submitted, meeting changes.
  Read/mark restricted to the owner by email.
- Still not implemented: admin reports centre + CSV export, file uploads,
  deliverable versioning/history.
