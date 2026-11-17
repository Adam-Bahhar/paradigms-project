# Progress, Steps and Checkpoints

Created: 2026-11-05. Filename intentionally follows the user's requested `progrss_check_points.md` spelling.

## Recording contract

This is the ongoing record of **what we have actually built, step by step**. Update it after each meaningful implementation/documentation step, not just at the end of a large checkpoint. Preserve earlier entries; append corrections and changed decisions. Do not record planned functionality as completed work.

Each step records:

- Unique step ID, local date, and checkpoint.
- Objective and concrete changes.
- Files/artifacts affected.
- Verification performed and observed result, including failures/not-run checks.
- Status: NOT STARTED, IN PROGRESS, BLOCKED, COMPLETE, or COMPLETE WITH LIMITATIONS.
- Remaining work and next step; link the relevant requirement IDs where useful.

Use Europe/Bucharest dates/times. Do not include passwords, session tokens, company join codes, private CV content, or access-bearing URLs in evidence.

## Current state

**Question 5 proof of concept implemented and verified for the local school scope. Question 6 architecture evaluation is also complete; final course packaging/submission remains separate.**

| Checkpoint | Status | Evidence / remaining work |
| --- | --- | --- |
| CP-00 Baseline | COMPLETE | Four foundational documents created; pending design defaults explicitly identified. |
| CP-01 Design package | COMPLETE | Questions 1–4 authored; question 5 detailed plan specifies API/rules and confirmed defaults. Setup/dependency verification remains CP-02. |
| CP-02 Toolchain/scaffolding | COMPLETE | Backend/Angular builds, MySQL connection, Flyway/JPA validation and local launcher verified. |
| CP-03 Identity/company | COMPLETE | Session/CSRF registration/login, company create/join and scoped permissions verified. |
| CP-04 Profiles/CVs | COMPLETE | PDF validation/size/privacy, retained CV reference and restart byte hash verified. |
| CP-05 Jobs/patterns | COMPLETE | Builder and both sorting strategies exercised through actual services and UI. |
| CP-06 Applications/chain | COMPLETE | Chain, snapshots/history, transitions, duplicate concurrency and rollback checks pass. |
| CP-07 Interviews | COMPLETE | Scheduling/rescheduling, feedback privacy, terminal cancellation and rejection-race checks pass. |
| CP-08 Notifications | COMPLETE | Observer callbacks/failure isolation, inbox, reminder boundaries and dedup checks pass. |
| CP-09 Integration | COMPLETE | 7 Java unit, 12 MySQL integration, 3 browser checks, screenshots and restart verification pass. |
| CP-10 Architecture evaluation | COMPLETE | Q6 PDF/Markdown, three architecture comparisons/recommendation, references, and six UML source/vector export sets. |
| CP-11 Submission readiness | IN PROGRESS | Questions 1–6 deliverables prepared; deferred course packaging/team/deadline and instructor submission remain. |

## Step history

### CP-00.01 — Assignment and workspace review — 2026-11-05

- Objective: understand SDT project 5 and separate the two assignment stages.
- Completed: read local PDF text, including project 5 on pages 10–11; identified exercises 1–6 and later exercises 7–9; inspected project folders.
- Artifacts: source `../SDT Project Details.pdf`; preliminary `../part1-6/PROJECT_UNDERSTANDING.md`.
- Verification: PDF extraction succeeded with pypdf; extractor reported object-offset warnings but project text was readable. No application tests were applicable.
- Status: COMPLETE.

### CP-00.02 — Implementation directories — 2026-11-05

- Completed: created `../web_app`; user added backend/frontend separation.
- Verification: directory listing confirmed `../web_app/backend` and `../web_app/frontend` exist.
- Status: COMPLETE. This establishes directories only, not working projects.

### CP-00.03 — Scope and pattern decisions — 2026-11-05

