# Recruitment Platform — question 5 proof of concept

For the portable Windows/macOS Docker setup, use the [project README](../README.md). Native macOS setup is documented in [cross_platform_setup.md](../docs/cross_platform_setup.md).

Spring Boot 3.5.16, Java 21 source level (verified with JDK 25), Maven wrapper 3.9.9, Angular 21.2, Node 22.23.1 and MySQL 9.4. Exact frontend dependency resolutions are in package-lock.json.

## Start locally

From `web_app`, run `./run_backend.ps1` in PowerShell. In another terminal, enter `frontend`, run `npm ci` once, then `npm start`. Open http://127.0.0.1:4200. Backend is loopback port 8080. Use the same hostname consistently.

Local DB credentials are read from ignored `.local.env` (DB_URL, DB_USERNAME, DB_PASSWORD); do not commit or share that file. A project-specific account is configured locally. The default database is recruitment_platform; Flyway creates/validates its schema. CVs persist in storage/cvs. Do not delete the database or storage to restart the app.

On another machine create a project-only MySQL schema/account and supply those three environment values. Never reuse production data. JPA validates the Flyway schema rather than recreating it. The test schema recruitment_platform_test is reserved for future database integration tests.

## Demonstrate the patterns

1. Register a recruiter and sign in. Create a company, copy its one-time join code. Another registered recruiter can join with that code.
2. Create a role, fill publication details and choose a future deadline in your local time zone. Publish it. Creation uses JobPostingBuilder.
3. Create another role with a different deadline. Browse public jobs and switch Newest first / Deadline soonest: JobSortStrategy implementations.
4. Register a candidate, write a profile summary and upload a valid PDF (maximum 5 MiB). Apply. Missing profile/CV, expired/closed jobs and duplicate submissions are stopped by the validation chain.
5. Sign in as recruiter, review the application, advance to screening then interview. Status history is persisted. Both company recruiters receive new-application notifications; the candidate receives status updates through Observer.
6. Schedule an interview with a future time and valid IANA zone. Candidate sees schedule details and notifications but no private feedback. Interviews within 24 hours receive a scheduler reminder; checks run every minute.
7. Withdraw/reject an eligible application and verify scheduled interviews become cancelled. Terminal applications cannot be changed or reapplied to.

No email, AI, payments, microservices or production infrastructure is implemented. This is the limited connected Java-pattern demonstration requested by question 5.

## Checks

- From web_app: `./run_backend.ps1 -UnitTests` — seven focused Java tests.
- From frontend: `npm run build` — Angular production compilation.
- With backend running, from project: `python docs/tools/smoke_q5.py` — real HTTP/MySQL workflow with fictional isolated fixture accounts. Requires Python PyMuPDF for a synthetic CV. This adds uniquely named demo records; it does not erase data.

## Full proof-of-concept verification

From web_app: `./run_backend.ps1 -Verify` runs seven unit and twelve MySQL integration tests. It uses recruitment_platform_test, checks the schema name, and creates isolated fixtures without destructive cleanup. Checks cover transactions, private CVs, reminders, concurrent duplicate submissions and scheduling raced against rejection.

With backend and frontend running, from frontend: `npx playwright install chromium` once, then `npm run test:ci`. Five checks cover security/keyboard navigation, the connected desktop/mobile flow, daylight-saving conversion, measured typography/reduced-motion, and network failure recovery. Actual logs, summaries and screenshots are in ../part1-6/q5/evidence. Desktop and 390px mobile screenshots were visually inspected. Other browsers/physical devices are outside this local school check.

From project: `python docs/tools/persistence_q5.py prepare`; restart the backend; run `python docs/tools/persistence_q5.py verify`. Verify may be repeated after another restart to check reminder deduplication. This checks application/history/snapshot, PDF byte hash and inbox persistence. Supporting Python scripts require PyMuPDF for synthetic PDFs.

## Opt-in demonstration

Run `./run_backend.ps1 -Demo` to add a company and three jobs. This never deletes records or resets passwords. Fictional school-only accounts use demo password `AtelierDemo2026!`:

- recruiter@atelier.example.test — company recruiter.
- colleague@atelier.example.test — second same-company recruiter on initial seeding.
- candidate@atelier.example.test — candidate; complete summary and upload a synthetic CV before applying.

Use new registrations to demonstrate the one-time company join code. Normal startup does not require the demo profile. On another machine copy .local.env.example to .local.env and configure only a local project account; credentials are never included in the source archive.

## Documented scope limits

Local events have no durable replay guarantee. Reminders require the backend to run. Search/sorting uses complete small lists. No real/simulated email or production deployment. Flyway reports MySQL 9.4 is newer than its tested support range; actual project migrations and MySQL checks passed. Production frontend audit reported zero advisories at check time; developer tooling may have separate advisories.

Fonts fall back to Segoe UI/Arial if Google Fonts is unavailable. Executive Navy governs palette, hierarchy and spacing, not fictional mockup text. Q1–4 are preserved; the q5 pattern map explains controller/repository and persistence representation details. The q5 PDF contains actual implementation and verification evidence.

Additional authorization audit: from project run `python docs/tools/security_q5.py`. Fifteen direct API assertions exercise role restrictions, data ownership, logout and session cookies. See docs/functional_security_ui_audit.md for scope and results.
