# Question 5 — Detailed Implementation Plan

Version 1.0 · 2026-11-05 · Execution status: question 5 proof of concept completed; see progress log and q5 evidence. The plan below remains the execution baseline.

## 1. Purpose, authority and completion target

Implement the four selected design patterns in Java, based on the integrated class diagram and the two sequence diagrams. Deliver a working, locally runnable Spring Boot/Angular/MySQL school project covering the agreed core features. Question 5 in the assignment allows a proof of concept; our agreed scope is a small connected application, not an enterprise platform.

This is the detailed execution companion to [implementation_master_plan.md](implementation_master_plan.md), not a replacement for it. Behavior follows [SRS.md](SRS.md); structure follows [app_architecture.md](app_architecture.md); completed steps and checks go in [progrss_check_points.md](progrss_check_points.md). In a conflict, explicit user instructions take precedence. Record and resolve an actual source conflict before implementing the affected behavior; never silently narrow the scope.

Baseline academic artifacts:

- [Question 1](../part1-6/q1/question_1.md) and its PDF: Builder, Strategy, Observer, Chain of Responsibility.
- [Question 2](../part1-6/q2/question_2.md) and its PDF: concrete problems, participants and tradeoffs.
- [Question 3](../part1-6/q3/question_3.md), [class source](../part1-6/q3/class_diagram.puml), standalone diagram PDF/SVG, and full answer PDF: one integrated design.
- [Question 4](../part1-6/q4/question_4.md), [submission sequence](../part1-6/q4/sequence_apply.puml), [interview sequence](../part1-6/q4/sequence_interview.puml), matching vector exports and answer PDF.
- [Original assignment](../SDT%20Project%20Details.pdf), project 5 on pages 10–11.

The preliminary `part1-6/PROJECT_UNDERSTANDING.md` is historical context. The four baseline documents and this plan govern ongoing work. Preserve question 1–4 files during planning. Implementation must realize their design rather than remove features to match incomplete code. Their grouped boundary abstractions are explicitly permitted to expand into feature controllers and entity repositories.

## 2. Settled scope and decisions

| Decision | Implementation commitment |
| --- | --- |
| Technology | Spring Boot Java, Angular, MySQL; all UI/messages/documentation in English. |
| Architecture | One modular backend process, one frontend, one project database and private local PDF storage. |
| Authentication | Candidate/recruiter registration and session-based login/logout; CSRF protection. No JWT/refresh-token system. |
| Membership | Keep the recruiter join-code flow. One company per recruiter, multiple recruiters per company, equal recruiter permissions. |
| Applications | Lifetime unique candidate/job; SUBMITTED → SCREENING → INTERVIEW → OFFERED → HIRED; rejection/withdrawal before terminal status; no candidate offer-acceptance workflow. |
| CV | PDF required to apply; at most 5 MiB; preserve submitted document references after profile replacement. |
| Interviews | Future start for scheduling/rescheduling, end after start, explicit zone, private recruiter feedback. |
| Reminders | In-app, within 24 hours before start, checked every minute while backend runs; deduplicate per schedule version. |
| Notifications | In-app only; no actual or simulated email. |
| MySQL | Existing local server, new project-only database. Separate project-only test database. Do not modify unrelated databases/users. |
| Later exercises | No microservice split, broker, Docker deliverable, Postman submission collection or CI/CD implementation in this plan. |

The user explicitly retained the join-code flow after retracting a mistaken removal instruction. No requirement was removed because of that instruction. Application/CV/interview defaults and use of the existing MySQL server were confirmed. Deadline, team size and final course submission packaging remain deferred; they do not prevent implementation.

Concrete choices below fill technical gaps left by design-level UML. They are implementation decisions, not additional claims about the assignment. Product label: **Recruitment Platform**. Simple responsive interface with a consistent header, cards/tables, forms and status badges; no animation or design-system project.

## 3. Organization and dependency gate

```text
project/
  docs/                                  # specifications, plans and progress
    question_5_implementation_plan.md
  part1-6/
    q1/ ... q4/                          # existing answers/design sources
    q5/                                  # future question 5 report and evidence
      question_5.md
      question_5.pdf
      pattern_implementation_map.md
      evidence/                          # selected sanitized logs/screenshots
  web_app/
    README.md                            # exact setup/run/test/demo commands
    .gitignore
    backend/
      pom.xml, mvnw, mvnw.cmd, .mvn/
      src/main/java/ro/fils/recruitment/
        identity/ company/ candidates/ jobs/
        applications/ interviews/ notifications/ shared/
      src/main/resources/
        application.yml
        db/migration/
      src/test/java/ro/fils/recruitment/
    frontend/
      package.json, package-lock.json, angular.json
      proxy.conf.json
      src/app/{core,shared,features}/
    storage/cvs/                         # local generated PDFs, ignored by Git
```

Keep SQL migrations with backend, frontend assets with frontend, and submission evidence in q5. Do not duplicate application source into q5 or scatter new plans across folders. Existing rendering tools/review images remain in docs. Never commit dependency directories, compiled outputs, private config or uploaded CVs.

### Gate G0 — toolchain and database, before feature code