- Confirmed by user: small working app, registration/login, multiple recruiters per company, PDF CV uploads, English, Spring Boot/Angular/MySQL, questions 1–6 first, school-project complexity.
- Selected taught patterns: Builder, Strategy, Observer, Chain of Responsibility. Replaced the initial State proposal.
- User excluded simulated email; retained in-app notifications only. Strategy now handles job ordering by newest/deadline.
- Deferred by user: deadline, team size and submission format.
- Verification: reconciled decisions against conversation and preliminary understanding document. No code or behavioral checks exist yet.
- Status: COMPLETE.

### CP-00.04 — Foundational documentation — 2026-11-05

- Objective: create the four primary documents in a `docs` directory beside `web_app`.
- Created: [SRS.md](SRS.md), [app_architecture.md](app_architecture.md), [implementation_master_plan.md](implementation_master_plan.md), and this file.
- Completed: requirement IDs/acceptance criteria, roles/rules, four pattern participants, storage/session/event boundaries, ordered checkpoints, academic deliverables and verification plan.
- Design defaults recorded explicitly: company join code, role/membership limits, status transitions, 5 MiB PDF limit, reminder window, session authentication. These are not represented as explicit user confirmations.
- Verification: document existence, relative Markdown links and baseline consistency checked after creation; application builds/tests not run because scaffolding has not started.
- Status: COMPLETE.
- Next step: CP-01 — refine API/design defaults and author exercise answers plus integrated class/two sequence diagrams.

### CP-01.01 — Question 1 answer — 2026-11-05

- Objective: identify at least four design patterns for exercise 1.
- Created: [question_1.md](../part1-6/q1/question_1.md), using the user's existing q1 folder.
- Completed: named Builder, Strategy, Observer, and Chain of Responsibility, with categories and concrete application roles.
- Verification: reviewed against the course list and SRS; all four patterns match the agreed design. Local Markdown links checked.
- Status: COMPLETE. This is the written answer, not an implementation claim.

### CP-01.02 — Question 2 answer — 2026-11-05

- Objective: justify each selected pattern against a specific problem and simpler alternatives.
- Created: [question_2.md](../part1-6/q2/question_2.md), using the user's existing q2 folder.
- Completed: problem, planned participants, benefits, simpler alternatives, and costs for each pattern; integrated workflow and reference links. Updated the master plan to use the actual q1/q2 locations.
- Verification: reconciled participant names with architecture; checked notification scope, after-commit behavior, duplicate integrity, sorting semantics, and local document links. No application tests apply to these written answers.
- Status: COMPLETE. CP-01 remains IN PROGRESS because class/sequence UML and API contract are still pending.
- Next step: integrated class diagram and two detailed sequence diagrams for questions 3–4 when requested.

### CP-01.03 — PDF answers and presentation checks — 2026-11-05

- User requirement: question answers must be well-written PDF files. Keep Markdown as editable sources and PDFs as the presentation deliverables for subsequent questions too.
- Created: `part1-6/q1/question_1.pdf` (one page), `part1-6/q2/question_2.pdf` (three pages), and `docs/generate_answer_pdfs.py` for reproducible rendering.
- Completed: consistent A4 typography, headings, table layout, page numbering, margins, and clickable external references. Content retains the full explanations and comparisons.
- Verification: generated both PDFs successfully; rendered and visually inspected all four pages. Adjusted paragraph widow/orphan settings after spotting a trailing isolated line. PDF text/page checks performed after regeneration. Review images saved under `docs/pdf_review`.
- Status: COMPLETE. Application implementation remains unstarted.

### CP-01.04 — Question 3 integrated UML class diagram — 2026-11-05

