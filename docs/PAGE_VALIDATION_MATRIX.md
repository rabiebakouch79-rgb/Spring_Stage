# Page Validation Matrix

> Validated against a live instance on `http://localhost:8099` (MariaDB) using a real
> browser (Playwright) and the automated MockMvc/security tests.
> Legend: 200 OK, 302 redirect, 403 forbidden, 500 error (fixed where noted).

## Route inventory & results

| Route | Method | Expected role | Expected behaviour | Actual result | Evidence |
|---|---|---|---|---|---|
| `/` (anonymous) | GET | public | Landing page, CTA login/register | 200 | `SpaceControllerTest`, browser |
| `/` (authenticated) | GET | any | Redirect to role workspace | 302 → `/admin` / `/enseignant/espace` / `/etudiant/espace` | `SpaceControllerTest` |
| `/login` | GET | public | Login form | 200 | browser |
| `/login` | POST | public | Authenticate, redirect by role | 302 → role home | browser (admin/teacher/student) |
| `/login` (bad password) | POST | public | Stay with error | 302 `/login?error` | `AuthSecurityTest` |
| `/register` | GET/POST | public | Create student/teacher; ADMIN refused | 200 / 302 `/login?inscription=ok` | `AuthSecurityTest` |
| `/admin` | GET | ADMIN | Dashboard KPIs + 5 charts | 200, 8 KPI cards, 5 canvases drawn | browser |
| `/admin` | GET | ENSEIGNANT/ETUDIANT | Forbidden | 403 | browser + tests |
| `/admin/analytics` | GET | ADMIN | 5 charts + 3 breakdown tables + attention list | 200, charts drawn, 3 tables | browser |
| `/etudiants` | GET | ADMIN | Student list + search | 200 | browser |
| `/etudiants/new` | GET/POST | ADMIN | Create student | 200 / redirect | browser; `EtudiantServiceTest` |
| `/etudiants/{id}` | GET | ADMIN, owner ETUDIANT | Student space; other student forbidden | 200 admin/owner; 403 other | browser + `SpaceControllerTest` |
| `/etudiants/{id}/edit` | GET/POST | ADMIN | Edit student | 200 / redirect | browser |
| `/etudiants/{id}/delete` | POST | ADMIN | Delete (blocked if stage) | redirect + flash | `EtudiantServiceTest` |
| `/etudiants/{id}/avancement` | POST | ADMIN, owner ETUDIANT | Declare progress 0–100 | redirect + persisted | browser (72% saved) |
| `/etudiants/{id}/livrables` | POST | ADMIN, owner ETUDIANT | Submit deliverable | redirect + persisted | `EtudiantMvcControllerTest` |
| `/enseignants` | GET | ADMIN | Teacher list + search | 200 | browser |
| `/enseignants/new` | GET/POST | ADMIN | Create teacher | 200 / redirect | browser |
| `/enseignants/{id}` | GET | ADMIN | Teacher detail + students | 200 | browser + `SpaceControllerTest` |
| `/enseignants/{id}/edit` | GET/POST | ADMIN | Edit teacher | 200 / redirect | browser |
| `/enseignants/{id}/delete` | POST | ADMIN | Delete (guarded) | redirect + flash | `EnseignantServiceTest` |
| `/entreprises` | GET | ADMIN | Company list | 200 | browser |
| `/entreprises/new` | GET/POST | ADMIN | Create company | 200 / redirect | browser |
| `/entreprises/{id}/edit` | GET/POST | ADMIN | Edit company | 200 / redirect | browser |
| `/entreprises/{id}/delete` | POST | ADMIN | Delete (blocked if stages) | redirect + flash | `EntrepriseServiceTest` |
| `/stages` | GET | ADMIN, ENSEIGNANT | List with `statut`/`sujet` filters | 200 | browser |
| `/stages/new` | GET/POST | ADMIN | Create internship | 200 / redirect | browser |
| `/stages/{id}` | GET | ADMIN, owner ENSEIGNANT | Follow-up page; other teacher 403 | 200 / 403 | browser + `StageMvcControllerTest` |
| `/stages/{id}/edit` | GET/POST | ADMIN | Edit internship | 200 / redirect | browser |
| `/stages/{id}/reunions` | POST | ADMIN, owner ENSEIGNANT | Add meeting (validated) | redirect + persisted | `StageMvcControllerTest` |
| `/stages/{id}/reunions/{rid}/delete` | POST | ADMIN, owner ENSEIGNANT | Delete only if reunion ∈ stage | redirect, foreign reunion protected | new regression test |
| `/stages/{id}/observations` | POST | ADMIN, owner ENSEIGNANT | Add observation, author forced | redirect + persisted | `StageMvcControllerTest` |
| `/stages/{id}/etapes` | POST | ADMIN, owner ENSEIGNANT | Add step | redirect + persisted | `StageMvcControllerTest` |
| `/stages/{id}/etapes/{eid}/valider` | POST | ADMIN, owner ENSEIGNANT | Validate only if step ∈ stage | redirect + persisted | manual + ownership check |
| `/stages/{id}/livrables` | POST | ADMIN | Add deliverable | redirect | existing tests |
| `/enseignant/espace` | GET | ENSEIGNANT | Scoped dashboard, 5 KPIs, 4 charts, students, pending steps | 200, charts drawn | browser |
| `/enseignant/{id}` | GET | ADMIN | View a teacher space | 200 | `SpaceControllerTest` |
| `/enseignant/analytics` | GET | ENSEIGNANT | Scoped analytics | 200, 4 charts, 2 rows | browser |
| `/etudiant/espace` | GET | ETUDIANT | Dashboard (4 KPIs, timeline, history chart) | 200, timeline 3, chart drawn | browser |
| `/etudiant/stage` | GET | ETUDIANT | Internship details + step timeline | 200 | browser |
| `/etudiant/avancement` | GET | ETUDIANT | History + declaration form | 200 (was 500 — fixed) | browser |
| `/etudiant/livrables` | GET | ETUDIANT | Deliverables + form | 200 | browser |
| `/etudiant/reunions` | GET | ETUDIANT | Meetings history | 200 | browser |
| `/etudiant/observations` | GET | ETUDIANT | Supervisor feedback | 200 | browser |
| `/etudiant/profil` | GET | ETUDIANT | Profile info | 200 | browser |
| `/csr/index.html` | GET | ADMIN | CSR page (fetch calls) | 200 | browser |
| `/api/statistiques` | GET | ADMIN | Global stats JSON | 200 | browser + tests |
| `/api/statistiques/admin` | GET | ADMIN | Alias of global stats | 200 | browser |
| `/api/statistiques/enseignant` | GET | ENSEIGNANT (own), ADMIN (any) | Scoped teacher stats | 200 own; 403 cross | browser + `StatistiquesApiSecurityTest` |
| `/api/statistiques/etudiant` | GET | ETUDIANT (own), ADMIN (any) | Scoped student stats | 200 own; 403 cross | browser |
| `/api/etudiants` … `/api/avancements` | GET/POST/PUT/DELETE | ADMIN | REST CRUD, RFC 7807 errors | 200/201/204/400/404/409/403 | existing matrix (README §13) |

