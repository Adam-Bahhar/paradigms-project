# Questions 7–9 — implementation master plan

Date: 4 December 2026. Status: IMPLEMENTED AND VERIFIED; local QA and remote GitHub Actions Docker deployment passed. Acceptance evidence and run link are recorded in questions_7_9_progress.md.

This plan governs the new microservices application. It incorporates the approved Q1–Q6 business rules, the Q6 Recruitment/Notification service boundary, and the user's Editorial Navy choice. It does not change the existing monolith, its databases, or the submitted Q1–Q6 PDFs. Checkboxes represent planned work, never evidence of completion.

## 1. Deliverables and completion rules

| Question | Required implementation | Submission |
| --- | --- | --- |
| 7 | Two independently buildable/deployable Java services; actual REST communication; complete core recruitment journeys; Angular frontend; Docker; Postman covering every implemented feature; clear run instructions | `part7-9/q7/question7.pdf`, editable answer source, component/deployment diagrams, service/API inventory, linked implementation and Postman collection |
| 8 | RabbitMQ asynchronous communication from Recruitment to Notification, demonstrated through real application actions; restart/outage/duplicate handling | `part7-9/q8/question8.pdf`, editable source, event-flow and delivery sequence diagrams, focused evidence |
| 9 | GitHub Actions automatically builds, tests, deploys to a Docker environment, waits for health, and runs post-deployment checks | `part7-9/q9/question9.pdf`, editable source, pipeline diagram, real run link/evidence, root workflow |

Q7, Q8 and Q9 describe one integrated final application, not three divergent copies. Q7 demonstrates REST inbox communication even after Q8 adds asynchronous notification production. The same Docker stack is used locally and in CI. The app remains a focused proof of concept; all specified core workflows are working, with straightforward implementation depth.

Completion requires fresh passing checks, actual browser inspection, reference-image comparisons, restart checks, readable PDFs, working setup commands and realistic seeded data. A configured workflow that has never run is not a verified Q9 deliverable. No claim of 100% security, enterprise readiness, or instructor acceptance.

## 2. Source authority and preservation

Read before coding:

- `docs/SRS.md`, `docs/app_architecture.md`, `docs/implementation_master_plan.md`, `docs/question_5_implementation_plan.md`, `docs/demo_data_catalog.md` and `docs/progrss_check_points.md`.
- The six PDFs under `part1-6/q1` through `q6`, their Markdown/UML sources, and `part1-6/q5/pattern_implementation_map.md`.
- The working monolith for behavior and the previous read-only review for defects to avoid. Reimplement in the new location rather than copying the monolith wholesale and relabeling it.
- The exact reference `part7-9/designs/01-editorial-navy.jpg` (1448 × 1086 pixels, 20 screen concepts). Open the image with an image-viewing tool before UI work and during visual review. It remains in the project for future sessions.

Precedence: latest explicit user instructions, assignment requirements, this stage-specific plan, then the existing baseline. The existing Executive Navy/Atelier names describe earlier work; Editorial Navy is the approved design for this new stage. Earlier exclusions of brokers/microservices/CI applied to Q1–Q6 and are superseded for Q7–Q9.

The generated reference is a visual direction, not a feature specification: bookmarks, company-follow controls, extra account settings, people/team tabs and other incidental generated elements do not create new requirements. Implement only working controls. Preserve the reference's palette, editorial hierarchy, navy header, ivory surfaces, gold emphasis, balanced forms and restrained borders. Increase typography and adapt layout where its miniature panels would be unreadable in a real app.

- [ ] Record baseline Git status and hashes of existing Q1–Q6 PDFs/diagrams and old application tracked sources.
- [ ] Keep old `web_app`, old databases, CV storage and unrelated local services intact.
- [ ] Add implementation/progress documents without overwriting earlier stage evidence.
- [ ] Allow the root `.github/workflows` addition and necessary root README links; document their scope.
- [ ] At completion compare preservation hashes and report any intentional root-only changes.

## 3. Repository organization

All paths below are relative to `project/`.

```text
docs/
  questions_7_9_implementation_plan.md       this plan
  questions_7_9_progress.md                  actual work/checkpoints; created at kickoff
part7-9/
  README.md                                 stage entry point
  designs/
    01-editorial-navy.jpg                    approved reference; retain unchanged
    02-swiss-precision.jpg                   retained alternative
    03-quiet-emerald.jpg                     retained alternative
    generation_prompts.md
  part7-9Implementation/
    README.md                               nontechnical startup and demo guide
    .env.example                            safe local settings, no private credentials
    compose.yaml
    compose.test.yaml                        isolated automated test configuration
    services/
      recruitment-service/                  own pom/wrapper, Dockerfile, src, migrations, tests
      notification-service/                 own pom/wrapper, Dockerfile, src, migrations, tests
    frontend/                               Angular app, lockfile, tests, Dockerfile, nginx.conf
    contracts/                              API inventory, notification JSON schema and examples
    database/init/                          schema/account provisioning only
    postman/                                collection, environment template, PDF upload fixture
    scripts/                                equivalent PowerShell and POSIX startup/test helpers
    tests/e2e/                              Playwright journeys and accessibility checks
    docs/                                   design tokens, data catalog, pattern map, QA matrix
    evidence/                               small sanitized reports/screenshots, no build caches
  q7/                                       question7.md, question7.pdf, diagrams and sources
  q8/                                       question8.md, question8.pdf, diagrams and sources
  q9/                                       question9.md, question9.pdf, diagrams and sources
.github/workflows/part7-9-ci.yml
```