- Objective: answer exercise 3 using the agreed SRS/design, integrating all four patterns in the full platform model.
- Created in `part1-6/q3`: `question_3.pdf`, editable `question_3.md`, `class_diagram.puml`, standalone vector `class_diagram.pdf`/`.svg`, overview `.png`, and regeneration README.
- Built: domain entities and multiplicities, status enums, representative attributes/operations, feature services, grouped HTTP/persistence boundaries, and explicit pattern notes connected to their participants. Included CV retention, status history, company recruiters, private feedback, reminders, and after-commit notification responsibilities.
- Verification: PlantUML rendered successfully using version 1.2026.9/bundled Graphviz; changed layout after inspecting an excessively wide first render. Visually inspected the final integrated overview and both explanation pages. Confirmed the three-page answer contains vector diagram text and all expected pattern/domain participant names.
- PDF layout: two A4 explanation pages plus one oversized, zoomable vector diagram page; standalone diagram supplied. Preview PNG is for overview, not detailed reading.
- Updated generator and master plan to use actual q3 artifact paths. Application code remains unimplemented; grouped controller/repository abstractions and future UML reconciliation are documented explicitly.
- Status: COMPLETE for the question 3 design deliverable. CP-01 remains IN PROGRESS for question 4 and the detailed API contract.
- Next step: question 4's two sequence diagrams when requested.

### CP-01.05 — Question 4 detailed sequence diagrams — 2026-11-05

- Objective: illustrate two primary use cases using the existing SRS, architecture and question 3 participant names.
- Created in `part1-6/q4`: `question_4.pdf` and `.md`; `sequence_apply.puml` and `sequence_interview.puml`; matching vector SVG/PDF and PNG previews; regeneration README.
- Built: numbered interactions, activation bars, request/security checks, eligibility chain, ownership/transition/time validation, transactional persistence, failure/rollback fragments, after-commit Observer delivery, recipient loop, and separate progression/scheduling transactions. Added parent-application concurrency requirement to architecture to prevent interviews racing terminal changes.
- Verification: both PlantUML diagrams rendered successfully; generated five-page answer (three explanation pages, two vector diagram pages); verified text extraction and key participant names; visually inspected both diagram overviews and all explanation pages. No application behavior/tests claimed.
- Updated master plan paths and shared PDF generator. Explanation review images are under `docs/pdf_review`.
- Status: COMPLETE for question 4. CP-01 remains IN PROGRESS for detailed API contract and remaining design defaults; questions 5–6 remain unimplemented/uncompleted.
- Next step: implementation preparation or question 6 architecture deliverables according to the user's next instruction.

### CP-01.06 — Detailed question 5 implementation plan — 2026-11-05

- Objective: produce an organized execution plan aligned with all existing documents, questions 1–4, PDFs and UML, without starting application implementation.
- Created: [question_5_implementation_plan.md](question_5_implementation_plan.md) and [q1_q4_preservation_checksums.json](q1_q4_preservation_checksums.json). Linked the plan from the master plan.
- Completed: scope/decision record, directory ownership, dependency/database gate, schema/constraints, input/lifecycle rules, company create/join-code flow, exact pattern participants, HTTP/DTO and screen contracts, locking/transactions, reminders, 16 ordered work packages, 20 verification groups, demo sequence, reporting/evidence requirements and SRS/academic traceability.
- Confirmed user choices retained: company join-code flow (user explicitly retracted removal instruction); application stages/no reapplication; PDF 5 MiB/retention and interview/reminder defaults; existing local MySQL server with project-only database. No feature was removed because of the mistaken instruction.
- Review: compared question PDFs and source artifacts with SRS/architecture/master plan. Documented intended controller/repository abbreviations and concrete implementation elaborations. Exact dependency patches and database access are explicit setup gates, not assumed successes.
- Verification: local Markdown links, FR-01–20 coverage, pattern/sequence participant presence, PDF readability through text extraction, and SHA-256 preservation of all 22 q1–q4 files checked. This is documentation verification; no application builds/tests run.
- Status: COMPLETE for planning; CP-01 design package complete. CP-02 onward remain NOT STARTED. Runtime is not implemented.
- Next step: Q5-01 / CP-02 toolchain, database connection/migration and scaffolding when implementation is requested.

