# Questions 7–9 progress

## P00 — 4 December 2026

- Active implementation authorized through the user goal.
- Read the stage plan and inspected the existing baseline and pattern map.
- Recorded hashes of existing application/design files and pre-existing Git changes in `part7-9/part7-9Implementation/evidence/preservation-baseline.json`.
- New implementation folder isolated from the old application and databases.
- Editorial Navy reference is retained at `part7-9/designs/01-editorial-navy.jpg`; reopen for frontend work.
- Docker inventory: unrelated `adam-lab12-view` running; leave it untouched.
- Current work: scaffold and domain/service contracts. No feature or QA gate is yet marked complete.

## P01–P05 — backend foundation, partial — 4 December 2026

- Created independent Spring Boot services, own JPA models/migrations and MySQL accounts/schemas, session/CSRF authentication, company join codes, private PDF CV handling, jobs, applications, interviews and reminders.
- Implemented explicit Builder, Strategy, Chain of Responsibility and Observer participants, a transactional outbox, broker configuration and independent notification inbox with authenticated REST facade.
- Added curated JSON demo manifest, account catalog and PDF CV seeder; seeder runtime remains unverified.
- Fixed Linux init-script line endings and MySQL health check after a failed first startup. Isolated QA infrastructure is now running.
- Fresh tests passed: 6 pattern/rule tests, 4 Recruitment real-MySQL integration tests, 3 Notification real-MySQL integration tests. Broader QA is still pending. Reports are under each service target; checkpoint summary is in evidence/backend-checkpoint.json.
- Both service source builds passed before the final seed additions; Notification packaging subsequently passed. Check recruitment-package.local.log for the final Recruitment package outcome.
- Existing web_app, Q1–Q6 sources/PDFs and databases were not edited. New .env contains generated local secrets and is ignored.

## Pause checkpoint

User paused the goal. No Java application processes were launched. Docker QA containers recruitment-q79-qa-mysql-1 and recruitment-q79-qa-rabbitmq-1 remain available; the unrelated adam-lab12-view container was not changed. Do not restart or delete resources without inspecting actual state.

Next: inspect final package logs, run the new seeder and both services against isolated QA infrastructure, verify actual REST/queue delivery and HTTP security, then implement the Editorial Navy frontend. UI, Postman collection, broader QA, Docker app builds, CI workflow and question7/8/9 PDFs remain outstanding. Reopen part7-9/designs/01-editorial-navy.jpg before frontend work.

## P06–P09 — Editorial Navy frontend, partial

- Implemented all 20 screen concepts with role-specific navigation, reactive forms, typed API models, locally bundled Source Sans 3/Source Serif 4 fonts, navy/ivory/gold tokens and readable text sizes.
- Added responsive layouts, hover states, subtle entrances, reduced-motion handling, pointer-local button highlights, salary range controls with exact numeric inputs and explicit time-zone/DST conversion.
- Seeded services started successfully; live candidate login, 10 curated job listings, application listing and notification REST facade returned expected data.
- Angular production compilation passed. Three explicit timezone/DST unit tests passed.
- Playwright screen inventory passed across desktop screens and selected mobile screens after fixing mobile notification overflow. Screenshots retained in evidence/screenshots and inspected against Editorial Navy. Full mobile/accessibility/concurrency/outage QA remains pending.
- Connected UI journey is under diagnosis; no passing claim yet. Added portable secret-generation scripts and initial Docker startup README. Docker image pulls are in progress; inspect process/image state before retrying.
- New application remains separate; old application and academic PDFs were not edited.

## Connected UI workflow verification

- A fresh Playwright journey passed against live services: recruiter registration/company creation/code display, job draft/publication, candidate registration/profile/PDF upload without losing unsaved summary, application submission, screening/interview progression, interview scheduling, candidate DTO feedback privacy, cancellation, offer/hire and eventual inbox delivery.
- Fixed test navigation races: wait for editor heading before targeting Job title (the previous listing has a same-labeled filter), and wait for application detail URL before capturing it. No functional check was removed. Evidence: evidence/journey-run-fixed.local.log.
- Added accessible narrow-width/public-page scan; execution in progress at checkpoint. Portable startup README and PowerShell/POSIX generated-secret setup are now present.
- Remaining: full accessibility/mobile inventory, expanded domain/concurrency/outage/security QA, fresh Docker builds/deployment, full Postman collection, CI workflow/remote run, PDF answers, final curated demo reset and preservation audit.

