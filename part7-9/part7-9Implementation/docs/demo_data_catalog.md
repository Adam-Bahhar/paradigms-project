# Demonstration dataset

All identities, companies, vacancies and PDF CVs are fictional but coherent. Salaries are monthly gross EUR. Dates are relative to the first seed run and do not silently change on restart.

Public demonstration password for all accounts: `DemoRecruit!2026`. Never use it outside this demo.

| Role | Name | Email | Company |
| --- | --- | --- | --- |
| Recruiter | Olivia Bennett | olivia.bennett@northstar.example | Northstar Labs |
| Recruiter | Radu Ionescu | radu.ionescu@northstar.example | Northstar Labs |
| Recruiter | Laura Popescu | laura.popescu@meridian.example | Meridian Digital |
| Recruiter | Victor Marin | victor.marin@bridgewater.example | Bridgewater Systems |
| Recruiter | Sophie Turner | sophie.turner@example.com | Not attached |
| Candidate | Emma Wilson | emma.wilson@example.com | — |
| Candidate | Alex Marin | alex.marin@example.com | — |
| Candidate | Sofia Patel | sofia.patel@example.com | — |
| Candidate | Daniel Reed | daniel.reed@example.com | — |
| Candidate | Mia Chen | mia.chen@example.com | — |
| Candidate | Andrei Dima | andrei.dima@example.com | — |

## Reusable demo company codes

- Northstar Labs: `NORTHSTAR-TEAM-2026` (deliberately public fixture; only a hash is stored).
- Meridian Digital: `MERIDIAN-TEAM-2026` (deliberately public fixture; only a hash is stored).
- Bridgewater Systems: `BRIDGEWATER-TEAM-2026` (deliberately public fixture; only a hash is stored).

## Expected inventory

3 companies, 5 recruiters (4 attached), 6 candidates/CVs, 12 jobs (10 published, 1 draft, 1 closed), 12 applications, 5 interviews (3 scheduled, 1 completed with private feedback, 1 cancelled). One scheduled interview begins within the 24-hour reminder window.

Application stages: 2 submitted, 2 screening, 3 interview, 1 offered, 1 hired, 2 rejected, 1 withdrawn. No terminal application has a scheduled interview. All applications retain their submitted profile/CV.

The source of truth is `services/recruitment-service/src/main/resources/demo-data.json`. Seeding is opt-in and versioned. It refuses to overwrite an existing nonempty unseeded database.

Submitted profile snapshots refer to CVs uploaded before the historical application dates. Seeded application notifications retain those historical event times, while the outbox records the current import time. Interview times and application histories are validated together before final demonstration acceptance.
