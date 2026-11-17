# Implementation Master Plan

Version: 0.1 — 2026-11-05  
Scope: exercises 1–6. No application implementation is claimed by this plan.

Question 5 execution detail: [question_5_implementation_plan.md](question_5_implementation_plan.md). It expands CP-02 through CP-09 and the question 5 part of CP-11 with settled rules, API/data/UI contracts, ordered work packages and acceptance evidence. Question 1–4 artifacts remain the academic design baseline.

## 1. Working rules

- Implement the Angular frontend using the user-selected **Executive Navy** visual direction in [frontend_design.md](frontend_design.md); compare screenshots against its reference during frontend verification.

- Follow [SRS.md](SRS.md) for behavior and [app_architecture.md](app_architecture.md) for design.
- Record **every completed implementation step** in [progrss_check_points.md](progrss_check_points.md): changes, files, verification, result, and next step. Record partial/failed work honestly.
- Keep work small enough to review and demonstrate. Do not add unrequested production infrastructure.
- Keep documentation/UML aligned with the implemented Java participants. Do not count a feature as complete because only its screen, only its API, or only its documentation exists.
- Deliver written question answers as well-formatted PDFs in their question folders; retain Markdown sources for editing and visually check PDF exports.
- Use focused tests for meaningful business rules and integration boundaries, plus a repeatable manual demo. Record checks actually run; never equate planned checks with passing checks.
- Current deadline, team size, and submission format remain deferred. This plan uses dependency order, not invented dates.

## 2. Ordered checkpoints

| Checkpoint | Work | Completion evidence |
| --- | --- | --- |
| CP-00 — Baseline | Establish SRS, architecture, plan and progress record; identify defaults/open questions. | Four linked documents exist; scope matches user choices. |
| CP-01 — Design package | Finalize key rules/API contract; write exercise 1–2 answers; draft integrated class diagram and two sequences. | Readable UML source and exports; four patterns mapped to classes; no isolated pattern-only class diagrams. |
| CP-02 — Workspace/toolchain | Inspect Java/Maven, Node/Angular and MySQL availability; select compatible versions; scaffold backend/frontend; configure migrations/proxy/environment examples. | Backend builds, frontend builds, MySQL connection and first migration succeed; exact commands/versions recorded. |
| CP-03 — Identity/company | Registration/login/logout/CSRF; candidate/recruiter profiles; create/join company; ownership rules. | Two same-company recruiters work; other-company/candidate requests are denied; session flow works through Angular. |
| CP-04 — Profiles/CVs | Profile editor, private PDF upload/download, metadata, retained application references. | Valid PDF survives restart; invalid/oversized upload rejected; unauthorized access denied. |
| CP-05 — Jobs/Builder/Strategy | Draft editor, publication/closure, public search/filter, both sorting strategies. | Jobs persist; required fields/deadline enforced; Builder used by creation; sorting choices visibly differ. |
| CP-06 — Applications/chain | Submission validation chain, snapshot/CV link, unique constraint, recruiter/candidate views, transition/history/withdrawal. | Happy path and failed handlers tested; duplicate race constrained; stale updates fail; old CV snapshot preserved. |
| CP-07 — Interviews | Schedule/reschedule/cancel/complete, private feedback, candidate view, terminal application handling. | Stage/time/ownership rules work; feedback hidden; cancellation and schedule version recorded. |
| CP-08 — Observer/notifications | Explicit publisher/subscribers, after-commit dispatch, inbox/read state, reminders and deduplication. | Relevant recipients notified; rollback emits none; scheduler avoids duplicates and stale/cancelled reminders. |
| CP-09 — Integration/review | Complete Angular flows; restart persistence; keyboard/mobile-width review; error paths and seeded demo. | Repeatable full demonstration; focused backend checks and both builds pass; limitations recorded. |
| CP-10 — Architecture evaluation | Write exercise 6; create three component plus three deployment diagrams; compare and recommend. | All alternatives include components, protocols, stores, flow, pros/cons and contextual conclusion. |
| CP-11 — Submission readiness | Reconcile questions 1–6, UML, code, README and evidence; prepare agreed deliverable format once known. | Rubric coverage reviewed; run instructions reproduced; actual open issues visible; user/teacher review not implied. |

Dependencies: CP-01 precedes implementation; CP-02 precedes CP-03; CP-03 → CP-04/05 → CP-06 → CP-07 → CP-08 → CP-09. CP-10 can be drafted after CP-01 but must be reconciled before CP-11. Notification integration hooks may be introduced earlier; CP-08 verifies their complete behavior.

## 3. Implementation steps within checkpoints

For each checkpoint, split work into a backend/domain step, meaningful verification, frontend integration where applicable, and a documentation/progress update. Give each recorded step a unique ID such as `CP-05.01`. Never overwrite the history of a failed step; append the correction and its verification.