- Accessibility test now waits for finite entry animations and font loading before measuring settled colors; measuring midway through a fade produced transient contrast failures. No contrast rule was disabled. Inspect evidence/accessibility-run.local.log for the final outcome.

## P10–P12 — Docker, API tests and answer drafts, partial

- Built all three application images and started the five-container stack on loopback port 4301. Health checks passed.
- Fixed production-only CSP/style-loader incompatibility by disabling critical CSS inlining; preserved the restrictive script policy. Rebuilt frontend and reran all three browser suites successfully against Docker: public accessibility, connected candidate/recruiter journey, all screen concepts at desktop/mobile widths.
- Live security/concurrency checks passed, including one-success/one-conflict duplicate submissions, private CV/application access, invalid/oversized PDFs, stale job edits, invalid transitions, offer blocking and terminal cancellation. Fixed cross-user notification read error mapping from 503 to 404 in Notification service; verified rebuilt container.
- Recovery checks passed: application commit during broker outage, pending delivery after restart, recruitment usability during inbox outage, durable delivery after consumer restart, and session/application/inbox persistence after service restarts. Do not run mutation suites concurrently with deliberate outage suites.
- Initial 56-request exported Postman run passed. Expanded to 65 requests including successful interview completion, private feedback and withdrawal; final expanded run underway.
- Added root GitHub Actions workflow with verified action commit pins; remote run remains unverified and unpublished. GitHub CLI has no authenticated account.
- Generated question7.pdf, question8.pdf, question9.pdf with maintained sources and diagrams. Final readability/excerpt review remains pending; Q9 explicitly distinguishes configured workflow from remote execution.
- Preservation check: 227 baseline files checked, zero differences. Evidence/completion-audit.json lists remaining acceptance work; goal not complete.

- Expanded exported Postman collection passed against Docker: 65 request tests, 111 HTTP requests including CSRF setup, zero failed assertions. Evidence: evidence/postman-docker-results.local.json. Added versioned event JSON schema and safe example.

- All 65 expanded Postman request checks passed against Docker. Raw local reports may contain session headers and are excluded from Git; a sanitized postman-summary.json retains counts/results. Stopped only the identified new-service development Java processes to release Windows JAR locks before final Maven verification. The containerized stack remains running.

- Final-source Maven verify passed for both services after releasing development JAR locks: Recruitment 6 unit + 4 MySQL integration tests, Notification 3 MySQL integration tests.
- Corrected the curated cancelled-interview example to include an INTERVIEW stage in its historical application path. A final clean demo reseed/build is still required to apply this source change to running demonstration data.
- Current continuation tasks: expand remaining plan-specific QA (reminder/concurrency/DLQ/replay, all authenticated accessibility/keyboard states), refine diagram readability and exact code excerpts, complete API/Postman traceability, validate CI configuration/clean startup/architecture manifests, then prepare a clean curated demo and request any necessary GitHub publication authorization for the actual remote run.

## Remaining acceptance checks — expanded verification

- Added and passed 4 deterministic reminder tests (24-hour/start boundaries, duplicate schedule key, version change, cancelled/completed/terminal suppression). Recruitment unit suite now has 10 passing tests.
- Added and passed 3 consumer unit tests for invalid-contract dead-lettering, commit-before-ack ordering and bounded retry exhaustion.
- Real RabbitMQ tests passed duplicate delivery, invalid-schema DLQ routing and explicit stable-ID replay. The operator helper uses publisher confirms and acknowledges only the selected replayed message; unselected deliveries are requeued on close.
- Real HTTP concurrency checks passed simultaneous company creation, stale job edits, schedule versus rejection, and competing profile updates.
- Authenticated accessibility/readable-size checks passed across candidate/recruiter pages; keyboard/menu, salary-slider, pointer effect and expired identity recovery passed. Firefox and WebKit public-route checks passed at desktop/mobile widths on Windows (not native macOS execution).
- Network-failure UI check passed with preserved filters/unsaved form text and a working same-query search retry. Added application-list retry button. These latest frontend changes still require final Docker rebuild/regression.
- Production npm dependency audit reported zero known vulnerabilities. API inventory now maps every public endpoint to passing Postman requests; internal routes map to facade/integration coverage.
- Added exact 5 MiB PDF acceptance, encrypted/oversized rejection and retained-CV byte/reference checks to the passing live API suite.
- Maintained answer PDFs now include separated readable producer/consumer diagrams and an authenticated REST sequence. Final PDF/clean-demo checks are still in progress.