### DESIGN-01 — Three frontend theme concepts — 2026-11-05

- Created three image boards under `docs/frontend_themes`: Ivory & Forest, Slate & Indigo, and Paper & Ink, each containing three app page designs. Included prompt set and concept limitations in the folder README.
- Used built-in image generation; revised the third option to a minimal professional light theme and different internal layouts following user steering. The initial dark draft is superseded and not included in the three final workspace options.
- Verification: visually inspected generated boards; all three final files copied into workspace. Rendering inconsistencies in illustrative actions/data are recorded in the README; SRS rules remain authoritative.
- Status: COMPLETE for design options; user selection pending. No application code or requirement changes.

### DESIGN-02 — Premium Atelier Edition — 2026-11-05

- User requested a more premium/luxurious direction using a design skill. Applied aesthetic-usability principles to typography, aligned grids, consistent control styling and restrained visual hierarchy.
- Created `docs/frontend_themes/atelier_edition/atelier_three_pages.png` and README with full generation prompt, palette/layout notes and illustrative-content limitations. Built-in image generation used; three wider desktop screens stacked vertically instead of three narrow columns.
- Verification: visually inspected all three screens for layout and role-appropriate actions; minor image-rendering caveats recorded in README. Original themes preserved, no automatic theme selection, application source and requirements unchanged.
- Status: COMPLETE for premium visual proposal; user choice pending.

### DESIGN-03 — Atelier Edition selected and remembered — 2026-11-05

- User selected Atelier Edition as the project's frontend theme and explicitly requested remembering it.
- Created `docs/frontend_design.md`: authoritative visual reference, starting CSS tokens, typography/spacing, page-layout mapping, responsive/accessibility expectations and review criteria.
- Linked selected design from SRS, architecture, master plan and question 5 execution plan. Previous theme-selection-pending entries are historical; this entry records the final decision.
- Preserved all earlier theme images and question 1–4 artifacts. No application code implemented. Added a scoped memory note under the user memory extensions directory.
- Verification: reference image exists and local links checked; selected direction is now consistent across active implementation documents.
- Status: COMPLETE for design selection; use Atelier Edition in future frontend work.

### Q5-01 — Toolchain, scaffolding and database access — 2026-11-05

- Started question 5 implementation. Scaffolded Angular standalone/router/CSS project and Spring Boot 3.5.16 backend with Maven, JPA, Security, Flyway, MySQL and PDFBox. Source targets Java 21 bytecode on installed JDK 25; Node 22.23.1 used for Angular.
- Connected successfully to existing MySQL 9.4 with user-provided local access; created project-only application/test schemas and separate project application account. Credentials are in ignored `web_app/.local.env`; root credential is not retained in project files.
- Created domain entities/repositories, schema migration, loopback configuration, private file storage settings and local launcher. Framework first compile found two incorrect imports, corrected; wrapper command quoting corrected for PowerShell.
- Status: IN PROGRESS. Database migration/runtime validation and builds are not claimed passed yet. Existing q1–q4 files preserved.

### Q5-02 through Q5-12 — Connected proof-of-concept implementation — 2026-11-05

- Implemented feature services/controllers/repositories for registration/session/CSRF, company create/join, candidate profiles/private PDF CVs, jobs, applications/history, interviews, notifications and reminder scheduling. Added explicit Builder, Strategy, validation-chain and Observer participants.
- Built Angular routes, guarded navigation, reusable reactive form panel and feature screens; wired Atelier palette/type/layout CSS, proxy and local launch commands. User reiterated limited proof-of-concept scope; no later-stage infrastructure added.
- Verification passed: Spring Boot startup with MySQL 9.4/Flyway/JPA validation; Angular production build; seven Java pattern/rule tests; real HTTP/MySQL smoke flow including two company recruiters, PDF submission, chain failures, status progression, notification recipients, interview privacy and withdrawal cancellation.
- Added `web_app/README.md`, `docs/tools/smoke_q5.py`, and q5 report source/PDF. Question 1–4 files remain unchanged. Persisted status/role strings are an explicit diagram-type deviation documented in report; pattern participant responsibilities and main sequences preserved.
- Status: COMPLETE WITH LIMITATIONS for code-level connected demonstration; overall verification still IN PROGRESS. Browser/responsive inspection, reminder boundary/restart tests, concurrency and failure-injection coverage are pending; do not claim these passed.
- Backend and frontend currently running locally on 8080 and 4200. No course submission, deployment or teacher approval claimed.