Keep `node_modules`, targets, real `.env`, credentials, CV uploads, volumes, local backups and large recordings out of Git. Use normal portable filenames, LF for executable shell scripts, and Maven/Node lockfiles. Do not copy stale Q5 archives into this submission. Each Java service builds without the other's source code or a shared entity library.

## 4. Technology baseline and startup

Starting versions already checked during machine preparation: Java release 21; Spring Boot 3.5.16; Maven 3.9.9; Angular CLI 21.2.29; Node 22.23.1; MySQL 8.4.13; RabbitMQ 4.4.1; Postman CLI 1.97.1. Use compatible Angular framework/CDK package versions, verified from package metadata at scaffold time; lock exact resolved versions. Pin tested container versions/digests and GitHub action commit SHAs in the implementation. Do not replace compatible versions merely because a newer release exists.

Use Spring Web, Security, Validation, Data JPA, Flyway/MySQL, Actuator and AMQP; PDFBox for validating CVs; JUnit/Mockito and real MySQL integration tests. Angular standalone components, reactive forms, router and signals; Angular CDK only where accessible overlays/focus management need it; one consistent SVG icon set with its license. CSS handles animation and interaction. Avoid multiple competing component kits or a large animation dependency.

Compose project name: `recruitment-q79`; bind the browser entry point to `127.0.0.1:4300`, avoiding the old Angular port. Internal services: Recruitment 8080, Notification 8081, MySQL 3306, RabbitMQ 5672. Only the frontend port is published by default. Optional debug profile exposes health/broker management on loopback with documented credentials. If 4300 is occupied, document a single configurable `APP_PORT`; never terminate an unidentified process.

Named volumes preserve MySQL, RabbitMQ and private CVs. Separate test project/volumes are used for destructive QA. Standard startup: copy `.env.example` to `.env`, generate local internal secrets with provided helpers, then `docker compose up --build -d --wait`. README provides precise Windows/macOS commands and troubleshooting. A normal stop or restart must not delete data. Reset is explicit, project-scoped and clearly labeled as destructive.

## 5. Service boundaries, data ownership and communication

### Recruitment service

Owns users/password hashes, server sessions, recruiter/candidate profiles, companies/join-code hashes, CV metadata/files, jobs, applications/snapshots/history, interviews, reminder eligibility and transactional outbox. Own schema `recruitment_q79`, own database account. Code organized by identity, company, candidates, jobs, applications, interviews, events, shared. Flyway owns all schema evolution. Use `MEDIUMTEXT` for potentially large UTF-8 submitted-profile snapshots; validate DTO limits consistently.

### Notification service

Owns schema `notification_q79`, separate database account: notifications, read timestamps, processed event IDs and deduplication constraints. No passwords, company membership tables, recruitment entity classes, CVs or access to recruitment tables. No cross-schema foreign keys. Recipient and aggregate IDs are external opaque identifiers, not shared JPA relationships.

### Public request path and REST demonstration

Browser → same-origin Nginx `/api` → Recruitment. Recruitment authenticates the session and proxies its user's inbox/unread/read requests to Notification over authenticated REST. Notification is not directly reachable from the browser. The trusted recipient is derived from the session, never trusted from a public query/body field. Recruitment handles notification service timeouts with a clear 503 and retry UX while jobs/applications remain usable.

Internal REST endpoints: `GET /internal/notifications?recipientId=…`, `GET /internal/notifications/unread-count?recipientId=…`, `POST /internal/notifications/{id}/read` with trusted recipient in request. Return no other user's record; retrying read is idempotent. Validate service authentication using a generated environment secret compared safely; do not log it. Keep health checks separate and disclose no secrets. No public registration, identity database or extra JWT system in Notification.

Final asynchronous write path: Recruitment local transaction → outbox → RabbitMQ → Notification consumer → inbox transaction. This preserves independent inbox ownership and makes the inter-service REST and queue flows both visible in the final submission. No database polling by Notification into Recruitment and no synchronous notification write on the critical recruitment path.

## 6. Authentication, authorization and input safety