1. Recheck local instructions and existing files before scaffolding; do not overwrite user changes. Inspect Git state if a repository exists; do not publish or commit automatically.
2. Record actual Java/Maven/Node/npm/MySQL versions. Previous inspection found Java 25, Maven 3.9.9, Node 22.23.1, npm 10.9.8, MySQL client 9.4 and an existing MySQL service. These are observations, not a successful server connection/build.
3. Select a released stable Spring Boot version supporting the installed JDK and an Angular/CLI pair supporting the installed Node. Verify current compatibility using official sources. Resolve exact patch versions once, record them in README, pin Maven parent/plugins and package-lock; no SNAPSHOT/RC dependencies. Do not install or switch global toolchains unnecessarily. This is a mandatory bounded setup decision, not an unresolved product requirement.
4. Backend dependencies: web MVC, Spring Security, Bean Validation, Spring Data JPA, MySQL JDBC driver, Flyway core/MySQL support, Apache PDFBox, framework test/security-test support. Let the Boot dependency management govern compatible managed versions; explicitly pin PDFBox if unmanaged. Avoid Lombok for the demonstrated patterns so their code is visible. Verify Flyway/JDBC against the actual server before feature work.
5. Angular: standalone components, router, HttpClient, reactive forms, ordinary CSS. Use the generated supported TypeScript/RxJS versions; do not introduce NgRx, SSR or a UI framework solely for this demo.
6. Configure loopback backend `127.0.0.1:8080`, Angular `127.0.0.1:4200`, API prefix `/api`, and development proxy forwarding `/api`. Use the same browser hostname consistently for session/CSRF cookies. If a port is occupied, choose and document an alternate; do not terminate another project's processes.
7. Configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `CV_STORAGE_DIR` through process environment/local ignored configuration. README contains placeholders only. Obtain local DB access via user-local configuration; do not print passwords or ask for them in chat.
8. Connect to the existing server and determine its actual port/version. Create `recruitment_platform` and `recruitment_platform_test` only if absent; use a project-specific account granted access only to these schemas. An existing nonempty schema must be inspected before reuse. No drop/reset command against an unverified schema.
9. Run an initial migration, validate JPA schema with `ddl-auto=validate`, and build both empty applications. Configure session/CSRF JSON error behavior and proxy early. Readiness requires a successful query, migration and builds, not merely a running Windows service.
10. If local access is unavailable, ask the user to configure access locally and keep that gate pending; continue independent pure-domain/design work. Do not reset MySQL root, modify other projects, silently substitute H2, or introduce a separate database instance against the user's selection.

## 4. Domain model and database contract

Use generated BIGINT IDs, InnoDB tables, UTF-8 (`utf8mb4`), foreign keys and UTC timestamp persistence. Map enums as strings. Use `Instant` in Java, ISO-8601 instants in JSON, `DATETIME(6)` with UTC JDBC/Hibernate configuration in MySQL. `version` is a JPA optimistic-lock column. No hard deletion endpoints in this scope.

| Table / matching class | Persisted fields and constraints |
| --- | --- |
| `users` / User | id; normalized lowercase email VARCHAR(254) UNIQUE; password_hash VARCHAR(255); name VARCHAR(100); role CANDIDATE/RECRUITER. |
| `candidate_profiles` / CandidateProfile | id; user_id UNIQUE FK; summary TEXT; skills TEXT; education TEXT; experience TEXT; current_cv_id nullable FK. Exactly one candidate profile for a candidate account. |
| `companies` / Company | id; name VARCHAR(150); description TEXT; location VARCHAR(150); website nullable VARCHAR(500); join_code_hash CHAR(64) UNIQUE. No plaintext join code. |
| `recruiter_profiles` / RecruiterProfile | id; user_id UNIQUE FK; company_id nullable FK until create/join. Exactly one recruiter profile for recruiter account. |
| `cv_documents` / CvDocument | id; candidate_id FK; storage_key UNIQUE VARCHAR(100); original_name VARCHAR(255); size_bytes; uploaded_at. Profile current-CV FK added after document table to resolve migration ordering. |
| `job_postings` / JobPosting | id; company_id FK; author_recruiter_id FK; title VARCHAR(150); description/requirements TEXT; location VARCHAR(150); employment_type VARCHAR(30); salary_min/max nullable DECIMAL(12,2); status; published_at nullable; deadline; version. |
| `applications` / JobApplication | id; candidate_id/job_id/submitted_cv_id FKs; submitted_profile_snapshot TEXT containing versioned JSON; cover_letter TEXT nullable; status; submitted_at; version. UNIQUE(candidate_id, job_id). |
| `application_status_history` / ApplicationStatusHistory | id; application_id FK; old_status nullable for submission; new_status; actor_user_id FK; changed_at; reason nullable VARCHAR(1000). Order by changed_at then id. |
| `interviews` / Interview | id; application_id/interviewer_recruiter_id FKs; start_at/end_at; display_zone VARCHAR(100); mode; meeting_details VARCHAR(1000); status; private_feedback TEXT nullable; schedule_version starting at 1; version. |
| `notifications` / Notification | id; recipient_user_id FK; type VARCHAR(50); message VARCHAR(1000); target_type VARCHAR(30); target_id; created_at; read_at nullable; reminder_key nullable VARCHAR(150) UNIQUE. Non-reminders use NULL key. |

Indexes: jobs(company_id), jobs(status, deadline), applications(job_id, status), applications(candidate_id, submitted_at), history(application_id, changed_at), interviews(application_id), interviews(status, start_at), notifications(recipient_user_id, created_at), notifications(recipient_user_id, read_at), recruiters(company_id). A current CV must belong to that profile; the submitted CV must belong to the submitting candidate. Enforce service-level cross-entity ownership before persistence.

Migrations: V1 identity/company; V2 CV metadata/profile reference; V3 jobs; V4 applications/history; V5 interviews; V6 notifications/indexes. Order may be consolidated before first application run, but once applied do not rewrite a migration; add the next migration. No real-user demo records inside mandatory schema migrations.

## 5. Validation and lifecycle rules

### Input conventions