## Demo chronology and final startup preparation

- Added a read-only demo integrity auditor covering expected counts/stages, terminal-interview rules, historical interview stages, salary/deadline consistency, snapshot JSON, CV upload-before-application dates, actual PDF byte hashes, inbox population and separate database privileges. Fresh-seed execution is pending.
- Corrected historical CV timestamps and application notification event times in the seed import. Event outbox creation/retry timestamps still reflect actual publication/import time.
- Added demo readiness health indicator: first startup waits for seed commit and pending outbox publication; after reaching readiness, later queue failures do not remove recruitment readiness. Final rebuilt image is in progress.
- Public PDF sources were revised to use corresponding implementation variable names/excerpts and larger A3 diagram pages; final render inspection remains pending. Added operator/debug/testing instructions and question-folder READMEs.
- Full completion still requires final clean extraction/deployment/data audit, final regression on current images, remaining static/package checks, and an actual authorized GitHub Actions run.

## User pause checkpoint — 4 December 2026

- Goal paused by user. Stop implementation and automatic testing.
- Latest completed checks: full 7-test Docker browser regression passed; Java verification passed with 10 Recruitment unit + 4 Recruitment MySQL integration + 3 Notification unit + 3 Notification integration tests. Later UI route-state/dirty-form improvements compile but still require final Docker rebuild/regression.
- Added and passed exact CV boundary/encryption/retention, case-insensitive email uniqueness, stale interview edits, invalid interview time/zone, meaningful in-person interviews and competing stage-update checks.
- Fresh native Windows extraction/startup passed on port 4302; demo integrity audit passed exact counts, dates/history, 6 PDF hashes, inbox population and schema isolation. Temporary clean stack was stopped after verification.
- Added relative typography/browser text scaling and fixed enlarged-title overflow. Text scaling at 34px root with narrow reflow passed. Full regression passed before the latest route-state improvements.
- Source images are digest-pinned; AMD64/ARM64 availability inspected for Maven/JRE/Node/Nginx. Added a 2-scheduler RabbitMQ limit for this small local deployment. Actionlint passed the root workflow.
- GitHub connector read-only access works as Adam-Bahhar and the existing public repository is available. Nothing was published; publishing permission is still required by the agreed plan before an actual remote workflow run. CLI remains unauthenticated, but connector access may be sufficient.
- A new real-MySQL reminder key/schedule-version integration test was written immediately before pause; it has NOT been executed. QA dependency startup was launched under process handle 87375. Reinspect its terminal/container state before any future action.
- Final pause state may include the default Docker stack on 4301, development Angular on 4300, and QA MySQL/RabbitMQ restarted for the pending test. No original application/Q1–Q6 files were changed.
- Resume next: inspect live processes/containers and logs, run the new reminder integration test, rebuild latest frontend and rerun required regressions, finish readable PDF/export checks, prepare the clean final demo on port 4300, update full acceptance evidence/preservation audit, and request permission to publish the prepared Q7–Q9 changes for actual GitHub Actions verification. Do not mark the overall goal complete.

## UML notation review — 4 December 2026

Corrected Q7 component, deployment and REST sequence views; Q8 publication and consumption sequence views; and the Q9 CI/CD activity diagram. Checked typed lifelines, guard labels, synchronous/asynchronous arrows, provided interfaces, deployment stereotypes, transaction constraints and decision/failure paths. Regenerated the existing question PDFs using vector diagrams. See `uml_notation_audit.md` for the notation checklist.

## Release audit — 4 December 2026