### Q5-13.01 — MySQL integration checks and repeatability corrections — 2026-11-05

- Added RecruitmentIT against the isolated project test schema, covering snapshot/CV retention and privacy, publication/sorting/expiry, stale transitions, rollback without callbacks, observer failure isolation, interview validation/privacy/reschedule/cancellation, feedback/hiring, reminder boundaries/versioning, PDF limits and two concurrency races.
- First run passed; repeat run exposed test-fixture ordering leakage and DATETIME(6) boundary precision. Corrected assertions to isolate their own jobs and truncated controlled reminder instants to database microsecond precision. No shared database cleanup was introduced.
- Final verification: 7 unit + 12 MySQL integration tests, zero failures/errors; Maven verify/package succeeded. Final log: q5/evidence/backend_verify.log. Expected injected observer and duplicate-constraint errors in logs are exercised failure paths, not unhandled test failures.
- Status: COMPLETE.

### Q5-14.01 — Browser fixes, Atelier review and actual UI evidence — 2026-11-05

- Fixed async loading-state rendering, reactive-form busy-state resets, interview input reinitialization, account input stability and explicit accessible control labels. Corrected private unavailable job behavior to return 404 and nullable employment-type UI typing.
- Added three Playwright checks covering security/keyboard navigation, registration/onboarding/jobs/profile/CV/application/interview/notifications/withdrawal, 390px layouts without horizontal overflow, and daylight-saving conversion. Visually inspected desktop/mobile screenshots against Atelier Edition.
- Final browser tests: 3 passed; final Angular production build passed. Actual screenshots and logs are in q5/evidence. Formatted maintained Java/TypeScript/CSS sources for readability. Production frontend dependency audit reported zero advisories; development tooling advisories are not claimed fixed.
- Status: COMPLETE for local Chromium school demonstration.

### Q5-14.02 — Restart persistence and opt-in demonstration — 2026-11-05

- Added additive demo-profile users/company/three jobs, no destructive reset. Added persistence_q5.py to retain a synthetic application/profile/CV/interview fixture across backend restarts.
- Verified application/history/snapshot, CV byte hash and inbox persisted; upcoming interview had one startup reminder. Reverified after a second restart: no duplicate reminder. Final HTTP/MySQL smoke workflow also passed against restarted backend.
- Demo source and run guide use fictional accounts only. Root/user-supplied DB credential is not included in project source or submission evidence. Actual project DB credentials remain ignored local configuration.
- Status: COMPLETE.

### Q5-15 — Question 5 report, mapping and completion — 2026-11-05

- Finalized q5 PDF/Markdown report, pattern_implementation_map.md, run/demo/test guide, evidence summary, screenshots and build/test logs. Dedicated report generator preserves q1–q4 exports. All 22 existing q1–q4 files match preservation checksums.
- Mapped actual Java participants to design; documented grouped controller/repository expansion, explicit foreign-key IDs, string persistence for logical enum vocabularies, and reminder worker transaction split. Main pattern responsibilities and both sequence flows are implemented.
- Status: COMPLETE for the agreed limited question 5 proof of concept. Questions 6–9, final course submission format and teacher approval remain outside this completion claim.

### Q5-15.01 — Final presentation/package verification — 2026-11-05