- Trim human-readable input; normalize email with locale-independent lowercasing; do not trim or log passwords. Password: 8–72 UTF-8 bytes if using BCrypt, checked explicitly. Name 1–100 characters. Role is fixed at registration; no role-switch endpoint.
- Summary at most 5,000 characters; skills 3,000; education/experience 10,000 each. Complete profile means nonblank user name, nonblank summary and a current existing valid CV. Other profile sections are optional.
- Company name required 1–150; description at most 5,000; location 150; optional website must be absolute HTTP(S). Company edit cannot alter membership or hash through DTO binding.
- Draft requires title 1–150; other publication fields may be absent. Description/requirements at most 10,000 each. Publication requires both nonblank, location, employment type and future deadline. Represent a missing draft deadline as nullable until publication; q3 shows the logical deadline field, not SQL nullability.
- Employment types: FULL_TIME, PART_TIME, CONTRACT, INTERNSHIP. Optional salary: both minimum and maximum or neither, nonnegative, min <= max; monthly gross EUR for this demo, explicitly labeled in UI. No currency conversion.
- Cover letter at most 10,000; history reason at most 1,000; feedback at most 10,000; mode details at most 1,000. Reject unknown enum values, invalid timestamps and malformed IDs with 400.

### Company onboarding and join code

Unattached recruiter chooses create company or join company. Creation binds the actor to the company in one transaction. Generate 128 random bits, encode as 32 hexadecimal characters, store SHA-256 hash and return the raw code once in the create response. Do not log it, put it in a URL, expose it publicly or retain it in localStorage. UI warns the creator to copy it before leaving. Creator shares manually; no email or approval workflow. Losing it requires a documented local demo reset/support action, not a hidden admin feature.

`join(code)` hashes normalized lowercase hex input and resolves the company by hash. Invalid code gives 400 with a generic invalid-code message. Already attached recruiter gets 409. An unattached recruiter cannot manage any company data. All company recruiters can edit company/jobs/applicants/interviews. No company transfers, recruiter removal, code recovery/rotation, or company owner role in this stage.

### Jobs and submission

Job transitions DRAFT → PUBLISHED → CLOSED; no reopening or deletion. Published edits must satisfy publication rules; CLOSED is read-only. Publication timestamp is assigned once. Availability is PUBLISHED and `now < deadline`; expiry need not change stored status. Public listings show available jobs only; public details return 404 for unavailable jobs. Existing applicants and company recruiters retain authorized historical job details through their private views.

Filters combine with AND: keyword case-insensitive substring in title/description/requirements, location case-insensitive substring, employment type exact enum. Default NEWEST; secondary ID ascending for ties in both strategies. No pagination in this small version; return complete filtered arrays. Do not silently truncate or sort only part of the result.

Submission accepts job ID and optional cover letter; candidate/CV/actor IDs come from authenticated state. Capture name, email, summary, skills, education and experience with snapshot schemaVersion=1; bind the current CV reference. One candidate/job record forever, including rejected/withdrawn. Closing a job does not stop processing existing applications.

### Application transitions

| Current | Recruiter allowed targets | Candidate allowed target |
| --- | --- | --- |
| SUBMITTED | SCREENING, REJECTED | WITHDRAWN |
| SCREENING | INTERVIEW, REJECTED | WITHDRAWN |
| INTERVIEW | OFFERED, REJECTED | WITHDRAWN |
| OFFERED | HIRED, REJECTED | WITHDRAWN |
| HIRED, REJECTED, WITHDRAWN | None | None |

No backward/skipped/same-status transition. Offer requires no SCHEDULED interviews; zero interviews is allowed by the existing design. HIRED is recorded by recruiter; no candidate acceptance process. Every actual change appends history. Reject/withdraw cancels all scheduled interviews in the same transaction and queues appropriate cancellation events. History reasons are candidate-visible; private feedback must never be copied into them.

### Interview actions

Create/reschedule requires application INTERVIEW, status SCHEDULED for edits, future start, end > start, valid IANA zone and same-company interviewer. Default interviewer is acting recruiter; an optional interviewer ID must resolve to that company. ONLINE requires an absolute HTTP(S) meeting URL; IN_PERSON requires a location string. No collision/calendar integration or resource reservation rules are added.

Only SCHEDULED interviews may be completed/cancelled. Completion is allowed at or after start (not before); private feedback is optional on completion and editable thereafter through the company-only feedback route. COMPLETED/CANCELLED schedules cannot be reopened. Rescheduling may update time/zone/mode/details/interviewer and increments scheduleVersion once per actual update; identical update is a no-op. Cancellation and completion do not advance the application.

UI captures local date/time plus explicit IANA zone and converts to an instant using a verified timezone-capable library (pin at setup). Reject nonexistent DST wall times; require a choice between the two offsets for ambiguous wall times. Backend validates the instant and zone independently; never assume the browser or host time zone equals the selected zone.

## 6. Pattern implementation contracts

### Builder

Implement `jobs/JobPostingBuilder` explicitly with the fluent methods from q2/q3: title, description, requirements, location, employmentType, deadline, salaryRange, build. Builder receives company and author through its constructor, supplied by `JobService.createDraft()` after authorization. `build()` produces a fresh DRAFT, not a shared mutable singleton. Published/deadline validity belongs in `JobPosting.publish(now)`. Test optional omission and independent build instances. No unused builder merely beside direct constructor-based creation.

### Strategy

Implement `JobSortStrategy.sort(List<JobPosting>)`, `NewestFirstSortStrategy`, `DeadlineSoonestSortStrategy`, and `JobSortOption`. `JobService.search()` obtains available filtered jobs, selects a registered strategy, and delegates sorting. Keep ordering out of the selector. Each returns a sorted copy so callers' lists are not modified. Test primary ordering, ties, empty list, and UI selection wired to the endpoint.