Before scaffolding, inspect existing folders and local instructions. Do not overwrite user changes. Keep credentials in local configuration; commit only examples. Use MySQL for persisted acceptance checks rather than claiming an in-memory substitute proves MySQL behavior.

### CP-01 outputs

- `part1-6/q1/question_1.md`: identifies the four selected patterns and their application.
- `part1-6/q2/question_2.md`: pattern responsibilities, simpler alternatives, and tradeoffs.
- `part1-6/q3/class_diagram.puml` and `question_3.pdf`: integrated design with domain relationships, services and connected pattern notes; vector SVG/standalone PDF exports accompany the answer.
- `part1-6/q4/sequence_apply.puml`: submission, validation chain, persistence and after-commit observers; alternate failures.
- `part1-6/q4/sequence_interview.puml`: recruiter progression then scheduling; separate transactions, alternate failures. `question_4.pdf` includes explanations and both vector diagrams.
- Rendered SVG/PNG exports for review. PlantUML is the proposed source format; select a reproducible rendering method when creating diagrams.
- API contract with DTO fields and authorization, kept next to architecture or in an explicitly linked companion file if needed.

### CP-09 demonstration script

1. Register a candidate and two recruiters; place both recruiters in one company; create a second company for access checks.
2. Complete candidate profile, upload PDF, and verify private access.
3. Create/publish multiple jobs; demonstrate filters and both sorting strategies.
4. Apply once; show new-application notifications for company recruiters; repeat submission and show rejection.
5. Show candidate history; move application to screening and interview; show status notifications.
6. Schedule/reschedule interview; inspect candidate details and notification; show feedback only to recruiters.
7. Exercise reminder with a test clock/configured demo timing; show deduplication and cancellation behavior.
8. Complete interview, offer/hire or reject/withdraw through separate seeded cases; demonstrate terminal rules.
9. Restart backend and verify data/CV persistence; show other-company access denied.

Use fictional data and a synthetic PDF. A demo timing override must be explicit and must not change the documented default silently.

### CP-10 outputs

- `part1-6/q6/question_6.md` and its formatted PDF.
- UML component/deployment sources and exports for monolith, REST-centric microservices, and distributed event-driven alternatives.
- Explain that the current monolith recommendation does not waive the later mandatory microservices assignment.

## 4. Verification strategy

| Area | Focused verification |
| --- | --- |
| Pattern behavior | Builder field/default validity; both Strategy orderings/ties; handler forwarding/short circuit; observer recipients/event filtering. |
| Business integrity | Deadline boundary, lifetime duplicate rule, transition matrix, transactional history, stale version conflict. |
| Authorization | Own candidate data; company boundaries; CV download; private feedback; notification ownership. |
| Persistence/events | MySQL migration/startup; unique constraints; application snapshot; after-commit success versus rollback; restart persistence. |
| Interviews | Future time/end validation, application stage, reschedule version, terminal cancellation, reminder eligibility/uniqueness. |
| Frontend | Forms, navigation, status-specific actions, filters/sorting, upload errors, unread/read behavior and responsive basics. |

Select framework-specific commands after scaffolding and record them in `web_app/README.md`. Avoid brittle tests that merely duplicate getters/setters or cosmetic implementation choices. At checkpoint closure, run checks appropriate to the changed behavior and record actual output summaries.

## 5. Definition of done

A checkpoint is complete only when its listed behavior/artifacts exist, relevant checks pass, the application and UML/docs agree, limitations are recorded, and its progress entry includes evidence. Mark manual checks separately from automated checks. Failed checks remain open until fixed/retested or explicitly scoped out by a documented decision.

The overall stage is complete only after all exercises 1–6 are covered, the working demonstration is reproducible, and packaging requirements are known/met. No deployment, course submission, or teacher approval should be claimed without evidence.

## 6. Later-stage boundary

After first-stage completion, plan exercises 7–9 separately in `part7-9`: independently deployable services, inter-service contracts, Postman collection, Docker/run instructions, asynchronous broker communication, CI/CD and deployment evidence. Preserve current business behavior and pattern explanations during extraction. Do not start those steps implicitly from this plan.


## Presentation refinement — 2026-11-11

The user authorized implementing the UI review and a matching image logo/favicon. The completed presentation specification is maintained in `frontend_design.md`; implementation coverage, evidence and limitations are in `ui_refinement_report.md`. This work refines existing candidate/recruiter flows, dates, forms, navigation, responsive layouts and accessibility. It does not change the Q1–Q4 Java pattern design, recruitment lifecycle, company join-code flow or in-app-only notification scope. The latest validation checkpoint is appended to `progrss_check_points.md`.