- Generated and inspected the question 5 PDF; adjusted appendix scaling after the first render pushed the tall mobile screenshot onto a separate page. Final PDF has eight pages, including four actual screenshot pages with no empty image-only spill page.
- Created Question5_source_and_report.zip with source, tests, diagrams/reference documents and selected evidence; archive CRC test passed. Manifest records file hashes. Local DB config/passwords, dependency/build directories, uploaded CV storage and browser session traces are excluded.
- Verified local documentation links and all 22 q1–q4 preservation hashes. Backend MySQL verify/package, Angular build, three browser checks, final HTTP workflow and two-restart persistence/reminder verification are green. Detailed evidence is in q5/evidence.
- Status: COMPLETE for question 5's agreed school proof of concept. Instructor submission and final first-stage packaging remain separate; question 6 not implemented by this work.

### Q5-AUDIT-01 — Functional/RBAC review and Atelier usability refinement — 2026-11-05

- Applied aesthetic-usability and accessible-animation skills. Added atelier-refinements.css with larger text, stronger hierarchy/contrast, focus/input/hover states, active navigation, skip link, responsive layout refinements and reduced-motion-aware transitions. Improved stale-error clearing on repeated actions.
- Rechecked backend unit/MySQL suites and connected browser flows. Added 15 direct HTTP role/ownership/session assertions and browser checks for 320/768/1440px layouts, measured font sizes, reduced motion and network-error recovery. Restarted Angular after global stylesheet configuration changed, ensuring actual new styles were tested.
- Audit scope, verified behaviors, security boundary and documented design-to-code representation differences are in functional_security_ui_audit.md. Original questions 1–4 remain preserved; no production security certification is claimed.
- Updated report/evidence/package to include current tests and actual screenshots. Status: COMPLETE for this local proof-of-concept audit and UI refinement, subject to the explicitly documented scope limits.

### CP-10.01 — Question 6 architecture evaluation — 2026-11-09

- Created part1-6/q6/question_6.md and 13-page PDF: modular monolith, REST-centric microservices and distributed event-driven alternatives; structure, ownership, interactions/data flow, failure behavior, deployment, advantages/disadvantages and contextual recommendation.
- Created six UML component/deployment diagrams with PlantUML sources, SVG/PDF vector exports and PNG previews. Current monolith and proposed alternatives are labelled distinctly. Added README and reproducible docs/tools/build_q6.py.
- Consulted official Microsoft/AWS architecture and RabbitMQ reliability documentation; linked supporting references in the answer. Recommendation preserves mandatory later Q7 microservices and Q8 messaging requirements.
- Verification: all six PlantUML files render, all report pages extract text, links and diagram sets checked, written/diagram roles reconciled, contact sheet and diagram previews visually inspected. Corrected initial label escaping and overlapping acknowledgement labels during rendering. Original application and q1–q5 deliverables unchanged.
- Updated architecture/master-plan/progress pointers. Status: COMPLETE for question 6 written/design deliverable. No distributed architecture implementation or course submission claimed.

### DESIGN-04 — Executive Navy alternative — 2026-11-09

- User requested another professional/formal design image. Created a three-screen Executive Navy board using built-in image generation; saved under docs/frontend_themes/executive_navy with prompt and proposal notes.
- Visually inspected job directory, candidate detail and recruiter review. Style uses navy/white/cool gray and clear sans-serif type. Illustrative data remains subordinate to SRS rules.
- Status: COMPLETE for the image proposal. No theme selection, implementation, or requirement change; Atelier Edition remains active.

### DESIGN-05 — Executive Navy selected and implemented — 2026-11-09

