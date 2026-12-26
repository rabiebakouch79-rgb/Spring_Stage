# Architecture — Spring_Stage

> Source material for the academic report (target 15–20 pages). Diagrams are provided
> as Mermaid source (renderable on GitHub / VS Code). The final formatted PDF is a
> separate deliverable and is **not** produced here.

## 1. Introduction and requirements

The system manages university internships: students, supervising teachers, host
companies, internships and their follow-up (meetings, observations, progression steps,
deliverables, progress declarations). Three roles: **ADMIN**, **ENSEIGNANT**,
**ETUDIANT**. Two interfaces: **SSR** (Spring MVC + Thymeleaf) and **CSR** (REST +
JavaScript `fetch`). Session authentication (Spring Security), MySQL/MariaDB, Docker.

## 2. Logical architecture (layers)

| Layer | Package | Responsibility |
|---|---|---|
| Presentation SSR | `controller.web`, `templates/` | HTTP, binding, model, views |
| Presentation REST | `controller.rest`, `dto` | JSON contracts |
| Business | `service`, `service.impl` | Rules, transactions |
| Persistence | `repository` | Spring Data JPA queries |
| Domain | `model` | Entities, enums, derived invariants |
| Cross-cutting | `exception`, `config` | Errors, security, demo data |

```mermaid
flowchart TD
  Browser[Browser] -->|SSR| Web[controller.web]
  Browser -->|CSR fetch| Rest[controller.rest]
  Web --> Svc[service.impl]
  Rest --> Svc
  Svc --> Repo[repository]
  Repo --> DB[(MySQL / MariaDB)]
  Web --> Templates[Thymeleaf]
  Rest --> DTO[dto records]
```

## 3. Package diagram

```mermaid
flowchart LR
  subgraph tn.iit.stages
    model
    repository
    service
    service.impl
    dto
    controller.web
    controller.rest
    exception
    config
  end
  controller.web --> service
  controller.rest --> service
  controller.rest --> dto
  service.impl --> repository
  service.impl --> model
  repository --> model
  config --> repository
  exception -.-> controller.rest
```

## 4. Class diagrams by layer (key classes)

### Domain
```mermaid
classDiagram
  class Personne { <<MappedSuperclass>> -id -nom -prenom -email -telephone }
  class Etudiant { -numeroEtudiant -filiere -niveau -engEncadrant -stage }
  class Enseignant { -grade -specialite -etudiants }
  class Stage { -sujet -dateDebut -dateFin -statut -entreprise -etudiant +getAvancement() }
  class EtapeProgression { -titre -ordre -statut -dateValidation -valideePar }
  class Reunion { -dateReunion -objet -compteRendu }
  class Observation { -dateObservation -contenu -type -auteur }
  class Livrable { -titre -url -dateDepot }
  class DeclarationAvancement { -dateDeclaration -pourcentage -commentaire }
  class Entreprise { -raisonSociale -secteur -stages }
  class Utilisateur { -email -motDePasse -role -actif }
  Personne <|-- Etudiant
  Personne <|-- Enseignant
  Entreprise "1" --> "*" Stage
  Etudiant "1" -- "0..1" Stage
  Enseignant "1" --> "*" Etudiant : encadrant
  Stage "1" --> "*" Reunion
  Stage "1" --> "*" Observation
  Stage "1" --> "*" EtapeProgression
  Stage "1" --> "*" Livrable
  Stage "1" --> "*" DeclarationAvancement
  Utilisateur "1" -- "0..1" Etudiant
  Utilisateur "1" -- "0..1" Enseignant
```

### Business / statistics
```mermaid
classDiagram
  class StageService
  class EtudiantService
  class EnseignantService
  class EntrepriseService
  class EtapeProgressionService
  class StatistiquesService { +admin() +enseignant(id) +etudiant(id) }
  class StageServiceImpl
  class StatistiquesServiceImpl
  StageService <|.. StageServiceImpl
  StatistiquesService <|.. StatistiquesServiceImpl
```

### Web / REST
```mermaid
classDiagram
  class HomeController
  class EtudiantMvcController
  class EnseignantMvcController
  class StageMvcController
  class EntrepriseMvcController
  class EnseignantSpaceController
  class EtudiantSpaceController
  class StatistiqueRestController
  class EtudiantRestController
```

## 5. Deployment diagram

```mermaid
flowchart LR
  User[User browser] -->|HTTP :8080| App[Spring Boot app\nTomcat embedded]
  App -->|JDBC :3306| MySQL[(MySQL 8.4 container)]
  subgraph Docker Compose
    App
    MySQL
  end
  App --- Vol[(mysql-data volume)]
  MySQL --- Vol
```

## 6. Sequence diagram — SSR (validate a progression step)