## Bugs found while validating pages (all fixed in this pass)

1. **Application/tests failed to boot** — MariaDB `getSQLKeywords` → dialect failure.
   Fixed by MariaDB Connector/J + explicit dialect.
2. **`/etudiant/avancement` returned 500** — Thymeleaf `#lists.reverse` does not exist
   in this Thymeleaf build. Replaced with direct chronological iteration.
3. **IDOR on `/stages/{id}/reunions/{rid}/delete` and `…/etapes/{eid}/valider`** —
   sub-resource ownership was not checked. Fixed with `appartientAuStage` + regression test.
4. **`StatistiquesEnseignantDto` NPE** — primitive `int` received null `dernier` when a
   student had no declaration. Changed to `Integer`.
5. **`favicon.ico` 404 console error** — added `/static/favicon.svg` + `<link rel="icon">`.

## Responsive / accessibility spot-checks

- Desktop (1280/1440/1920): sidebar + charts render, no horizontal overflow observed.
- Mobile (390/360): KPI grid collapses to 2 columns, sidebar becomes off-canvas
  (`.sidebar-open`), tables scroll inside `.table-responsive`.
- `prefers-reduced-motion`: GSAP/Lenis and Chart animations disabled (checked in CSS/JS).
- Focus outlines via `:focus-visible`; semantic `<table>`, `<label>`, `<button>`;
  SVG icons marked `aria-hidden`; charts have `role="img"` + `aria-label`.
