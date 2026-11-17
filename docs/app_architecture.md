# Application Architecture

Version: 0.1 — 2026-11-05  
Status: implemented question 5 proof-of-concept architecture; see the q5 pattern map for concrete representation choices. Requirements: [SRS.md](SRS.md).

## 1. Architectural decision

For exercises 1–6, use one modular Spring Boot application, one Angular application, one MySQL database, and local CV storage. Keep modules understandable rather than introducing services, gateways, brokers, caches, or an identity server. Later coursework requires microservices; that future constraint motivates clear notification boundaries now, not premature distributed infrastructure.

```mermaid
flowchart LR
    UI[Angular browser UI] -->|HTTP JSON / multipart| API[Spring Boot REST API]
    API --> AUTH[Identity and authorization]
    API --> CORE[Company / jobs / applications / interviews]
    CORE --> DB[(MySQL)]
    CORE --> FILES[Private local CV storage]
    CORE --> EVENTS[In-process recruitment events]
    EVENTS --> NOTIFY[Notification observers]
    TIMER[Reminder scheduler] --> NOTIFY
    NOTIFY --> DB
```

This overview is explanatory; it does not replace the required formal UML component/deployment diagrams.

## 2. Repository layout

```text
project/
  docs/
    SRS.md
    app_architecture.md
    implementation_master_plan.md
    progrss_check_points.md
  part1-6/
    answers/                    # exercise answers to be authored
    diagrams/                   # UML source and rendered exports
    evidence/                   # selected test/demo evidence
  part7-9/                      # later stage
  web_app/
    backend/                    # Spring Boot, Maven wrapper, tests, migrations
    frontend/                   # Angular, package lock, UI
    README.md                   # reproducible run instructions
```

Only the baseline documents and existing directories are present initially; this tree includes planned artifacts.

## 3. Backend organization

Use package-by-feature under a single base package chosen during scaffolding. Each module contains controllers/DTOs, application services, domain types and repository interfaces as needed; avoid ceremonial layers for classes with no behavior.

| Module | Responsibility | Main types |
| --- | --- | --- |
| identity | Registration, login/logout, current user, password hashing | User, AuthController, IdentityService |
| company | Recruiter profiles, company membership/profile | Company, RecruiterProfile, CompanyService |
| candidates | Candidate details and CV storage/access | CandidateProfile, CvDocument, CandidateService, CvStorageService |
| jobs | Draft/publication/closure, filtering and sorting | JobPosting, JobService, JobPostingBuilder, JobSortStrategy |
| applications | Submission, validation, statuses, history | JobApplication, ApplicationService, ApplicationValidationHandler, ApplicationStatusHistory |
| interviews | Scheduling, feedback, cancellation, reminder eligibility | Interview, InterviewService |
| notifications | Event subscribers, notification inbox, reminders | RecruitmentEventPublisher, RecruitmentObserver, NotificationService, Notification, InterviewReminderScheduler |
| shared | Small common errors, clock/configuration | ApiExceptionHandler, Clock configuration |

Controllers translate HTTP, services implement use cases/transactions, repositories persist data, and domain objects/rules enforce state validity. Authorization derives the actor from the authenticated principal. Do not accept a trusted actor ID from a form. Use response DTOs, particularly separate candidate/recruiter interview views.

## 4. Four explicit pattern implementations

### Builder — job creation

`JobPostingBuilder` provides named construction methods and `build()` for required/optional posting fields. `JobService.createDraft()` uses it to create a `JobPosting`. Keep an explicit Java implementation for teaching purposes. Publication validates a complete posting independently; Builder is neither authorization nor a substitute for validation. JPA's required construction mechanism can coexist with the application-level builder.

### Strategy — job ordering

`JobSortStrategy` exposes an ordering operation implemented by `NewestFirstSortStrategy` and `DeadlineSoonestSortStrategy`. `JobService.search()` filters available postings and delegates ordering based on a validated `NEWEST`/`DEADLINE` choice. Use publication time or deadline respectively, then ID as a deterministic tie-breaker. For the small demonstration dataset, sorting a filtered list in memory is acceptable. If pagination is added, sort the whole filtered result before slicing; never sort only one database page.

### Chain of Responsibility — application eligibility

`ApplicationValidationHandler` holds a next-handler reference and handles an `ApplicationSubmissionContext`. Concrete chain:

1. `ProfileCompleteHandler`: required profile fields and accessible current CV exist.
2. `JobOpenHandler`: published job and strictly future deadline.
3. `DuplicateApplicationHandler`: no previous application by this candidate to this job.

Each handler either raises a business error or forwards to the next. `ApplicationService.submit()` runs the chain inside its transaction, persists a snapshot/application/history, and publishes an event. Authentication precedes the chain. A database unique constraint still handles racing duplicate submissions; translate its failure to a conflict response.