- Current Docker application runs at http://127.0.0.1:4300. Only its web entry port is exposed; MySQL, RabbitMQ and internal services are private. Temporary portable and QA stacks were stopped; unrelated containers remain untouched.
- Recruitment: 15 unit cases pass, including the complete stage-transition matrix, broker ACK/NACK/unroutable/timeout outcomes and CV storage failure. Five real-MySQL integration cases pass, including reminder key/schedule-version persistence. Notification: four consumer cases plus three real-MySQL integration cases pass. New tests do not alter production behavior.
- Seven browser regression tests pass on the final mobile-timeline image. All 20 concepts captured at desktop/mobile widths; vertical mobile stage timeline keeps all labels visible. Fonts, keyboard navigation, reduced motion, accessibility, network recovery and enlarged text checked. Native macOS runtime remains untested.
- Exported Postman run: 111 HTTP requests, 65 assertions, no failures. API/security suite and seven concurrency scenarios pass on the separately extracted portable deployment, including simultaneous company joins and scheduling raced against withdrawal/rejection.
- Broker/consumer outage recovery, duplicate delivery, inspected DLQ replay and restart persistence pass. Restart checks include retained CV bytes and notification read state.
- Native Windows Expand-Archive package extracted successfully; setup generated fresh credentials; docker compose up --build -d --wait built from that extracted context and started all services on 4302. Docker layer/base-image caches remained available; this is not a cache-free network installation.
- Final curated demo reset and read-only audit pass: 3 companies, 11 users, 6 CVs, 12 jobs, 12 applications, 5 interviews; all stage/history/salary/ownership invariants and six CV hashes pass. Notification count can increase once a scheduled reminder becomes eligible.
- UML PDFs regenerated in place and all 12 pages inspected: Q7 component/deployment/REST sequence, Q8 messaging components plus publication/consumption sequences, Q9 activity diagram. No clipped text, syntax errors or raster diagrams. Q1–Q6 and old web_app: 227 baseline hashes unchanged.
- Contract check covers 38 controller routes, DTO/role/owner/client traceability and Postman request mapping. CI actionlint passes. CI uploads allowlisted summaries/screenshots, excluding raw Postman cookies and Java XML system properties.
- Local performance sample: 17px body, no horizontal overflow, two initial API requests, about 389 kB transferred, no observed long tasks; desktop/mobile CLS 0 / 0.029. Local headless observations are not a general performance score.
- Remaining required gate: permission to publish the prepared stage/workflow and authenticated GitHub access, followed by an inspected successful remote Actions run. Q9 PDF states this boundary honestly. No stage changes have been published.

## External dependency — publication approval

Local release work is prepared. Across three consecutive continuation turns, remote CI verification remains blocked by pending authorization to publish the Q7–Q9 changes/workflow. No push has occurred. Resume after explicit publication approval and authenticated GitHub access; run the workflow, inspect its outcome, fix failures, and then add the real run URL/result to Question 9. The goal is blocked rather than complete. The clean local application remains available on port 4300.

## Publication authorization — 4 December 2026

Owner explicitly approved publishing Q7–Q9/workflow to a new GitHub branch and verifying the pipeline. Repository remains Adam-Bahhar/paradigms-project; main is unchanged. Current session has no repository connector tools and local gh is unauthenticated, so the GitHub CLI device authorization flow is pending. No credential or authorization code is stored in this record.

## Remote CI execution — 5 December 2026

GitHub CLI authentication succeeded as Adam-Bahhar. Published only the prepared stage/root entry/workflow to branch implementation/questions-7-9 (initial commit 943cb57); main and unrelated local Q1–Q6 edits remain untouched. First remote run 47433782095 failed during MySQL startup. Isolated init-script strict shell settings in a subshell for Linux sourcing semantics (37b453c); follow-up run 47434048390 is being inspected. No successful remote result is claimed yet.

## Final remote verification — 5 December 2026

- Run https://github.com/Adam-Bahhar/paradigms-project/actions/runs/47434048390 completed successfully for commit 37b453c918bca8faa9758fddca0806eb43e36167. Inspected GitHub job steps and downloaded the sanitized verification artifact.
- 27 Java cases passed (19 unit, 8 real-MySQL integration); Angular unit tests/production build passed; Docker images built and deployed; 111 HTTP requests and 65 Postman assertions passed; API security/concurrency and 7 browser tests passed. Report upload and ephemeral deployment cleanup succeeded.
- Fixed Linux init sourcing semantics in commit 37b453c after the initial failed run. No application requirement was removed.
- Question 9 now includes the actual run reference. Final follow-up changes contain documentation/evidence only and use [skip ci] to avoid retesting unchanged application/workflow source.
- Publication scope remains the new stage, workflow and README entry; main was not merged. Old web_app and Q1–Q6 preservation checks remain clean. Native macOS runtime remains untested.