### Chain of Responsibility

`ApplicationValidationHandler` has `next`, `setNext(handler)`, `handle(context)` and protected `check(context)`. `handle()` checks then calls next if present; failure throws a typed business exception. Wire ProfileCompleteHandler → JobOpenHandler → DuplicateApplicationHandler once at startup. `ApplicationSubmissionContext` is immutable per request: candidate, job, current CV, clock instant. Handlers are stateless between requests. Authentication/role precedes the chain. DB uniqueness remains necessary. Test every failure and prove later handlers/persistence do not run after an earlier failure.

### Observer

Implement `RecruitmentEventPublisher` with explicit subscribe/unsubscribe/publish and the `RecruitmentObserver.onEvent(RecruitmentEvent)` interface. `RecruiterNotificationObserver` and `CandidateNotificationObserver` implement that interface; register them once at startup through configuration. Avoid circular dependency: services depend on publisher, observers depend on notification service/repositories, notification service does not depend on application services. Publisher iterates a safe subscriber snapshot, catches each observer failure and proceeds to remaining subscribers. No manually implemented Singleton/Object Pool is needed.

Use immutable `RecruitmentEvent` values matching q3: eventId, type, applicationId, optional interviewId, candidateUserId, companyId, occurredAt, small display payload. RecruitmentEventType names match q3. Payloads contain all needed values before persistence context closes; do not pass JPA entities, lazy collections, passwords, storage keys or CV contents.

| Event | Recruiter observer | Candidate observer |
| --- | --- | --- |
| ApplicationSubmitted | Create one notification per current company recruiter | Ignore |
| ApplicationStatusChanged | Ignore | Notify application's candidate, including withdrawal confirmation |
| InterviewScheduled / InterviewRescheduled / InterviewCancelled | Ignore | Notify application's candidate with current schedule/status |

Completion/feedback does not create an extra event beyond the q3 event set. Interview reminders call NotificationService directly, as documented, rather than forcing another pattern.

Register after-commit callbacks inside successful business transactions; never publish before commit. `NotificationService.create()` runs via a separate Spring bean with REQUIRES_NEW so after-commit persistence actually commits. Do not rely on self-invocation of transactional methods. Notifications are synchronous local callbacks in the normal request path, not async messaging. Failure is logged without sensitive payloads and cannot turn an already committed application/interview into an apparent failed business transaction. No durable replay guarantee is claimed.

## 7. Security and concurrency contract

- Derive actor from session; enforce permissions in services as well as routes. Anonymous reads only for available jobs/public company profile. Never expose entities directly.
- Use Spring Security session handling and framework password encoding. POST logout invalidates session; no credential logging. Obtain CSRF through `/auth/csrf`, refresh after login/logout, and send header/token on mutations including uploads. Configure JSON 401/403 rather than HTML redirects. Session cookie HttpOnly/SameSite=Lax, Secure under HTTPS; local HTTP is loopback only.
- Frontend guards are navigation aids, not authorization. Clear UI identity on 401; do not automatically retry non-idempotent requests after login or network failure.
- Cross-owner private resources return 403 for authenticated callers; nonexistent resources return 404. Candidate interviews never include feedback; company public DTO never includes hash/code/recruiter emails.
- Job mutation/submission serialization: load the job with a write lock before submission's availability check and before closing/editing. This prevents a close racing a new accepted submission. Check the deadline at submission validation time, not after a long notification callback.
- For all application status changes and interview mutations, acquire parent application write lock first; then interview locks ordered by ID. Check expected versions supplied on edits. Scheduling also force-increments the parent application version to detect concurrent edits as required by q4. A status update arriving after a schedule edit must reload if its client version is stale.
- Reminder worker uses the same application → interview lock ordering and rechecks current eligibility before insertion. Do not acquire locks in reverse order in another path. Bound lock waits; translate locking/version conflicts to 409 with reload instruction. Avoid automatic blind retry of status changes.
- DB candidate/job uniqueness resolves concurrent submissions even after prechecks. Translate only the known duplicate constraint into ALREADY_APPLIED; other DB failures remain generic 500.
- CV upload writes a generated file before metadata transaction, compensates by deleting only that newly generated path on rollback, retains submitted references, and never constructs a filesystem path from a supplied filename. Resolve download metadata then authorize before reading the generated storage key.

## 8. HTTP request/response contract

All routes below are prefixed `/api`. JSON unless stated otherwise; timestamps are ISO-8601 UTC instants, versions integers. Mutations require CSRF. Create returns 201; update/read 200; bodyless actions 204. Error envelope: `{code,message,fieldErrors,timestamp}`. Arrays are unpaginated for the demo. No password/hash/storage key or raw join code appears in ordinary response DTOs.