### Observer — in-app notifications

Use explicit `RecruitmentEventPublisher.subscribe()/unsubscribe()/publish()` and a `RecruitmentObserver.onEvent()` interface. Register `RecruiterNotificationObserver` and `CandidateNotificationObserver` at startup; each handles only relevant event types and recipients. This gives visible participants in Java/UML rather than relying only on hidden framework behavior.

Event examples: `ApplicationSubmitted`, `ApplicationStatusChanged`, `InterviewScheduled`, `InterviewRescheduled`, `InterviewCancelled`. Include IDs and required display values, not CV contents or credentials. Events are internal objects, not a broker or a microservices claim.

Dispatch only after the business transaction commits. Observer notification writes use a separate transaction and do not access detached lazy entities. If a notification fails, keep the already committed business action successful, record the failure, and document that this local proof of concept has no durable replay guarantee. During normal-operation acceptance, notifications must work. A transactional outbox is reserved for the distributed architecture discussion/later stage, not required now.

The reminder scheduler uses `NotificationService` directly with an explicit uniqueness key; there is no need to force every operation through every pattern.

## 5. Data model

| Table / entity | Key data and relationships |
| --- | --- |
| users / User | ID, normalized unique email, password hash, name, role. |
| candidate_profiles / CandidateProfile | Unique user FK, summary, skills, education, experience, current CV FK. |
| companies / Company | ID, name, description, location, website, join-code hash. |
| recruiter_profiles / RecruiterProfile | Unique user FK, nullable company FK before joining. |
| cv_documents / CvDocument | Candidate FK, generated storage key, original name, size, uploaded time. |
| job_postings / JobPosting | Company/recruiter FKs, fields, publication status/time, deadline, version. |
| applications / JobApplication | Candidate/job/CV FKs, submitted profile snapshot, cover letter, status, time, version; unique candidate/job. |
| application_status_history / ApplicationStatusHistory | Application FK, old/new status, actor FK, timestamp, optional reason. |
| interviews / Interview | Application/recruiter FKs, UTC start/end, display zone, mode/details, status, private feedback, schedule version, entity version. |
| notifications / Notification | Recipient FK, event/type, message, target ID/type, created/read time, optional reminder key. |

Use migrations, UTC instants, foreign keys, and indexes on search/ownership lookup fields. Database name and credentials are configuration, not committed secrets. Keep storage metadata in MySQL and PDF bytes on disk. No hard deletion of referenced business records in the first version.

Reminder uniqueness: `(recipient_id, interview_id, schedule_version, reminder_type)` for reminder records. For ordinary events, use an event ID plus recipient as a deduplication key if retrying delivery is introduced. Do not claim exactly-once event processing.

## 6. HTTP and authentication design

Proposed API prefix: `/api`. Establish a consistent contract before frontend integration.

| Routes | Purpose |
| --- | --- |
| `/auth/register`, `/auth/login`, `/auth/logout`, `/auth/me`, `/auth/csrf` | Identity/session/CSRF token. |
| `/candidate/profile`, `/candidate/cv`, `/cv/{id}/download` | Own profile/upload and authorized document access. |
| `/companies`, `/companies/join`, `/company` | Create/join and read/update own company. |
| `/jobs`, `/jobs/{id}` | Public available listing/details; authorized draft/create/edit operations. |
| `/jobs/{id}/publish`, `/jobs/{id}/close`, `/company/jobs` | Company posting lifecycle and private management listing. |
| `/jobs/{id}/applications`, `/applications/mine`, `/company/applications` | Submission and authorized listings. |
| `/applications/{id}`, `/applications/{id}/status`, `/applications/{id}/withdraw` | Detail and permitted transitions. |
| `/applications/{id}/interviews`, `/interviews/{id}`, `/interviews/mine` | Schedule/update and candidate interview listing. |
| `/notifications`, `/notifications/unread-count`, `/notifications/{id}/read` | Own inbox. |

Use GET for reads, POST for creation/actions and PATCH/PUT for edits as finalized in the API contract. Return 201 for creation, 400 for malformed/invalid input, 401 unauthenticated, 403 forbidden, 404 absent or deliberately hidden resources, 409 duplicate/stale/invalid-state conflicts, 413 oversized upload, and 415 unsupported file type. Standard error fields: code, message, fieldErrors, timestamp; no stack traces.

Default authentication: Spring Security server-side session cookie with hashed passwords. Angular uses a same-origin development proxy and sends a CSRF token for modifying requests. Obtain/refresh the token around login/logout as required by the chosen framework configuration. Set HttpOnly on the session cookie; use Secure when running HTTPS. Avoid introducing JWT/token-refresh complexity for the local school version.

## 7. Frontend

