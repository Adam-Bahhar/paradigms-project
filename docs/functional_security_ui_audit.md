# Functional, security and UI audit — 2026-11-05

Scope: the agreed question 5 school proof of concept. Verification is evidence for the covered paths, not a claim of exhaustive correctness or complete security.

## Functional verification

- Seven unit tests exercise Builder creation, publication checks, both sorting strategies, deadline boundary, validation-chain short-circuit, terminal transitions, and Observer isolation/unsubscription.
- Twelve real MySQL integration tests cover retained submission snapshots/CVs, sorting/expiry, versions/history, transaction rollback with no event, observer failure, interviews/privacy/cancellation, hiring/feedback, reminder boundaries/deduplication, upload size/type validation, concurrent duplicate applications, and scheduling raced against rejection.
- Connected HTTP and browser flows exercise registration/session/CSRF, company create/join, job creation/publication/search, candidate profile/CV, application submission/status/history, separate interview scheduling, inbox/read state, withdrawal and interview cancellation.
- Restart verification retains application history/snapshot, PDF byte hash, inbox and reminder deduplication.
- Additional browser checks cover keyboard navigation, explicit network failure/recovery, daylight-saving conversion, readable input/navigation sizes, reduced motion, and candidate screens at 320, 768 and 1440px.

## Role and data authorization

The backend enforces authorization through IdentityService role/current-user/company checks in services, not merely Angular guards. Caller-supplied IDs never establish ownership.

Fifteen direct HTTP security assertions passed, including candidate denial from company/recruiter routes and mutations; recruiter denial from candidate routes; cross-company job mutation denial; unavailable draft hiding; private application/CV ownership; role-specific status/withdraw actions; notification ownership; blocked role alteration through profile input; session invalidation on logout; and HttpOnly session cookie. Missing session and missing CSRF are separately checked in the browser suite. Session credentials are not stored in browser localStorage.

Reproduction: `python docs/tools/security_q5.py`, with backend running. Fixtures are fictional and additive. Results: `part1-6/q5/evidence/security_audit.log`. Private CV bytes are stored outside public frontend assets and served through authorized attachment endpoints; submitted CV references survive replacements. Passwords are hashed and sensitive entity fields are excluded from DTOs.

## UI improvements

- 17px reading base; input text 17px, navigation about 15px, labels about 16px, and metadata about 15px. Badges/table headings enlarged to about 14px. Serif display hierarchy remains Atelier Edition.
- More comfortable form spacing, at least 44–48px common controls/touch targets, visible input/focus feedback, active navigation and a skip-to-content link.
- Subtle row, button and link hover states; short route/notice entrance effects. Reduced-motion replaces movement with a short fade and keeps focus/color feedback.
- Responsive wrapping for navigation/stages/filters, stacked detail columns, bounded table scroll areas, and improved wrapping for long content.
- Retried forms clear stale errors. Network errors remain actionable and can recover without reloading the whole browser.

Angular's dev server required a restart after adding the second global stylesheet; checks were rerun with the actual refinement styles loaded. A browser assertion verifies measured font sizes, rather than assuming CSS changes took effect.

## Alignment with docs and questions 1–4

The four patterns, their central participant names, and their interaction match questions 1–2. The complete design and concrete representation mapping are documented in `part1-6/q5/pattern_implementation_map.md`. The question 4 submission chain/after-commit sequence and separate status/interview transactions are exercised in tests. All original q1–q4 files are preserved by checksum.

Alignment is functional and architectural, not a claim that every diagram symbol maps to an identical Java field declaration: logical enum vocabularies use validated persistence strings; associations use foreign-key IDs; the grouped API/repository ports expand into feature classes; and reminder persistence has a transactional worker helper. These deliberate representation choices remain explicit. No selected pattern or agreed flow was removed.

## Practical security boundary

This is a local school application. Loopback HTTP is used; HTTPS/Secure cookies would be required for external hosting. Demo accounts are fictional and opt-in. No production penetration test, distributed reliability guarantee, broad browser/device certification, production rate-limiting or comprehensive account-recovery system is claimed. In-process events have no durable replay. MySQL/Flyway support advisories and dependency audit results remain recorded in the run guide. These limits must not be presented as security certification.

Current evidence and repeat commands are linked from `web_app/README.md` and the q5 report. Visual changes do not authorize new functional scope.