| Method and route | Input / filters | Authorization and result |
| --- | --- | --- |
| GET /auth/csrf | None | Public; `{token,headerName}` for current session. |
| POST /auth/register | `{name,email,password,role}` | Public with CSRF; creates account/profile, 201 UserDto; login remains separate. |
| POST /auth/login | Form-urlencoded `username` (email), `password` | Framework login filter; 200 UserDto, session established; invalid credentials 401. |
| POST /auth/logout | None | Signed-in; 204, session ended; fetch fresh CSRF. |
| GET /auth/me | None | Signed-in; UserDto incl. id/name/email/role/companyId nullable. |
| PATCH /auth/me | `{name}` | Own account only, 200 UserDto; email/role immutable. |
| GET /candidate/profile | None | Candidate; profile text/current CV metadata. |
| PUT /candidate/profile | `{summary,skills,education,experience}` | Candidate; replace own profile text. |
| POST /candidate/cv | Multipart field `file` | Candidate; 201 own CvMetadataDto. |
| GET /cv/{id}/download | None | Owning candidate OR recruiter of company with application referencing this exact CV; attachment stream. |
| POST /companies | `{name,description,location,website}` | Unattached recruiter; 201 `{company,joinCode}` once. |
| POST /companies/join | `{code}` | Unattached recruiter; 200 own CompanyDto, no raw code. |
| GET /company | None | Attached recruiter; own company details. |
| PUT /company | Same editable company fields | Attached recruiter; update own company. |
| GET /companies/{id} | None | Public nonsecret company details. |
| GET /jobs | `keyword,location,employmentType,sort` optional | Public; available JobSummaryDto array. |
| GET /jobs/{id} | None | Public available JobDetailDto; company member may also read own unavailable job. |
| GET /company/jobs | Optional `status` | Own company all jobs, including draft/closed/expired. |
| POST /jobs | JobInput fields | Attached recruiter; 201 own draft; author/company from principal. |
| PUT /jobs/{id} | JobInput + `version` | Own company; edit draft/published with lifecycle validation. |
| POST /jobs/{id}/publish | `{version}` | Own company; DRAFT only, 200 JobDto. |
| POST /jobs/{id}/close | `{version}` | Own company; PUBLISHED only, 204; clients reload list. |
| POST /jobs/{id}/applications | `{coverLetter?}` | Candidate; 201 own ApplicationDetailDto. |
| GET /applications/mine | Optional `status` | Candidate; own ApplicationSummaryDto array. |
| GET /company/applications | Optional `jobId,status` | Recruiter; company-scoped applicant list. |
| GET /applications/{id} | None | Owning candidate or company recruiter; role-specific detail. |
| PATCH /applications/{id}/status | `{target,version,reason?}` | Company recruiter; transition, 200 updated detail/version. |
| POST /applications/{id}/withdraw | `{version,reason?}` | Owning candidate; 200 updated detail/version. |
| POST /applications/{id}/interviews | InterviewInput | Company recruiter; 201 InterviewDto. |
| GET /interviews/mine | None | Candidate's interviews OR own-company interviews for recruiter. |
| GET /interviews/{id} | None | Owner candidate/company recruiter; role-specific DTO. |
| PUT /interviews/{id} | InterviewInput + `version` | Company recruiter; reschedule/edit SCHEDULED. |
| POST /interviews/{id}/cancel | `{version}` | Company recruiter; 200 updated InterviewDto. |
| POST /interviews/{id}/complete | `{version,feedback?}` | Company recruiter; 200 private InterviewDto. |
| PATCH /interviews/{id}/feedback | `{version,feedback}` | Company recruiter; COMPLETED only. |
| GET /notifications | Optional `unreadOnly` | Signed-in; own newest-first inbox. |
| GET /notifications/unread-count | None | Signed-in; `{count}`. |
| PATCH /notifications/{id}/read | Empty JSON | Recipient only; 204, idempotent. |

JobInput fields: title, description, requirements, location, employmentType, deadline, salaryMin, salaryMax. Null/omitted optional values normalize to null; draft title required. InterviewInput: startAt, endAt, displayZone, mode, meetingDetails, optional interviewerRecruiterId. IDs supplied by callers select resources, never establish their ownership.

Response DTO contract:

- Job summary/detail: ID, public company summary, title, job fields, status, publication/deadline, version for authorized mutations. No join/hash data.
- Application summary: ID/status/version/submittedAt, job/company summary. Detail adds submitted snapshot, submittedCv `{id,originalName,sizeBytes}`, cover letter, chronological history and authorized interview summaries. History actor display name/role only; no password/private account metadata. Company recruiter sees submitted snapshot rather than today's mutable profile.
- CandidateInterviewDto: ID/applicationId/version, interviewer display name, times/zone/mode/details/status/scheduleVersion. RecruiterInterviewDto additionally includes privateFeedback and interviewerRecruiterId.
- NotificationDto: ID/type/message/targetType/targetId/createdAt/readAt. Targets are reauthorized on navigation.
- PDF failure codes: 413 oversized; 415 unsupported extension/type; 400 corrupt/encrypted/nonparseable PDF. File metadata size limit 5,242,880 bytes; empty files fail. Request limit includes small multipart overhead and should allow an exactly-limit file.
- Other errors: 400 invalid input/profile/code; 401 missing/expired login; 403 permission/CSRF; 404 missing/unavailable public resource; 409 duplicate/stale/lifecycle conflicts; sanitized 500 unexpected persistence/storage failure. Distinguish NETWORK_ERROR in UI from a server rejection; on uncertain result, reload rather than resubmit blindly.

## 9. Frontend screen and interaction contract

User-selected theme: **Executive Navy**. Implement the visual system and page compositions from [frontend_design.md](frontend_design.md) and its linked three-screen board. This replaces the generic styling discretion described earlier in the plan. Theme selection is settled; adapt to required controls and responsive/accessibility needs while preserving its identity.