Selected visual direction: **Executive Navy**, selected by the user on 2026-11-09, replacing Atelier Edition. [frontend_design.md](frontend_design.md) defines the reference, palette, typography and layout mapping; apply it consistently to all Angular screens.

Organize by feature with shared layout/form controls. Prefer native Angular forms and a small coherent styling system. Planned screens:

- Public jobs list with filters/sort; job and company details.
- Registration/login; company create/join onboarding for recruiters.
- Candidate profile with PDF upload; own applications, history, and interview details.
- Recruiter company profile; job list/editor; applicant list/detail with permitted status actions; interview form/feedback.
- Shared notification inbox/unread indicator.

Never show recruiter feedback or company join codes to candidates. Display only actions currently allowed, while the backend independently rechecks them. Fetch persisted data after mutations and show useful validation/loading/empty states. Poll notifications simply while signed in; no WebSocket requirement.

## 8. Transaction and failure boundaries

- Application submission: eligibility, snapshot, application and initial history are one database transaction; notify after commit.
- Status change: lock/version check, transition, history, and any cancellation of scheduled interviews are one transaction; then notify.
- Scheduling/rescheduling: check ownership, application stage, dates and version, persist, then notify. Moving to INTERVIEW and scheduling are two requests/transactions; a failed schedule leaves the application at INTERVIEW.
- PDF upload: validate, write a generated file, persist metadata/update profile pointer; remove a newly written file if persistence fails. Cross-resource atomicity is not claimed. Existing submitted CV references remain valid.
- Reminder task: inspect eligible interviews, recheck current schedule/status, and insert uniquely keyed notifications transactionally. An already recorded reminder is skipped.
- Inject a clock for deterministic deadline/reminder checks. Use optimistic locking for stale user updates; keep lock ordering consistent for application/interview operations.
- Scheduling must participate in concurrency control on the parent application (for example, an application version increment/check or a shared locking protocol). Otherwise a concurrent terminal transition could miss a newly inserted interview. The question 4 sequence explicitly requires this check; finalize the concrete JPA mechanism during implementation.

## 9. Exercise 6 alternatives

Completed evaluation and six UML diagrams: [question_6.pdf](../part1-6/q6/question_6.pdf), with [editable answer and exports](../part1-6/q6/README.md). For the REST proposal, Recruitment Service retains authoritative interview/reminder eligibility; Notification Service owns inbox and reminder delivery. For the event-driven proposal, a consumer schedule projection supports reminders with explicitly acknowledged eventual-consistency limitations. These are evaluated alternatives, not deployed services.

| Style | Structure/data flow | Pros for this project | Cons for this project |
| --- | --- | --- | --- |
| Modular monolith | Angular → Spring Boot feature modules → shared MySQL/private disk; local events for notifications. | Few moving parts, easy local transactions/debugging, suitable demonstration scope. | Joint deployment/scaling; discipline needed to preserve module boundaries. |
| REST-centric microservices | Recruitment service owns identity, companies, profiles, jobs, applications, interviews/CVs; notification service owns inbox/reminders. Recruitment calls an authenticated notification API; notification service stores its own MySQL data. Angular notification access is routed through an authenticated backend boundary. | Meets later independent-service requirement; separate notification deployment. | HTTP failures, retries, internal authentication, eventual consistency; no shared-table queries. |
| Distributed event-driven | Recruitment commits business data plus outbox; relay → RabbitMQ → notification consumer and its own data store; scheduler uses received interview updates. | Decouples delivery, buffers events, supports independent consumers/retries. | Broker/outbox/idempotency/versioning overhead; stale schedules must be handled; harder debugging. |

Microservices and event-driven are compatible concepts. Here the comparison distinguishes synchronous REST-centric integration from asynchronous broker-centric integration. For the event-driven alternative, consumers must ignore stale interview schedule versions and handle cancellation before sending reminders.

The six component/deployment diagrams in q6 show runtime nodes, deployable artifacts, owned stores, protocols and data flow, including CV and identity boundaries. They supplement the overview above; q6 distinguishes the current topology from proposed distributed deployments.

Recommendation: modular monolith for current first-stage scope. The final coursework must nevertheless implement microservices for exercise 7 and messaging for exercise 8; extraction is later work. No production scalability claim is needed.

## 10. References and unresolved implementation details

Pattern definitions used during selection: [Builder](https://refactoring.guru/design-patterns/builder), [Strategy](https://refactoring.guru/design-patterns/strategy), [Observer](https://refactoring.guru/design-patterns/observer), [Chain of Responsibility](https://refactoring.guru/design-patterns/chain-of-responsibility). The user's taught examples govern the expected teaching scope.

Verify exact dependency versions, installed tooling, Spring session/CSRF configuration, and PDF parsing library against official documentation during scaffolding. No version-dependent implementation claim is made here. The company join-code flow remains a documented default rather than an explicitly confirmed user choice.