- User explicitly requested replacing the implemented Atelier Edition with the Executive Navy concept. Active design specification, SRS/architecture/plan pointers and frontend run guide updated accordingly; historical concepts retained separately.
- Replaced global CSS rather than layering another theme over it; removed atelier-refinements.css and its build entry. Added navy role-aware navigation/sidebar, white/cool-gray panels, sans-serif typography, job filter sidebar, applicant preview panel, formal page copy, stage indicators, responsive layout and reduced-motion-aware interaction states.
- Preserved all business APIs, Java patterns, authentication/authorization and company join flow. Existing q1–q4 artifacts remain unchanged. Actual executive_ screenshot evidence, updated Q5 report/package and Q6 theme label accompany the change.
- Verification: Angular production build and five browser tests pass; candidate and recruiter responsive checks include 320/768/1440px. Fifteen direct API role/ownership/session assertions pass. Reviewed desktop/mobile screenshots; adjusted workspace margins and filter labels during review.
- Status: COMPLETE for the authorized theme replacement. Executive Navy is now the active implementation direction.

### DATA-01 — Replace accumulated fixtures with clean demo data — 2026-11-09

- User authorized emptying application data and replacing it with understandable records. Stopped the project backend, verified a private SQL backup, cleared only recruitment_platform business tables, and restarted the backend. Flyway history, test schema and unrelated databases preserved.
- Seeded via real API workflows: 3 companies, 4 recruiters, 6 candidates with PDF CVs, 10 published jobs plus draft/closed examples, 12 applications at varied stages and 3 scheduled interviews. Familiar demo logins preserved. Data is fictional and clearly described in demo_data_catalog.md.
- Verification: schema whitelist/empty-state checks, expected row counts, public API result count and browser-visible job titles/count. No additive test suite run afterward. Old CV files retained privately for backup recovery, not referenced by new data.
- Added reset/seed utility with explicit destructive flag and backup requirement; excluded .backups from source packaging as well as Git. Status: COMPLETE. A fresh browser login can be needed after restart/account recreation.

## Open decisions and limitations

| Item | State / impact |
| --- | --- |
| Deadline/team/submission format | Deferred by user; no dates or final packaging invented. |
| Company join flow | Retained/confirmed by user; detailed create/join/hash/one-time code handling in question 5 plan. |
| Dependency/tool versions | Local tools inspected during planning; exact compatible dependency patches, server access and migrations still require CP-02 verification. |
| UML sources and exports | Question 3 class diagram, question 4 sequences and question 6 architecture diagrams created. |
| Runtime/build/tests | Q5 builds, tests, browser review and restart checks passed; see final evidence. |
| Notification durability | Planned local after-commit delivery has no durable replay guarantee; acceptable documented school-project limitation, to be demonstrated under normal operation. |

## Template for the next step

```markdown
### CP-XX.YY — Short action title — YYYY-MM-DD

- Objective / requirement IDs:
- Changes built:
- Files / artifacts:
- Verification run and observed result:
- Status:
- Limitations / remaining work:
- Next step:
```


### CP-11.01 — Responsive UI and interaction refinement — 2026-11-11

- Objective: implement all findings from the approved UI review while retaining Executive Navy and the school proof-of-concept scope.
- Built: compact navigation drawers, company/account context, mobile filter controls and applied chips, title-based job filtering, mobile applicant/interview cards, immediate applicant previews, semantic status badges, accessible progress stages and terminal notices, grouped job forms, local-zone deadlines, concise profile/CV panels, validation and password visibility, readable notifications, consistent controls/hover/motion and named confirmation dialogs.
- Files: Angular app shell, shared ui/form components, feature pages and maintained styles.css. Frontend design specification and implementation master plan updated.
- Alignment: existing Q1–Q4 Java design patterns, authorization/ownership, company create/join code, application lifecycle, PDF-CV snapshot behavior and in-app-only notifications retained. No Java business classes or academic answer PDFs changed by this presentation refinement.
- Status: implemented and verified.

### CP-11.02 — Original image identity and browser icons — 2026-11-11