```mermaid
sequenceDiagram
  actor T as Enseignant
  participant C as StageMvcController
  participant S as EtapeProgressionService
  participant R as EtapeProgressionRepository
  participant DB as MySQL
  T->>C: POST /stages/{id}/etapes/{eid}/valider
  C->>C: verifierAccesStage(id) (ownership)
  C->>C: appartientAuStage(id, eid)
  C->>S: valider(eid, enseignantId)
  S->>R: findById(eid)
  R->>DB: SELECT ...
  S->>R: save(etape VALIDEE)
  R->>DB: UPDATE ...
  C-->>T: 302 /stages/{id} + flash
```

## 7. Sequence diagram — CSR (load admin statistics)

```mermaid
sequenceDiagram
  participant Page as CSR / dashboard JS
  participant API as StatistiqueRestController
  participant S as StatistiquesService
  participant Repo as Repositories
  participant DB as MySQL
  Page->>API: GET /api/statistiques (session cookie)
  API->>S: admin()
  S->>Repo: counts / aggregates
  Repo->>DB: SELECT count/group by ...
  S-->>API: StatistiquesDto (JSON)
  API-->>Page: 200 application/json
  Page->>Page: render KPI + Chart.js
```

## 8. REST endpoints (summary)

| Resource | Endpoints |
|---|---|
| Students | `GET/POST /api/etudiants`, `GET/PUT/DELETE /api/etudiants/{id}`, `GET /api/etudiants/encadrant/{id}`, `PUT /api/etudiants/{id}/encadrant/{enseignantId}` |
| Teachers | `GET/POST /api/enseignants`, `GET/PUT/DELETE /api/enseignants/{id}` |
| Companies | `GET/POST /api/entreprises`, `GET/PUT/DELETE /api/entreprises/{id}` |
| Internships | `GET/POST /api/stages`, `GET/PUT/DELETE /api/stages/{id}` |
| Meetings | `GET/POST /api/reunions`, `PUT/DELETE /api/reunions/{id}` |
| Observations | `GET/POST /api/observations`, `DELETE /api/observations/{id}` |
| Steps | `GET/POST /api/etapes`, `PUT /api/etapes/{id}/valider`, `DELETE /api/etapes/{id}` |
| Deliverables | `GET/POST /api/livrables`, `DELETE /api/livrables/{id}` |
| Progress | `GET/POST /api/avancements`, `DELETE /api/avancements/{id}` |
| Statistics | `GET /api/statistiques[/admin]`, `GET /api/statistiques/enseignant`, `GET /api/statistiques/etudiant` |

Errors use RFC 7807 `ProblemDetail` (400 validation, 404 missing, 409 business rule).

## 9. Persistence and relationships

- `Personne` is a `@MappedSuperclass`; `Etudiant`/`Enseignant` duplicate person columns.
- `Entreprise 1—N Stage` (`@ManyToOne`).
- `Etudiant 1—1 Stage` (`@OneToOne`, unique `etudiant_id`): one internship per student.
- `Enseignant 1—N Etudiant` (supervisor, `@ManyToOne`).
- `Stage 1—N` meeting/observation/step/deliverable/declaration with
  `cascade=ALL, orphanRemoval=true` and `@OrderBy`.
- `Utilisateur` links a login account to an optional student/teacher profile.

Statistics use SQL aggregation (`count`, `group by`, `avg`) for counts, workload and
time series; progress buckets and attention lists are derived from loaded entities
(acceptable at the academic scale; a fetch-join/DTO optimization is a future step).

## 10. Validation and exception handling

- Bean Validation on entities (forms) and DTOs (REST): `@NotBlank`, `@Email`,
  `@NotNull`, `@Min/@Max`, `@Size`.
- Business rules in `service.impl` throw `BusinessException` (→409 REST) or
  `ResourceNotFoundException` (→404).
- `ApiExceptionHandler` (`@RestControllerAdvice`) returns `ProblemDetail`.
- SSR errors surface as flash messages; security denials as HTTP 403.

## 11. GitHub collaboration

- Long-lived branches: `main`, plus feature branches (`copilot/platform-redesign`).
- Pull requests with review; no direct pushes to `main`.
- `.gitignore` / `.gitattributes`; CI workflow proposed (see §12).

## 12. Testing strategy and results

- Unit (Mockito), repository (`@DataJpaTest`), MVC (`MockMvc`), security, REST slices.
- `mvn clean test` → **64 tests, 0 failures** (see `docs/TEST_REPORT.md`).
- Browser validation via Playwright on a live instance (admin/teacher/student journeys).
- GitHub Actions workflow provided at `.github/workflows/ci.yml` (MySQL service);
  **not executed in this environment**.

## 13. Docker configuration

- `Dockerfile`: multi-stage (`maven:3.9-eclipse-temurin-21` build → `eclipse-temurin:21-jre`).
- `docker-compose.yml`: `mysql:8.4` (healthcheck + volume) and the app (`SPRING_PROFILES_ACTIVE=docker`).
- `.env.example` documents configurable variables. Docker runtime was **not** verified here.