| Route / screen | Required behavior |
| --- | --- |
| `/jobs` | Public listing, combined filters, NEWEST/DEADLINE selector, clear filters, result count and no-results message. |
| `/jobs/:id` | Public job/company details; visitor login prompt; candidate apply action; recruiter read-only public view. |
| `/companies/:id` | Public company details and link to its available jobs (company filter may be applied client-side to full job result). |
| `/register`, `/login` | Role choice on registration, validation, useful credential errors; no email verification/reset flow. |
| `/account` | Own display name update and current role/email display. |
| `/candidate/profile` | Plain-text profile editor, selected CV metadata/upload replacement/download, completeness hint. |
| `/candidate/applications`, `/applications/:id` | Own list/status/history/CV/interviews; submit cover letter from job screen; eligible withdrawal confirmation. |
| `/recruiter/onboarding` | Create/join tabs for unattached recruiter; one-time copyable join code on create, clear do-not-lose notice. |
| `/recruiter/company` | Edit own company; public preview; no listing of the raw join code after creation. |
| `/recruiter/jobs`, `/recruiter/jobs/new`, `/recruiter/jobs/:id/edit` | All company jobs with availability label; draft save, publish, edit, close confirmation; show only valid actions. |
| `/recruiter/applications`, `/applications/:id` | Company applicants, job/status filters, submitted snapshot/download, transition controls/reason/history, interview management. |
| `/interviews`, `/interviews/:id` | Role-scoped list/detail; recruiter schedule/edit/cancel/complete/feedback form; candidate schedule read-only. |
| `/notifications` and shared header | Own inbox, unread count, mark read, authorized target links; poll count every 30 seconds only while signed in/visible. |

Use feature services for typed HTTP calls, shared auth state, CSRF handling and route guards. No global state library. Refresh identity on browser reload; update counts after actions. Disable submit during pending requests. Explain 409 conflicts and offer reload; do not overwrite server state silently. Every async screen has loading, error, empty and populated states. Use labeled controls, keyboard operation, visible focus and responsive stacking. Candidate/recruiter views share layout, not private DTO fields.

## 10. Exact business sequences and reminder algorithm

Preserve q3/q4 use-case entry points: `ApplicationService.submit(jobId,input)`, `ApplicationService.changeStatus(id,target,version)`, `ApplicationService.withdraw(id,version)`, `InterviewService.schedule(applicationId,input)`, `InterviewService.reschedule(id,input,version)`, `InterviewService.cancel(id,version)`, `InterviewService.complete(id,feedback,version)` and `InterviewService.cancelScheduledFor(applicationId)`. Optional reason/input fields may be represented by typed DTOs, as permitted by the design's abbreviated signatures; the responsibilities and call order stay the same.

### Submission (question 4, diagram 1)

1. Session/role/CSRF and request validation.
2. Start transaction; resolve own profile/current CV and lock job; missing job 404.
3. Build context and run profile → availability → duplicate chain.
4. Persist SUBMITTED application + immutable submitted snapshot/CV + initial history (`oldStatus=null`). Flush to detect known uniqueness conflicts.
5. Register ApplicationSubmitted callback; commit. Rollback creates neither history nor event.
6. After commit, publisher invokes subscribers; recruiter observer resolves current company recruiter recipients and persists notifications in new transactions; candidate observer ignores event.
7. Return 201 application DTO. Callback delivery failure is logged without undoing business success.

### Progression then interview (question 4, diagram 2)

1. Request A authenticates recruiter; lock application; verify company/version/transition; save status + history; commit; dispatch status event; return 200 and new version.
2. UI offers scheduling only after successful A. No transaction remains open while user fills the form.
3. Request B reauthenticates and locks the current application, validates company/stage, checks time/zone/details, creates SCHEDULED interview and increments/checks parent application version; commit and dispatch interview event; return 201.
4. B failure does not undo A. Candidate detail DTO omits private feedback. No reminder is emitted inside the scheduling request.

### Reminders — InterviewReminderScheduler.checkUpcomingInterviews()

Every minute query SCHEDULED interviews where `now < startAt <= now + 24h`. For each, transactionally lock/reload application and interview; recheck status, version and future time; create a candidate notification with key `REMINDER:{candidateUserId}:{interviewId}:{scheduleVersion}`. Unique key conflict means already reminded; skip, not failure. Process interviews independently so one failure does not stop the batch. Use one captured clock instant per check. On startup perform a scan; don't generate catch-up reminders for past interviews. Retain previous inbox notifications after reschedule/cancellation; new messages state the updated status so history remains understandable. No reminder replay service or broker.

## 11. Ordered implementation work packages

Every row produces a progress entry with changed files, actual commands/check results, limitations and next step. Checkboxes are initially uncompleted. Keep these IDs under the matching master-plan checkpoint; do not label question 5 implemented just because the plan exists.