- Built: generated people-and-opportunity image mark, installed in the header; matching 32px PNG favicon, multi-size ICO, 180px Apple touch icon, proper browser title and theme metadata.
- Files: web_app/frontend/public/brand/, public/favicon.ico and src/index.html.
- Exact generation prompt, original artwork and export descriptions: web_app/frontend/public/brand/README.md.
- Verification: artwork visually inspected, header image successfully loaded and favicon routes returned HTTP 200.
- Status: implemented and verified.

### CP-11.03 — UI verification and review evidence — 2026-11-11

- New targeted suite: 9 Playwright tests passed. Existing read-only regression subset: 4 passed.
- Responsive checks: 52 role/route/viewport combinations at 320, 390, 768 and 1440px without document horizontal overflow or recorded page runtime errors.
- Accessibility: 14 automated WCAG A/AA scans reported zero violations; includes navigation and applicant drawers and rejection confirmation. Focus entry/containment/return, Escape dismissal and reduced motion exercised.
- Behavior: local deadline/UTC conversion verified with an intercepted write; password validation/reveal, filter chips, terminal states, safe cancellation and network recovery verified. Demo business data preserved; the data-creating connected workflow was not run against the cleaned database.
- Production build passed. Approximately 626 kB initial raw assets exceed the 500 kB warning threshold but remain below the unchanged 1 MB error threshold. Existing Temporal/jsbi optimization warning remains documented; neither warning is hidden.
- Evidence: docs/pdf_review/ui_refinement/ test-run.log, regression.log, build.log, accessibility.json, recruiter-accessibility.json and screenshots. Scope/coverage/limitations: docs/ui_refinement_report.md.
- Runtime: backend and frontend restarted successfully; app available at http://127.0.0.1:4200.
- Status: complete. Automated accessibility scans do not replace assistive-technology usability review.


### CP-12.01 — Academic answer wording review, Questions 1–6 — 2026-11-17

- Reviewed and revised all six maintained Markdown answers and regenerated their PDFs.
- Removed delivery commentary, promises about future implementation, obsolete implementation-status statements, file-preservation claims and conversational wording. Retained substantive pattern justifications, technical explanations, transaction/failure semantics and architectural tradeoffs.
- Q5 verification distinguishes the original implementation evidence from the later UI checks. Q6 distinguishes the implemented monolith from proposed distributed alternatives.
- Added one maintained PDF-generation path for all six answers, including Java code formatting, repeated table headings and existing vector-diagram attachments. The legacy Q5 generator now reads the maintained answer rather than restoring hard-coded prose.
- Original answers and prior generator backed up in docs/.backups/answers-editorial-20261117-173926.
- Validation: all six PDFs open and contain extractable text; all 19 written pages rendered for review; no text extends beyond the checked horizontal bounds; all nine appended vector diagrams retain their original page sizes and extracted content. Python generator syntax checks passed.
- Evidence: docs/pdf_review/answer_editorial_20261117/verification.json and all_written_pages.png.
- Application implementation and business data were not changed.
- Status: complete.


### CP-13.01 — Public repository and portable distribution — 2026-11-17

- Prepared the complete maintainable project for the public Adam-Bahhar/paradigms-project repository. Secrets, private uploaded CVs, backups, generated/dependency directories, logs and redundant archives remain local.
- Added a root README with download links, Windows/macOS quick start and demo credentials; Compose, backend/frontend Dockerfiles and Nginx same-origin proxy; random per-install database credential generation; native POSIX backend launcher and cross-platform development instructions.
- Built and started the app in isolated Linux containers with MySQL 8.4. Seven Java unit tests and four browser checks passed, including the connected recruitment workflow. A backend restart preserved published jobs. All five official base images provide AMD64/ARM64 variants.
- Physical macOS execution was not available; compatibility is supported through the same Linux-container stack and architecture manifests. Existing author database/CV storage were not used.
- Publication file scan and cross-platform filename checks passed. Details: docs/distribution_verification.md and JSON results.
- Public source publishing and anonymous ZIP verification are recorded by the repository commit and archive validation result.