- Candidate or recruiter registration only; normalized unique email; BCrypt password hash; meaningful password validation. No administrator role or role switching.
- Server-side sessions with HttpOnly/SameSite cookie and CSRF protection. Use persisted sessions (Spring Session JDBC in Recruitment's schema) to make behavior across restarts explicit. Secure cookie enabled under HTTPS; local HTTP limitation documented. No authentication tokens in localStorage.
- Registration/login/logout refresh CSRF as required; login rotates session identity. Invalid credentials give a generic error. Login throttling protects this small local deployment without adding a separate infrastructure service.
- Every mutation checks authenticated role, current company membership and record ownership in the backend. Angular guards/navigation mirror these checks. Caller-supplied actor/company IDs cannot grant access.
- Every 401 clears stale frontend identity and routes to sign-in while preserving a safe local return path. No open redirects. Distinguish 403 from missing/hidden 404 and 409 state/version conflict.
- Enforce DTO types/lengths and safe HTTP(S) URL parsing, including missing schemes/nulls. Return a 400 for malformed passwords or fields rather than a 500. No raw HTML rendering from user content, arbitrary file paths, SQL concatenation or entity serialization.
- CV: PDF extension/type/parseable content, reject encrypted/unreadable content, maximum 5 MiB, generated storage name, safe attachment name, authorized streamed download. Limit multipart request size and map failures consistently. Private file routes must not expose directories. Do not claim malware scanning.
- Constrain CORS to intended origins in dev; use same origin in Docker. Add appropriate response headers/CSP compatible with self-hosted fonts/assets. Public service/config/logs omit stack traces, secrets, CV data, raw company codes and sensitive messages.
- Secrets remain outside Git. Only documented fictional demo passwords are public. Database/service/broker credentials are separate; Notification cannot authenticate as a recruitment database user.

## 7. Business behavior to implement without drift

### Profiles, company membership and jobs

- Candidate edits name, summary, skills, education, experience and current PDF CV. Uploading a CV must not discard unsaved profile form fields. Existing applications retain the profile/CV originally submitted.
- Recruiter creates a company or joins using an unguessable code. Company creation displays the raw code once; store only its hash, never return it in normal profile requests. The code is reusable by colleagues, not a single-use token. All attached recruiters have equal management rights; no extra owner role. Joining/creation must be transactional and safe under concurrent requests.
- Manage company name, description, location and valid optional website. Public company view exposes approved fields and open jobs only.
- Jobs: DRAFT → PUBLISHED → CLOSED; no reopening. Drafts may be incomplete. Publication requires title/description/requirements/location/employment type and strictly future deadline. Optional monthly gross EUR salary min/max must be nonnegative and ordered. Use a single labeled currency/period throughout UI, PDFs and demo data.
- Public available listings exclude drafts, closed and expired jobs. Keyword/location/employment filters combine; newest/deadline strategies have stable ID tie-breakers. Save filters/sort/page in URL. Never sort only one already-paginated page.

### Applications and interviews

- Eligibility chain: profile/name/summary/current valid CV → published and not expired job → no previous application. One lifetime application per candidate/job enforced by a unique database constraint, including terminal applications.
- Submission atomically saves immutable profile snapshot, retained CV reference, optional cover letter, SUBMITTED history and notification outbox event. Failed submission creates none of these. Translate racing duplicates to 409.
- Stages: SUBMITTED → SCREENING → INTERVIEW → OFFERED → HIRED. Recruiters can reject and candidates withdraw while nonterminal. No skipped/backward transitions or candidate acceptance step. Terminal HIRED/REJECTED/WITHDRAWN cannot change.
- Status/history/outbox change atomically; use version checks and parent-row coordination to prevent lost updates. Conflicts prompt reload, not silent overwrite.
- Multiple interviews per application; create/reschedule only at INTERVIEW. Future start, end after start, valid IANA zone; persist UTC instants and display zone. Require HTTPS/HTTP meeting URL for ONLINE or location for IN_PERSON.
- Interview states SCHEDULED/COMPLETED/CANCELLED. Feedback only for completed interviews, visible only to company recruiters. Candidate DTOs must never include it, even as a hidden field.
- Reject/withdraw cancels scheduled interviews in the same transaction. Offering is blocked while any scheduled interview is unresolved. Scheduling raced with terminal transition cannot leave an active interview on a terminal application.
- Reminder eligibility checked each minute while Recruitment runs: upcoming scheduled interviews with `0 < start-now <= 24h`; one reminder event per candidate/interview/schedule version. Reschedule increments schedule version. Restart scans current eligibility; no reminders for already-started or completed/cancelled interviews.

### Four pattern implementation and traceability

| Pattern | Required Java participants and invocation | New-stage verification |
| --- | --- | --- |
| Builder | `JobPostingBuilder`, `JobPosting`, `JobService.createDraft()`; explicit named fluent construction, separate publication validation | Required/optional fields, single-use construction, publication rules, real create-job journey |
| Strategy | `JobSortStrategy`, newest and deadline implementations, validated selection in search | Both orders, ties, filters, deadline boundary |
| Chain of Responsibility | Next-reference handlers and submission context; profile/CV → availability → duplicate | Order, short-circuit, missing/invalid CV, closed/expired job, duplicate race |
| Observer | Explicit publisher/subscribe/unsubscribe and candidate/recruiter notification observers | Correct event recipients, observer isolation, committed-only dispatch, queue delivery |

Observer remains an actual local Java pattern rather than calling RabbitMQ itself an Observer implementation. To avoid a crash gap, the domain transaction persists an outbox domain event with safe display data and committed recipient IDs; the outbox dispatcher loads it after commit and invokes the observers to build one versioned notification envelope. Publisher confirms mark the outbox row delivered only after the broker accepts it; failures retry. If observer mapping fails, keep the outbox pending and record a safe error. One envelope can carry multiple recipient-specific messages; consumer processing is transactional. The event's recipients are those authorized at action time. No private feedback is included.

Keep initial application submission and later status progression/interview scheduling as separate requests/transactions, matching Q4. New diagrams annotate the outbox/broker extension rather than rewriting the old Q4 diagrams.

## 8. Question 8 — queue contract and reliability

- Durable topic exchange `recruitment.events.v1`; durable queue `notification.inbox.v1`; routing key `notification.requested.v1`; persistent JSON messages. Dedicated broker user/vhost with restricted permissions, never remote guest access.
- Envelope: schemaVersion=1, globally unique eventId, eventType, occurredAt UTC, aggregateType/id/version, correlationId, messages[{recipientId, type, title, body, targetType, targetId}]. No arbitrary external navigation URL. ISO timestamps; bounded lengths and supported types; checked-in JSON schema/examples. No secrets/CV contents/private interview feedback.
- Event types cover application submitted/status changed, interview scheduled/rescheduled/cancelled/completed and reminder. Recipient-specific messages distinguish recruiter new-app notices and candidate updates. Reminder body represents its schedule at event time and links to current details; queued old alerts do not masquerade as current interview truth.
- Outbox statuses PENDING/SENT, attempt count, next attempt time, sanitized last error. One dispatcher with batch/row locking, bounded exponential retry, mandatory routing and confirms. Unroutable/negatively acknowledged publications stay pending. Sent rows retained for demo evidence; cleanup deferred.
- Consumer validates schema, creates inbox records and processed-event marker in one local MySQL transaction, then acknowledges. Unique eventId/recipient prevents duplicate notifications after retransmission or crash between commit and ack. Ignore a completed duplicate safely. Events delivered out of chronological order do not update recruitment state; list by occurredAt plus stable ID.
- Retry transient consumer failures with a small bounded policy; malformed/permanent/exhausted messages go to durable dead-letter queue `notification.inbox.v1.dlq` through a dead-letter exchange. Never infinite hot requeue. Document an operator-only inspected replay helper that preserves eventId; not a public app feature.
- Notification consumer health/recovery and broker reconnects must work without manual app restart. Service downtime must not turn a successfully committed application into an HTTP failure. Explain eventual consistency in UI through polling and pending/retry states, not exposed broker terminology.
- Delivery promise: at-least-once transport with idempotent inbox effects; no exactly-once claim. Publisher confirmation and consumer acknowledgement are separate checks.

## 9. Editorial Navy design and interaction specification

### Visual reference and tokens

Approved reference: [Editorial Navy](../part7-9/designs/01-editorial-navy.jpg). Open this real local image at UI kickoff, shell completion, each page-group review and final review. Capture actual browser screenshots, view them alongside the reference and document material departures. Automated pixel equality against a generated board is inappropriate: preserve visual language while meeting real functionality/readability.

Starting tokens: canvas #F7F4EE; surface #FFFFFF; navy #172B3B; main ink #17212D; muted ink #52606B; gold action #80601E; pale gold #F0E7D5; border #D8D2C7. Validate actual foreground/background contrast before finalizing. Use gold decoration more freely than gold text on white. Do not rely on color alone for statuses.

Self-host licensed fonts: Source Serif 4 for headings and Source Sans 3 for body/control text, with Georgia/system-sans fallbacks and font-display swap. Bundle WOFF2 assets and licenses; app works without Google Fonts/CDN. Typography: default body 17px/1.55, form/table/navigation 16–17px, secondary content at least 15px, H1 responsive 30–42px, H2 24–30px, H3 20–22px. No routine visible app text below 15px and no mobile shrink-to-fit. Inputs 16px minimum. Honor browser zoom and user font scaling. Content column 1200–1320px maximum, prose about 65–75 characters wide; spacing scale 4/8/12/16/24/32/48px.

### Motion, hover, cursor and sliders

- Buttons/links: 140–180ms color/border/shadow transitions; cards maximum 2px hover lift only when clickable. Focus-visible rings remain clear on navy and ivory. Every hover action also works by keyboard/touch.
- Page content: subtle 180–240ms opacity/translate entrance, maximum 8px; dialogs/drawers 160–200ms. Animate transform/opacity, avoid reflow-heavy effects. Toasts announce status and do not steal focus. No endless decorative animation, parallax, forced smooth scrolling or slow route transitions.
- Cursor: native pointer/text/resize behavior stays intact. A subtle button-local radial gold highlight may follow the pointer using CSS variables/requestAnimationFrame only on fine-pointer, hover-capable devices; disable under reduced motion. Do not hide/replace the OS cursor, add tracking trails or run a perpetual render loop. Cursor effect is visual only, never blocks clicks.
- Salary editor: styled native range sliders for optional min/max monthly EUR values, paired with exact numeric inputs and a clear enable/disable salary option. Keyboard arrows/Home/End work, labels and formatted output are announced, min cannot exceed max. Slider domain 0–20,000 EUR with 50 EUR steps for convenience; numeric inputs retain valid exact entry beyond that convenience range and the UI indicates it. Do not round silently. This is salary editing, not a new unrequested search feature.
- Mobile menu, dialogs, tooltips and dropdowns use accessible focus management, Escape close, outside-click handling where appropriate and return focus. Tooltips never contain essential instructions available only on hover.
- `prefers-reduced-motion` removes entrances/lifts/pointer tracking; no animated loading state required for essential operation. Preserve functional progress indicators.

### Navigation, responsiveness and accessible UX

- Navy top navigation with restrained gold active underline; role-specific primary links and accessible account/bell menu. Public Jobs remains discoverable. Unattached recruiter receives company setup navigation rather than broken management links.
- Breadcrumbs/back links on detail/edit pages preserve filters and scroll context. Deep links and page reload work through Nginx fallback. Tab/page selection reflected in URL where useful. Route parameter changes reload correct data rather than reuse stale detail state.
- Default desktop at >=1024px; tablet 768–1023px; mobile <=767px; verify 360, 390, 768, 1024, 1440 and 1920px. At mobile stack split panels/forms, use labeled cards for dense tables or intentional contained scrolling, collapse navigation to a drawer. No clipped headings, off-screen actions or full-page horizontal scroll.
- Interactive targets minimum 44px where practical; visibly labeled fields, helpful inline errors, error summary on submit, sensible autocomplete, password reveal, native keyboard behavior. Semantic headings/tables/landmarks and skip link.
- Contrast target WCAG AA: 4.5:1 normal text, 3:1 large text/UI boundaries. Check focus, hover, disabled and status tokens individually. Test keyboard-only, 200% zoom and narrow reflow. Accessibility tools supplement manual checks rather than establish certification.
- Every feature has loading, empty, field-error, server-error, forbidden, stale-conflict and offline/retry behavior as applicable. Disable double submits but always recover after failure. Confirm destructive closing/rejecting/withdrawing/cancelling with a meaningful summary. Preserve entered values if server fails; dirty-form navigation guard and CV-upload handling prevent data loss.
- Notification polling while signed in every 30 seconds; pause when hidden, resume on focus, back off on failures; no duplicate intervals. Refresh promptly after relevant actions. No WebSockets required.

## 10. Page-by-page acceptance inventory

These are 20 screen concepts, with shared routes/components for role variants and new/edit modes. Every row receives desktop/mobile screenshots and functional checks.

| # | Screen | Required content and behavior |
| --- | --- | --- |
| 01 | Job search `/jobs` | Search/location/employment filters, newest/deadline strategy, open jobs, total/result state, clear filters and URL persistence; login prompt for apply |
| 02 | Job detail `/jobs/:id` | Requirements/company/deadline/EUR salary, actual availability, candidate application form/CV readiness; already-applied or expired action state |
| 03 | Company `/companies/:id` | Public company description/location/website and available roles; no recruiter identities/private fields |
| 04 | Login `/login` | Email/password, reveal, invalid credentials, loading, registration link, safe return URL |
| 05 | Register `/register` | Candidate/recruiter role choice, name/email/password, validation; recruiter routes to setup |
| 06 | Account `/account` | Authenticated name/email/role summary and logout; changes only where supported, no decorative reset/deletion/privacy controls |
| 07 | Profile `/candidate/profile` | Editable summary/skills/education/experience, PDF validation/upload/replace/download; independent upload must retain unsaved form edits |
| 08 | My applications `/candidate/applications` | Own applications, job/company/status/date, status filters and usable empty state |
| 09 | Candidate application `/applications/:id` | Immutable submitted snapshot, retained CV, timeline, current status, eligible withdrawal and linked interviews; no private feedback |
| 10 | Recruiter onboarding `/recruiter/onboarding` | Create company/join with code, field validation, code display-once/copy warning after creation, invalid-code response |
| 11 | Company editor `/recruiter/company` | Own company edit with permission/version checks; no exposed stored join code or nonfunctional team controls |
| 12 | Own jobs `/recruiter/jobs` | Draft/published/closed states, correct counts, create/edit/publish/close actions, expired indicator |
| 13 | New job `/recruiter/jobs/new` | Builder-driven draft form, optional salary sliders/numbers, required-on-publish explanation, draft save and publish path |
| 14 | Edit job `/recruiter/jobs/:id/edit` | Load saved values, permitted editing, deadline validation, publication/closure, dirty-state and conflict handling |
| 15 | Applicants `/recruiter/applications` | Own-company applicants with job/stage filters, readable list, current applicant summary, persistent filter context |
| 16 | Recruiter application `/applications/:id` | Applicant snapshot/retained CV/history, only legal transitions, reject, interview scheduling at INTERVIEW; other-company access blocked |
| 17 | Interviews `/interviews` | Candidate own or recruiter company-scoped upcoming/past/cancelled list, explicit time zones and detail links |
| 18 | Candidate interview `/interviews/:id` | Read-only schedule/mode/link/location/status and related application, zone; no feedback/action leakage |
| 19 | Recruiter interview `/interviews/:id` | Create via application, reschedule/cancel/complete, feedback only after completion, explicit zone and conflict handling |
| 20 | Notifications `/notifications` | Own inbox/unread badge/mark-read, stable order, working safe links, empty state, retry if service unavailable |

Include mobile navigation, missing-page, unauthorized and global error states even though they are not extra board frames. Provide a coherent navy/gold brand mark/favicon using the same product name; no extra stock photo requirements or unlicensed assets.

## 11. Meaningful demonstration data

Use realistic, human-written fictional data rather than real people's personal data, scraped vacancies or random text. Dataset is documented in `docs/demo_data_catalog.md` within the new implementation. All passwords there are deliberately public demo credentials, unrelated to the laptop MySQL password.

- Three companies: Northstar Labs (Bucharest, backend/platform software), Meridian Digital (Cluj-Napoca, customer-facing web products), Bridgewater Systems (Timisoara, business systems/support).
- Four attached recruiters, including two at Northstar to prove shared access; one unattached recruiter to demonstrate create/join. Six candidates with distinct coherent experience, education, skills and readable PDF CVs.
- Twelve jobs: ten published future-deadline jobs reflecting the prior catalog (Junior Java Developer, Frontend Developer Intern, QA Engineer, UX Designer, Angular Developer, Customer Support Specialist, Product Analyst, Backend Software Engineer, Data Analyst, Technical Writer), one Graduate Software Engineer draft, one closed Office Coordinator job.
- Location, requirements, experience and monthly gross EUR salary match each role; optional salary omitted for selected jobs rather than fake zeros. Clear descriptions, actual responsibilities and understandable cover letters.
- Twelve applications distributed as SUBMITTED 2, SCREENING 2, INTERVIEW 3, OFFERED 1, HIRED 1, REJECTED 2, WITHDRAWN 1. Unique candidate/job pairs, plausible candidate-role matches. Each has a coherent full history; rejected/withdrawn examples have clear reasons.
- At least five interviews: three scheduled for INTERVIEW-stage applications (one within 24h, two farther ahead), one completed interview with recruiter-only feedback supporting an OFFERED application, one cancelled interview linked to a rejected example. Any extra interviews must maintain the same invariants.
- Timings relative to a single UTC seed anchor: application histories predate interviews/offers; live deadlines are future; scheduled interviews future; completed/cancelled histories consistent. Freeze the clock for assertions. README explains that persisted demo dates naturally age and provides an explicit isolated reset for a fresh demo; restarting must not silently rewrite business dates.
- Seed version/idempotency marker prevents duplicates and overwriting user edits. Demo seeding enabled explicitly in the demo Compose setup and off in other profiles. Use service/domain routines where practical so events and rules are exercised; controlled historical fixtures use validated imports with full histories, never bypass endpoint security via a public seed API.
- Seed notification content follows the actual events, stable IDs and safe deep links. Wait for eventual queue delivery before declaring seeded startup ready. Demo account/password table generated from the same seed manifest. Raw reusable demo company join code stored only as an explicitly documented demo fixture; production-shaped creation still shows new codes once and stores hashes.
- Validate SQL integrity: exact expected counts, unique emails and applications, ownership, terminal states, profile/CV snapshots, deadlines/history ordering, permitted scheduled interviews, reminder uniqueness and no placeholder text (`lorem`, `test123`, random timestamps as names).
- Use a separate deterministic QA dataset for edge cases, never leave attack/test records in the final demonstration database.

## 12. API and Postman coverage

Before UI integration, create a route inventory mapping method/path → role/ownership → DTO/statuses → test ID → consuming page. Use `/api` externally and `/internal` for service-only endpoints. Standard JSON errors: code/message/fieldErrors/timestamp/correlationId. Expected statuses include 201, 400, 401, 403, 404, 409, 413, 415 and temporary 503.

Collection folders cover health/auth, candidate profile/CV, company create/join/profile, jobs draft/edit/publish/search/sort/close, apply/list/detail/history/withdraw, recruiter progression/rejection, interview create/update/cancel/complete/feedback, inbox/unread/read, and role/company/owner negative cases. Every implemented endpoint appears in the inventory; collection coverage is checked against it.

Postman uses cookie jar and CSRF setup, environment baseUrl, generated unique test-user emails and extracted IDs; no fixed database IDs or private tokens. Keep a portable small valid PDF fixture and bad fixtures for upload cases. Document working directories for uploads in desktop/CLI. Poll boundedly for asynchronous notifications, never fixed long sleeps. Use scripts to set dates relative to current UTC. Separate normal demo traversal from disposable mutation tests and service-internal diagnostics. Runtime internal secret is injected locally/CI, not exported with the collection.

Produce sanitized JSON/JUnit results and a request/feature coverage table. Run the final exported collection from a clean environment to prove it is importable and reproducible, not just individual manual requests.

## 13. Question 9 — concrete CI/CD decision

Default target is Docker Compose on a GitHub-hosted Ubuntu runner. On pull requests and pushes affecting this stage/workflow, build both Java services and frontend, run unit/integration tests, build images and deploy the tested images to the runner's Docker engine. After readiness, execute Postman and browser smoke tests against that deployed stack. Upload sanitized test reports/screenshots/logs; teardown test resources in an always-run step. This is an actual temporary Docker deployment, not persistent public hosting or automatic deployment to this laptop.

Use the identical Compose system for a separately recorded local Windows Docker deployment. Provide macOS instructions and portable scripts. This demonstrates deployment on the laptop too, but local manual execution must not be described as an automatic GitHub deployment to the laptop.

Pipeline jobs: validate/contracts → Java/Angular tests → Docker image builds → compose deployment → health/migration/seed readiness → Postman/end-to-end smoke → evidence. Fast independent checks may run in parallel; deployment waits for all required checks. The full local QA suite also includes broker outages and visual/manual checks that should not be misrepresented as fully covered by a small CI smoke suite.

- Use least-privilege workflow permissions, dependency lockfiles, action SHA pins, timeouts and concurrency cancellation. No privileged self-hosted runner on the public repository. No paid registry/hosting requirement; load built images into the runner, avoid rebuilding different untested images after tests.
- Ports bind loopback; ephemeral credentials generated at runtime. Do not expose debug management ports publicly. Secret masking/redaction and sanitized artifacts.
- Compile/test failure prevents deployment. Health or post-deploy test failure fails the workflow and preserves useful artifacts before cleanup.
- Root workflow uses correct repository-relative paths with spaces avoided in scripts, explicit workdir and Linux-compatible filenames. Include a manual workflow_dispatch trigger.
- Before claiming Q9 complete, authenticate GitHub as needed, obtain authorization to publish the prepared commits/workflow if not already granted, run it remotely and inspect the actual green run. Current planning request does not authorize pushing changes. If publication/access is blocked, finish local work and report Q9 remote verification as blocked rather than claim completion.
- If the teacher explicitly requires a persistent target on the owner's physical machine, this default target must be revisited before submission. No silent self-hosted runner registration or remote-access installation. GitHub-hosted deployment is intentionally ephemeral and must be stated in the PDF.

## 14. Execution phases and checkpoint gates

Each checkpoint updates `docs/questions_7_9_progress.md` with date, changed paths, implementation facts, commands/results, screenshots/reports and open defects. Link a short stage entry from the existing progress file without rewriting previous evidence. Never check off work based only on code presence.

| Phase | Work in dependency order | Gate before moving forward |
| --- | --- | --- |
| P00 | Baseline preservation, open approved JPG, confirm versions, define route/event contracts and QA IDs | Written scope/contract baseline; isolated Docker resource names; reference accessible |
| P01 | Scaffold independently buildable services/frontend, migrations/schema users/volumes, basic Compose/health | Each service starts/builds independently; own-schema access only; no old app interference |
| P02 | Auth/session/CSRF, roles, company create/join, profiles/private CV | Role/owner negatives and CV security pass; unsaved profile values preserved |
| P03 | Builder jobs, Strategy search, lifecycle/version checks | Publish/filter/sort/deadline/ownership checks pass |
| P04 | Chain applications/snapshots/history, transitions and interview/reminder logic | Full backend workflow, terminal/concurrency/time/privacy tests pass |
| P05 | Explicit Observer, outbox/envelopes, Notification REST/inbox and RabbitMQ consumer | Real REST calls and async messages; duplicate/restart/outage tests pass |
| P06 | Editorial Navy tokens/shell/auth/onboarding/navigation | Open reference and browser screenshots; readable typography/mobile/keyboard shell review |
| P07 | Candidate job/profile/application/interview pages | Candidate real-data end-to-end journey and screenshots pass |
| P08 | Recruiter company/job/applicant/interview pages, inbox/account/states | Recruiter and second-company journeys; all 20 screen concepts covered |
| P09 | Realistic dataset/CVs/catalog, sliders, motion, hover/cursor, responsive refinement | Data audit and interaction/accessibility matrix pass; no fake controls |
| P10 | Complete Postman, full QA/failure/security/restart/cross-platform checks | All applicable tests pass; defects fixed and targeted retests complete |
| P11 | CI/CD workflow and local/remote Docker deployment evidence | Local green; remote actual run green or clearly recorded external blocker |
| P12 | Q7–Q9 concise PDFs/diagrams, README, final reference screenshots, clean demo reset | PDF text/render audit; clean-clone startup; preserved Q1–Q6; final release checklist |

Develop focused tests with each behavior, not only at P10. If UI/backend integration exposes a defect, fix it before documenting that feature as complete. No deadline or team schedule assumed.

## 15. QA matrix and release acceptance

“Test everything” means cover every implemented endpoint, route, business rule, service interaction and declared failure mode through this inventory; it is not a mathematical guarantee of no defects. Record pass/fail/not-run with evidence, never turn unrun checks into passes.

### QA-A: Java/domain and MySQL

- Builder/Strategy/Chain/Observer participant behavior and integration; real MySQL migrations on empty schema and repeat start, indexes/constraints and UTF-8 maximum-size snapshots.
- Auth registration/login/logout/session/CSRF, case-insensitive duplicates, malformed JSON/types/URLs, generic authentication failures and consistent error mapping.
- Both roles, unattached recruiter, same-company second recruiter, other company, another candidate, anonymous actor; ID tampering on every private entity/CV/notification.
- Publication/expiry exact instant, all status transitions including every forbidden skip/backward/terminal change, snapshot retention after profile/CV replacement, stale versions.
- Concurrent duplicate submissions, concurrent company join, profile edits, interview schedule versus rejection/withdrawal and competing status changes. Assert no duplicate history/outbox or scheduled terminal interview.
- Valid/max/oversized/non-PDF/encrypted/broken CVs, safe download names/private paths, file-storage failure without corrupting committed metadata; retained PDF hash after restart.
- UTC/IANA zone conversion and daylight-saving gap/overlap: ambiguous/nonexistent local times require a clear valid choice rather than silent conversion. Complete/cancel/feedback restrictions; scheduled-interview offer block.
- Reminder 24h/start boundaries, duplicate scans, schedule-version changes, restarts and suppression for terminal interviews.

### QA-B: Distributed REST and RabbitMQ

- Trace a real browser application → committed outbox → broker → Notification-owned MySQL inbox → authenticated REST facade → recipient UI. Verify both same-company recruiters receive new-app notices and candidates receive only their own updates.
- Wrong/missing service credential denied; notification other-recipient read denied; Recruitment database account denied Notification tables and vice versa.
- Stop broker: application succeeds and event remains pending; restart broker: one visible notification per recipient. Stop Notification: queue retains events; restart consumer: delivery resumes.
- Duplicate event/replayed message and commit-before-ack simulation do not duplicate inbox entries. Rollback produces no deliverable event. Publisher unroute/nack/confirm timeout keeps outbox retryable.
- Invalid JSON/schema/oversized message goes to DLQ; bounded transient retries; inspected replay safe. No CV/feedback/secret in payloads/logs.
- Notification REST timeout yields recoverable inbox error while other workflows function. UI eventually refreshes unread/read state without fixed-sleep assumptions.

### QA-C: Frontend and complete journeys

- Angular production build and focused form/service/guard tests. Browser console/page errors monitored and unexplained errors fixed.
- Visitor searches/filters/sorts → register candidate → profile/PDF → apply → snapshot/timeline → candidate withdrawal scenario.
- Register recruiter → create company/code-once → second recruiter joins → draft/publish/edit/close → review application → screening/interview → schedule → reschedule → complete/private feedback → offer/hire. Use separate application for reject/cancel.
- Candidate notification/interview view updates; private feedback absent from network responses, not merely hidden DOM. Stale sessions/logouts do not leave private content visible or controls active.
- Direct links/reloads, browser back/forward, query persistence, alternate record navigation, double-click submits, validation recovery, unsaved forms, upload while editing, failure/offline/retry and no-results cases.
- Every visible button/link/tab actually operates; no dummy dashboards, zero badges unrelated to records, generated image text as UI, decorative unavailable actions or inaccessible modal traps.

### QA-D: Visual, accessibility and performance

- All 20 concepts checked at 1440px and 390px, plus representative pages at 360/768/1024/1920px; no global horizontal overflow, overlap, clipped forms, hidden actions or illegible dense tables.
- Reopen the approved JPG; inspect actual screenshots for navy/ivory/gold consistency, serif/sans hierarchy, spacing, borders, form balance and visual continuity. Record justified departures needed for readable real content.
- Computed text-size audit: body 17px, ordinary table/input/nav >=16px, secondary >=15px. Browser 200% zoom/reflow, long names/company names, multiline errors and long descriptions tested.
- Hover, pressed, disabled, focus, loading and selected states; pointer highlight and custom sliders with mouse/keyboard/touch; reduced-motion mode disables decorative motion. Verify effect cleanup and no runaway timers/listeners.
- Keyboard-only main journeys, focus return/visibility, semantic labels, automated axe checks and contrast measurements. Fix serious/critical automated findings and manually inspect anything the tool cannot resolve.
- Check current Chromium and available Firefox/WebKit where runnable; document browser/OS coverage truthfully. Windows/macOS startup portability reviewed; do not claim a native macOS run without that environment.
- Inspect representative page performance for excessive layout shifts, unnecessary repeated API calls, heavy assets and long blocking tasks. Keep self-hosted font/image budgets sensible. Report measured results without inventing a performance score.

### QA-E: Packaging, delivery and final data

- Clean clone/archive install: no reliance on local global Angular/Maven caches; documented Docker setup from .env example works; no secrets or absolute Windows file links needed by recipients.
- Persist database/CV/inbox/read state over restart; stop/start does not reseed or reset dates. Explicit fresh demo reset only targets Q79 resources, then confirm expected readable catalog and login accounts.
- Container health, service isolation, private port exposure, volume permissions, graceful restart/recovery and Linux filename/script compatibility. Mac ARM64 image availability checked; actual native runtime limitations documented.
- Postman exported collection passes from fresh variables against Docker. CI deploys and verifies same images; remote run inspected. Version manifests, README commands and demo credentials agree with actual code/data.
- Final working demo contains only curated data. QA fixtures are isolated. Progress log includes remaining limitations and preservation checks.

Release rule: fix all discovered functional/security/data-integrity defects and serious accessibility issues in scope, then rerun the affected tests plus connected journeys. All core-feature acceptance rows must pass. If an external account/environment prevents a required check, state the precise blocker and do not label the entire project fully verified.

## 16. Answer PDFs and documentation

Each PDF is a concise direct answer about the actual implementation, with readable diagrams and important excerpts; no assistant narration, installation diary, fictional success claims or broad tutorials. Keep editable Markdown and PlantUML next to the named PDF. Generate PDFs only after code/tests establish the facts.

Question 7: service responsibilities/owned data, component and deployment diagrams, one end-to-end REST sequence, selected real endpoint/code excerpts, Docker run steps and Postman coverage summary. Briefly map the four retained patterns to their service classes.

Question 8: publisher/queue/consumer architecture diagram and transaction/delivery sequence, actual envelope example, focused outbox/publish/consume/idempotency excerpts, explanation of eventual consistency and concise failure/recovery observations.

Question 9: pipeline stages diagram, relevant workflow excerpts, trigger/build/test/deploy details, Docker target explicitly identified as ephemeral runner plus local reproducibility, real run/result reference and key deployment checks.

Extract text from every PDF and render/inspect every page: no cut-off code, tiny diagram labels, broken glyphs, blank pages, orphan headings, stale names, wrong paths or confidential data. Split diagrams across purposeful pages only when labels otherwise become too small. Include actual measured evidence only where it directly answers the question. Target clarity rather than an arbitrary page count.

Final README for nontechnical users: requirements → download/extract → Docker running → copy/generate settings → start → wait → open URL → demo account table → guided role examples → stop/restart → optional reset warning → troubleshooting. Also provide developer tests and service/event documentation separately.

## 17. Research informing decisions

- [RabbitMQ reliability](https://www.rabbitmq.com/docs/reliability) and [acknowledgements/confirms](https://www.rabbitmq.com/docs/confirms): publisher confirms and consumer acknowledgements address different delivery boundaries; retries can yield duplicates, so inbox writes must be idempotent.
- [GitHub Actions secure use](https://docs.github.com/en/actions/reference/security/secure-use): public-repository self-hosted runners expose the host to untrusted workflow execution. Use GitHub-hosted ephemeral Docker deployment for this plan; persistent laptop deployment is not silently assumed.

These are implementation planning sources, not a requirement to add a references section to the answer PDFs.

## 18. Ready-to-use /goal

The text below is a launch prompt for the user to send. Writing this plan does not start the goal or authorize publication.

```text
/goal Implement questions 7, 8 and 9 of the Recruitment and Job Application Platform following project/docs/questions_7_9_implementation_plan.md completely. Rebuild the app from scratch inside project/part7-9/part7-9Implementation, preserve the existing web_app and questions 1–6, and keep the approved business rules and four Java design patterns. Use the Editorial Navy design at project/part7-9/designs/01-editorial-navy.jpg: open and inspect the image during implementation and compare actual screenshots to it. Deliver readable, responsive Angular screens with the specified typography, accessible animations, hover/cursor effects, customized salary sliders and enhanced navigation. Implement independently deployable Spring Boot Recruitment and Notification services, owned MySQL schemas, authenticated REST communication, reliable RabbitMQ messaging, Docker startup and full Postman coverage. Seed coherent realistic fictional companies, candidates, jobs, CVs, applications, interviews and notifications, with documented working demo accounts. Build and verify the GitHub Actions Docker deployment pipeline, reporting any GitHub publication/access blocker honestly. Produce concise accurate question7.pdf, question8.pdf and question9.pdf with diagrams and important actual implementation excerpts in their respective folders. Maintain the progress log at each checkpoint. Run all QA gates in the plan, inspect all pages visually at desktop and mobile widths, fix discovered defects, and finish only when required checks pass or a precise external blocker is reported. Do not silently publish to GitHub or change unrelated databases/files; ask only when required information or authorization genuinely blocks progress.
```