| Step | Dependency | Work and exit condition |
| --- | --- | --- |
| Q5-00 / CP-01 | This plan | Verify baseline crosswalk; record confirmed defaults. Exit: API/rules specified and question 1–4 preservation verified. |
| Q5-01 / CP-02 | Q5-00 | Execute G0; pin versions; Maven wrapper/Angular skeleton, proxy/security bootstrap/environment examples/ignore rules. Exit: backend + frontend build and DB migration verified. |
| Q5-02 / CP-03 | Q5-01 | User/profiles/company migrations, repositories, registration/login/logout/me/CSRF, company create/join/update, typed errors. Exit: integration checks prove membership and authorization. |
| Q5-03 / CP-03 | Q5-02 | Angular shell/auth/account/onboarding/company screens. Exit: register two recruiters, create company and join by code through UI; wrong code rejected. |
| Q5-04 / CP-04 | Q5-02 | Candidate profile + private PDF storage validation/metadata/download and frontend editor. Exit: valid upload/replacement/download, 5 MiB boundary and unauthorized rejection verified. |
| Q5-05 / CP-05 | Q5-03 | Job entity/migration, explicit Builder, lifecycle endpoints and editing UI. Exit: real creation uses Builder; invalid publish fails; close preserves data. |
| Q5-06 / CP-05 | Q5-05 | Both Strategy classes, filters and public search/detail/company screens. Exit: correct ordering/ties/filters and unavailable exclusions. |
| Q5-07 / CP-06 | Q5-04/06 | Application tables, context/handlers/wiring, submission/snapshot/uniqueness. Exit: successful submission plus each short-circuit and concurrent duplicate checked. |
| Q5-08 / CP-06 | Q5-07 | History/transitions/withdraw/company ownership/version conflict, candidate/recruiter lists/detail UI. Exit: complete transition matrix and privacy checked. |
| Q5-09 / CP-07 | Q5-08 | Interviews/migration, parent locking, scheduling/rescheduling/cancellation/completion/feedback, UI/date conversion. Exit: stage/time/version/ownership rules and parent race tested. |
| Q5-10 / CP-07 | Q5-09 | Wire reject/withdraw interview cancellation atomically, block offers with scheduled interviews. Exit: failure rolls back status/history/cancellations together. |
| Q5-11 / CP-08 | Q5-07/09 | Event/publisher/subscribers; after-commit registration in all applicable services; REQUIRES_NEW notification writes. Exit: real mutations create correct notifications; rollback creates none; callback failure isolated. |
| Q5-12 / CP-08 | Q5-11 | Inbox/read/count API/UI, reminder scheduler/dedup/startup behavior. Exit: both roles see only own inbox, reminder boundaries and schedule version checks pass. |
| Q5-13 / CP-09 | Q5-12 | Explicit demo profile/fictional data/synthetic PDFs, full UI walkthrough/restart and cross-company access checks. Exit: complete flow reproducible from README. |
| Q5-14 / CP-09 | Q5-13 | Run backend unit + MySQL integration checks, frontend tests/build; inspect browser/mobile-width/keyboard errors. Fix observed defects and recheck relevant paths. Exit: recorded checks pass with limitations listed. |
| Q5-15 / CP-11 subset | Q5-14 | Create q5 implementation map/report PDF/evidence and run guide; compare actual class/method names/flow to q1–q4. Exit: question 5 completion checklist passes; no claim of question 6/submission completion. |

Dependencies prevent terminal-interview behavior being declared finished before interview persistence exists. Earlier application steps may expose partial functionality, but final completion requires Q5-10/Q5-14. Introduce publisher hooks early if helpful; notification feature is complete only after integrated checks. No user permission is needed for routine reversible coding decisions already covered by this scope.

## 12. Verification matrix and required evidence

Tests should exercise meaningful rules, not getters, setters or implementation-shaped assertions. Use unit tests for pure patterns/rules; Spring security/controller/service tests for boundaries; MySQL integration tests for constraints, transactions, locking and schema behavior. Test configuration targets only `recruitment_platform_test`; assert its database name before cleanup. No substitute in-memory success counts as MySQL verification.

| Test ID | Required check and expected result |
| --- | --- |
| T01 | Registration normalizes email, rejects duplicate/invalid role/password; profile matches role. |
| T02 | Login/logout/refresh/CSRF through actual Angular proxy; missing login 401, wrong role/token 403. |
| T03 | Recruiter creates company, second joins with raw code; only hash stored; invalid code rejected; attached account cannot join/create another. |
| T04 | Candidate can edit own profile/CV; other candidate/foreign-company recruiter cannot read private document. Company recruiter may read only exact submitted CV reference. |
| T05 | Empty/non-PDF/corrupt/encrypted/oversized CV rejected; exactly 5 MiB valid PDF accepted; original filename cannot change storage path. |
| T06 | Profile replacement leaves previous application's snapshot and CV intact after restart. |
| T07 | Builder handles optional fields and fresh instances; draft creation path actually calls it; invalid publication/foreign company edits denied. |
| T08 | Both sortings return correct order with ties/empty results; combined filters work; unpublished/closed/deadline-expired jobs excluded. |
| T09 | Deadline boundary: now before accepts, equal/after rejects. Handler early failure prevents later checks/persistence. |
| T10 | Concurrent same candidate/job attempts yield one application/history; losing attempt is 409; closing vs submission is serialized. |
| T11 | All allowed/forbidden application transitions tested; stale version fails; candidate cannot recruiter-transition; history has actor/time and no private feedback. |
| T12 | Status+history rollback atomic; reject/withdraw cancel scheduled interviews atomically and block offers with unresolved interviews. |
| T13 | Schedule validation: wrong stage/company, past start, end<=start, invalid zone/link/location, foreign interviewer rejected; private feedback absent from candidate JSON. |
| T14 | Reschedule increments version; stale edit fails; scheduling raced with rejection/withdrawal leaves no SCHEDULED interview on terminal application. |
| T15 | Observer filtering/registration/unsubscribe work; submitted event reaches all company recruiters; status/interview event reaches candidate only. |
| T16 | Rollback dispatches no event; after-commit notification transaction commits; failing subscriber does not undo business record or stop other subscribers. |
| T17 | Reminder boundaries, duplicate scan, restart within window, cancelled/completed/past interviews, rescheduled version, concurrent cancellation/recheck all verified with injected clock. |
| T18 | Inbox/read-count/read ownership; repeated mark-read idempotent; two users' notifications never mix. |
| T19 | Browser flow covers filters, submit errors, conflict reload, file upload, profile/CV, history, scheduling/feedback, company join and notifications. |
| T20 | Clean-schema migration and application restart preserve DB records/CV paths; backend package and Angular production build pass. |

Frontend automated checks focus on sort query binding, CSRF/auth error handling, feedback exclusion, state-specific actions and form validation where useful. Manual checks cover keyboard/focus, narrow viewport, empty/loading/error states and correct timezone display. Add a small real-browser happy-path test if the available tooling supports it; record manual versus automated evidence explicitly.

