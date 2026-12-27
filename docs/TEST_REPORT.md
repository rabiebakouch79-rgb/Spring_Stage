# Test Report

> Executed on 2026-12-26 against MariaDB 13.1.2 (`localhost:3306`).
> Commands: `mvn clean test`, then `mvn clean package` (online; see note).

## Result

```
mvn clean test  →  Tests run: 64, Failures: 0, Errors: 0, Skipped: 0
mvn clean package → BUILD SUCCESS (executable jar produced)
```

> Note: `mvn -o package` failed once with a corrupt local maven-jar-plugin cache
> (`org.codehaus.plexus.archiver.FileSet`), unrelated to the code. The online
> build succeeded. `mvn -o test` works.

## Detail by class

| Test class | Tests | Result |
|---|---|---|
| StageManagementApplicationTests | 1 | OK |
| StageRepositoryTest | 1 | OK |
| EtudiantServiceTest | 2 | OK |
| StageServiceTest | 6 | OK |
| EnseignantServiceTest | 6 | OK |
| EntrepriseServiceTest | 2 | OK |
| EtapeProgressionServiceTest | 5 | OK |
| DeclarationAvancementServiceTest | 2 | OK |
| InscriptionServiceTest | 4 | OK |
| StageRestControllerTest | 4 | OK |
| EmailUniciteApiTest | 4 | OK |
| EtudiantMvcControllerTest | 2 | OK |
| SpaceControllerTest | 8 | OK |
| StageMvcControllerTest | 5 | OK |
| AuthSecurityTest | 4 | OK |
| **StatistiquesServiceTest (new)** | 3 | OK |
| **StatistiquesApiSecurityTest (new)** | 5 | OK |
| **Total** | **64** | **OK** |

## New tests added in this pass

- `StatistiquesServiceTest` (unit / Mockito):
  - admin KPIs, validation rate, progress buckets, teacher workload, attention list;
  - teacher statistics limited to assigned students;
  - student history from real declarations and last declared percentage.
- `StatistiquesApiSecurityTest` (MockMvc / Spring Security):
  - anonymous → redirect; student → 403 on admin API;
  - admin can read global and per-teacher stats;
  - teacher cannot read another teacher's scoped stats.
- `StageMvcControllerTest.unEnseignantNePeutPasSupprimerUneReunionDUnAutreStage`
  (IDOR regression).
- `SpaceControllerTest.etudiantEstRedirigEVersSaFicheEtNeVoitPasLesAutres`
  updated to assert the new dashboard (200 + content) while keeping cross-student
  403 checks.

## Browser-level validation (Playwright, live app on :8099)

| Journey | Steps | Result |
|---|---|---|
| Admin | login → /admin (8 KPIs, 5 charts) → /admin/analytics (5 charts, 3 tables) → CRUD pages (all 200) → /csr | PASS |
| Teacher | login → /enseignant/espace (5 KPIs, 4 charts) → /enseignant/analytics (4 charts, 2 rows) → /admin = 403 → cross teacher stats = 403 | PASS |
| Student | login → /etudiant/espace (4 KPIs, timeline, history chart) → all sub-pages 200 → submit 72% declaration (persisted, success flash) → cross student = 403, admin = 403 | PASS |

- No JavaScript console errors other than deliberate 403 probes and the (now fixed)
  favicon 404.
- Charts rendered with Chart.js 4.4.1 (verified `Chart.getChart(canvas)` drawn).

## Not executed

- `docker compose up --build` — Docker CLI unavailable in this environment.
- Generated PDF report and demonstration video — not produced.
- A committed Playwright test suite — browser checks were run interactively via MCP,
  not persisted as CI tests.

---

## Release-2612 delta — test run (2026-12-26)

```
mvn clean verify  →  Tests run: 74, Failures: 0, Errors: 0, Skipped: 0
                  →  executable jar produced
```

New tests added in this pass:

| Test class | Tests | Purpose |
|---|---|---|
| LivrableServiceTest | 3 | deliverable review lifecycle (reviewer/date/feedback, guards) |
| AdminAssignmentsControllerTest | 3 | assignment persistence + audit event + access control |
| AdminActivitiesControllerTest | 2 | audit persistence/display + student forbidden |
| StageMvcControllerTest (+2) | +2 | teacher stage-list scoping; deliverable review endpoint |
| SpaceControllerTest (+render) | +0 | validation centre renders for teacher |

Total suite: **74 tests, 0 failures, 0 errors** (was 64).

Not executed here: Docker runtime (CLI unavailable), committed Playwright suite
(browser checks are interactive), notifications/meetings/reports (not implemented yet).

## Release-2612 delta 2 - reunions + notifications (2026-12-26)

- `mvn clean test` -> **84 tests, 0 failures, 0 errors** (23 classes).
- New tests: EnseignantReunionControllerTest (3), NotificationServiceTest (4),
  NotificationControllerTest (3). The observation MVC test now also asserts that a
  real notification is generated for the student.
- `mvn clean verify` should be re-run before release (was green at 77 tests earlier;
  the suite grew to 84 with the meeting/notification tests).
