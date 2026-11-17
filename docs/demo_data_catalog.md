# Clean demonstration dataset — 2026-11-09

The user requested removing accumulated test records and replacing them with understandable data. The project application schema `recruitment_platform` was backed up and its business records replaced. Migration history and `recruitment_platform_test` were preserved; unrelated MySQL schemas were not changed. Private SQL backup and before-counts are under ignored `web_app/.backups`. Old generated CV files remain private on disk for backup restoration; they are not referenced or visible in the new dataset.

All people, companies, CVs and meeting URLs are **fictional examples**, not harvested personal data or live vacancies. Content is realistic and describes recognizable roles, skills and recruitment situations. Salary ranges are monthly gross EUR, as specified in the app.

## Dataset

- 3 companies: Northstar Labs (Bucharest), Meridian Digital (Cluj-Napoca), Bridgewater Systems (Timisoara).
- 4 recruiters, including two belonging to Northstar Labs to demonstrate shared company access.
- 6 candidates with professional summaries, skills, education, experience and readable generated PDF CVs.
- 10 published jobs: Junior Java Developer, Frontend Developer Intern, QA Engineer, UX Designer, Angular Developer, Customer Support Specialist, Product Analyst, Backend Software Engineer, Data Analyst, Technical Writer.
- 1 draft Graduate Software Engineer role and 1 closed Office Coordinator role for recruiter management demonstrations.
- 12 applications across submitted, screening, interview, offered, hired, rejected and withdrawn stages. Reasons and cover letters are readable rather than timestamp-generated fixture text.
- 3 scheduled online interviews, with future instants and explicit Europe/Bucharest zone. One is within the reminder window.
- In-app notifications generated through the application's own Observer paths. Reminder count may increase once the scheduler checks the first interview.

## Familiar login accounts

The existing documented demo password remains unchanged for these fictional accounts (see web_app/README.md):

| Role | Email | Display name / company |
| --- | --- | --- |
| Recruiter | recruiter@atelier.example.test | Alex Morgan / Northstar Labs |
| Recruiter | colleague@atelier.example.test | Maria Ionescu / Northstar Labs |
| Candidate | candidate@atelier.example.test | Jamie Taylor |
| Recruiter | recruiter@meridian.example.test | Daniel Popescu / Meridian Digital |
| Recruiter | recruiter@bridgewater.example.test | Elena Marin / Bridgewater Systems |

Other candidates: Emma Wilson, Oliver Martin, Sofia Patel, Lucas Bennett and Amelia Clark, with corresponding `firstname.lastname@example.test` emails. The `atelier` part of the familiar demo addresses is retained only to avoid changing login credentials; Executive Navy remains the active theme.

## Operation and safeguards

`docs/tools/refresh_demo_data.py` has separate reset and seed modes. Reset requires the explicit `--replace-demo-data` flag, a local URL matching exactly recruitment_platform, an expected table whitelist and a successful backup before deleting anything. Stop the backend for reset, restart without the demo seed profile, then run seed against an empty business dataset. Seeding uses authenticated application endpoints to create profiles, jobs, applications, transitions, interviews and notifications; database constraints remain intact. It refuses to duplicate an existing dataset.

This destructive refresh is not part of normal startup or testing. Do not run it casually after entering data worth keeping. Browser/HTTP test scripts create additional fictional fixtures; rerunning those against the visible demo database will add test records again. No broad test suite was rerun after this refresh, to keep the new public dataset clean.

Verification: expected database counts checked (10 users, 3 companies, 12 job records, 12 applications, 3 interviews, 6 CVs); anonymous job endpoint and rendered browser job directory show exactly 10 published positions. The frontend can require a fresh login because the backend was restarted and accounts were recreated.