Backend commands after scaffolding: `./mvnw.cmd test`, `./mvnw.cmd verify -Pmysql-it` from backend. Implement the `mysql-it` profile/Failsafe configuration to run `*IT` tests against the isolated test schema and fail on missing connection. Frontend scripts must expose `npm run build` and `npm run test:ci` with a noninteractive runner supported by the chosen Angular version. `npm ci` is the reproducible install path. Record actual final commands/results; these commands are requirements for future scaffolding, not checks already executed.

## 13. Demo data and repeatable presentation

Demo initialization is opt-in (`demo` profile), additive/idempotent by known fixture keys and never wipes a database. Use `.example`/`.test` fictional emails, local demo credentials documented separately from any real account, synthetic PDFs and times relative to injected/current clock. Normal profile has no seeded users. Do not place real CV data in screenshots/logs.

Prepare two companies; two recruiters in company A and one in B; at least three candidates; draft/published/closed/expired jobs; published jobs whose newest/deadline ordering differs; submitted/screening/interview/offered/terminal cases; upcoming and cancelled interviews. Preserve a way to demonstrate registration and join-code onboarding live instead of relying exclusively on seeded accounts.

Presentation order:

1. Start MySQL/backend/frontend using README; register candidate and two recruiters; create company and join with code.
2. Complete profile, upload valid PDF; show a rejected invalid upload.
3. Create draft with optional fields, show Builder code, publish; display job filters and both Strategy implementations/results.
4. Submit application; show validation chain code and a duplicate/incomplete-profile failure; inspect persisted history and both recruiters' notifications.
5. Progress to INTERVIEW, show candidate status notification; schedule and reschedule; inspect candidate schedule and private recruiter-only feedback on a completed interview fixture.
6. Demonstrate a reminder for a near-future interview and deduplication, without waiting 24 hours. Use deterministic test-clock tests for past/future boundaries rather than adding a public clock-change endpoint.
7. Show rejection/withdrawal cancellation and terminal rules with separate fixtures; foreign-company access denied.
8. Restart backend and confirm existing application/history/CV/inbox persist. Explain local event delivery limitation and identify the four implemented patterns.

## 14. Q5 report, traceability and completion criteria

Create `part1-6/q5` during implementation/report work. `pattern_implementation_map.md` maps each pattern to actual relative Java paths, participant roles, entry-point method, unit/integration test and live demo action. Also map q3 grouped RecruitmentApi to actual feature controllers, and RecruitmentRepositories to actual repository interfaces. Preserve core class names and sequence order; extra DTO/framework/lock configuration classes are implementation detail, not extra patterns.

`question_5.pdf` must be generated from an editable Markdown source and visually checked. Include the implementation's scope, four pattern/code explanations using short real excerpts, how they interact, correspondence to q3/q4, exact run/test references, evidence summary and known limitations. Do not include fake screenshots, unrun test counts, stale paths or full source dumps. Source code remains in web_app, not embedded as the only deliverable in a PDF.

| SRS coverage | Main steps | Academic alignment |
| --- | --- | --- |
| FR-01–02 | Q5-02–03 | Secured boundaries shown in q3/q4. |
| FR-03–04 | Q5-04/07 | Candidate/CV entities and retained submission data in q3. |
| FR-05 | Q5-02–03 | CompanyService create/join/update, multi-recruiter associations. |
| FR-06–09 | Q5-05–06 | q1/q2 Builder and Strategy; q3 exact participants. |
| FR-10–14 | Q5-07–08/10 | q1/q2 validation chain; q3 statuses/history; q4 submission/progression. |
| FR-15–16 | Q5-09–10 | q3 interview rules and q4 separate scheduling transaction. |
| FR-17–20 | Q5-11–12 | q1/q2 Observer; q3 publisher/subscribers/scheduler; q4 after-commit flow. |
| NFR-01–07 | Q5-01/13–15 | Usability, persistence, privacy, validation, visible patterns and reproducibility. |

Question 5 is complete only when all confirmed flows work end to end, all four patterns are used by real Java features, relevant tests/builds pass, MySQL/file restart persistence is checked, q5 PDF/run guide/evidence exist, UML-to-code mapping is accurate and every step is recorded. Question 6 and later-stage requirements remain separately incomplete. Teacher approval, course upload, deployment and packaging decisions must not be inferred.

## 15. Baseline review findings and change control

Questions 1–4 consistently select the same patterns and responsibilities; q3 contains company join-code hashing/join(), and q4 shows the agreed submission and two-transaction interview flows. No removal or rewrite of those files is required for this plan. File checksums in [q1_q4_preservation_checksums.json](q1_q4_preservation_checksums.json) support a final preservation check.

The UML is intentionally a design abstraction: DTO parameter types are abbreviated, Spring callbacks are a synchronization lifeline, and repositories/controllers are grouped. Implementation will expand these as explicitly allowed by q3/q4. Draft-deadline nullability, SQL limits, code one-time display, parent locking, error codes and response privacy are concrete elaborations here; they do not change the selected patterns or use-case intent.

Existing documents may still call confirmed defaults 'proposed'; the user-confirmed decisions in section 2 clarify their current status. Do not treat stale 'proposed' wording as authorization to remove the join flow. Any substantive later design departure requires an explicit recorded reason, assessment of SRS/q1–q4 impact and synchronized sources/exports before claiming completion; never silently change the academic artifacts to conceal an implementation shortcut.

Outstanding facts are operational: exact compatible dependency patches, DB credentials/access and free ports must be verified at G0. Credentials are supplied locally, not in this document. Course deadline/team/submission packaging remain deferred. There are no remaining product questions needed to write this plan; an actual setup/access failure is handled by the specified gate instead of pretending it cannot occur.
