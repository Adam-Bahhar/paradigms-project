# Recruitment — questions 7–9

This application uses Editorial Navy styling and independent Recruitment and Notification services. The original application remains in `../../web_app`.

## Start on Windows

1. Install Docker Desktop and start it. Use Linux containers.
2. Extract/download the complete project. Open PowerShell in this folder (the folder containing `compose.yaml`).
3. Run `powershell -ExecutionPolicy Bypass -File scripts/setup.ps1`. This generates private local connection settings, preserving an existing `.env`.
4. Run `docker compose up --build -d --wait`. The first run downloads images and dependencies and may take several minutes.
5. Open <http://127.0.0.1:4300> after all services are healthy.

## Start on macOS or Linux

1. Install and start Docker Desktop (or Docker Engine with Compose on Linux).
2. Open Terminal in this folder.
3. Run `sh scripts/setup.sh`.
4. Run `docker compose up --build -d --wait`.
5. Open <http://127.0.0.1:4300>.

No local Java, Node, Maven or MySQL installation is needed for the container application. Do not copy the author's laptop database credentials. Generated secrets remain in your local `.env`.

## Demonstration accounts

All accounts use the deliberately public demo password **DemoRecruit!2026**.

| Account | Email | Purpose |
| --- | --- | --- |
| Candidate | emma.wilson@example.com | Profile, PDF CV, applications and interviews |
| Recruiter | olivia.bennett@northstar.example | Northstar jobs and applicants |
| Second recruiter | radu.ionescu@northstar.example | Same-company access |
| Other company | laura.popescu@meridian.example | Meridian company isolation |
| Unattached recruiter | sophie.turner@example.com | Create/join company |

See [the full data catalog](docs/demo_data_catalog.md) for all accounts and reusable demo company codes. People, companies, vacancies and CVs are fictional but meaningful. Dates are relative to the first seed run; a restart preserves records and does not rewrite dates.

## Try the platform

1. Sign in as Emma to see her saved profile, PDF CV, applications, interview and notifications.
2. Sign out and sign in as Olivia to review Northstar's jobs and applicants. Radu sees the same company records; Laura sees Meridian's records.
3. Use Sophie to try creating a company or joining one using a demo company code from the catalog. Registration also lets you create your own candidate or recruiter account.
4. To demonstrate a complete new journey, publish a job as a recruiter, apply as a candidate with a profile and CV, and then move the application through screening and interview. Complete interviews only after their start time; resolve all scheduled interviews before offering the role.

## Daily use

- Stop: `docker compose stop`.
- Resume: `docker compose start --wait`.
- View status: `docker compose ps`.
- Diagnose startup: `docker compose logs --tail=80 recruitment notification` (do not share private settings).
- Release containers while preserving records: `docker compose down`.

The web port is loopback-only. If 4300 is occupied, edit `APP_PORT` in `.env`, rerun `docker compose up -d`, and use that port in the browser. MySQL and RabbitMQ are private by default. Local HTTP is intended for demonstration; public hosting requires HTTPS and an appropriate operational security review.

## Reset only this demonstration

This permanently removes the Q7–Q9 database, inbox, queue and uploaded CV records, including your edits. It does not reset the original `web_app`. From this folder, run `docker compose -p recruitment-q79 down -v`, then `docker compose -p recruitment-q79 up --build -d --wait`. Keep the existing `.env`. The fresh seed creates the documented accounts and future dates again. Use this reset only when you want to discard the current demonstration data.

## Questions and implementation

- [Question 7: microservices](../q7/question7.pdf)
- [Question 8: RabbitMQ](../q8/question8.pdf)
- [Question 9: CI/CD](../q9/question9.pdf)
- [API and Postman coverage](docs/api_coverage.md)
- [Four Java patterns](docs/pattern_map.md)
- [Demo account and data catalog](docs/demo_data_catalog.md)

## Reproduce the API tests

Use a disposable QA deployment: the tests create extra accounts, jobs and applications. Install Postman desktop or Postman CLI 1.97.1. Import `postman/recruitment.postman_collection.json` and `postman/local.postman_environment.json`. In desktop Postman, set the working directory to this implementation folder and allow access to the included PDF fixture. Run the entire collection in order with the cookie jar enabled. Clear `runId` for a new run.

CLI, from this folder:

```text
postman collection run postman/recruitment.postman_collection.json -e postman/local.postman_environment.json --working-dir . --reporters cli,json --reporter-json-export evidence/postman-results.local.json
```

The collection creates independent QA users, obtains CSRF tokens, extracts created identifiers, and tests all public feature endpoints. The short completion scenario waits until its newly scheduled verification interview has started; it does not mark a future interview completed. Internal notification routes are exercised through the authenticated facade and Java integration tests. Raw local reports can contain session cookies; they are ignored by Git.

## Developer checks

Use Java 21 and Node 22.23.1. `npm ci`, `npm test` and `npm run build` run inside `frontend`. `npm run e2e` runs browser checks against port 4300; set `APP_URL` to another deployment URL when needed. Install test Chromium with `npx playwright install chromium` first. The Java service `mvn verify` commands require the isolated MySQL/RabbitMQ settings shown in the CI workflow; each service has an independent Maven wrapper and migration history. Do not point mutation tests at an unrelated database.

Additional operator checks use Python and `python -m pip install -r scripts/requirements-qa.txt`. The scripts `qa_api.py`, `qa_concurrency.py` and `qa_recovery.py` are explicitly for disposable QA deployments. Recovery deliberately stops/restarts this Compose project's broker/services; never run it concurrently with normal mutation tests.

For local broker diagnostics, add the debug overlay:

```text
docker compose -f compose.yaml -f compose.debug.yaml up -d --wait
python scripts/queue_ops.py inspect
python scripts/queue_ops.py replay --event-id THE_INSPECTED_EVENT_ID
```

Debug ports bind only to loopback: RabbitMQ management 15685, AMQP 15684, Recruitment 18080 and Notification 18081. `queue_ops.py` reads local credentials from `.env`, shows metadata without private bodies, and replays only the explicitly selected inspected event. It preserves the event ID, confirms publication before acknowledging the selected dead-lettered delivery, and leaves unselected records queued. Invalid envelopes must be corrected before replay. Remove debug exposures by running the default Compose file again. These are operator tools, not public app features.

## Verification status

The progress record at `../../docs/questions_7_9_progress.md` distinguishes fresh passing checks, pending acceptance work and external blockers. The workflow at `../../.github/workflows/part7-9-ci.yml` deploys to an ephemeral GitHub-hosted Docker runner; it is not permanent hosting or a self-hosted runner on your machine. Remote execution passed in [run 47434048390](https://github.com/Adam-Bahhar/paradigms-project/actions/runs/47434048390) for commit `37b453c`: 27 Java cases, 111 HTTP requests / 65 Postman assertions, API/concurrency checks and 7 browser tests. The runner deployed the built images and cleaned up its temporary stack. Native macOS execution has not been performed on this Windows laptop.
