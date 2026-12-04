# Paradigms Project — Recruitment Platform

Software Design Techniques coursework: a recruitment and job application platform built with **Spring Boot, Angular and MySQL**. The Java proof of concept demonstrates **Builder, Strategy, Chain of Responsibility and Observer** in connected recruitment workflows.

## Questions 7–9: microservices application

The separate implementation uses Recruitment and Notification services, RabbitMQ and the Editorial Navy interface. Follow [its Windows/macOS Docker guide](part7-9/part7-9Implementation/README.md) and open **http://127.0.0.1:4300**. Answers are in [part7-9](part7-9/README.md). The original application below continues to use port 4200.

## Download

- [Download the complete public project ZIP](https://github.com/Adam-Bahhar/paradigms-project/archive/refs/heads/main.zip)
- [Browse the repository](https://github.com/Adam-Bahhar/paradigms-project)

Extract the ZIP before running anything. Windows: right-click the ZIP and choose **Extract All**. macOS: double-click the ZIP in Finder. Open a terminal in the extracted `paradigms-project-main` folder. The ZIP contains source code, documents and assets; dependencies are installed during the first build.

## Run on Windows or macOS

Install and start [Docker Desktop](https://www.docker.com/products/docker-desktop/). On Windows use its **Linux containers** engine. The first build needs internet access to download official base images and dependencies. The same Compose setup is used on Windows, Intel Macs and Apple Silicon Macs; it does not depend on a host Java, Node or MySQL installation.

**Windows — PowerShell:**

```powershell
powershell -ExecutionPolicy Bypass -File .\start.ps1
```

**macOS — Terminal:**

```sh
sh ./start.sh
```

The startup scripts create an ignored `.env` with random local database passwords if it does not already exist, build the application, and wait for its services. No database password from the author's machine is distributed.

Open **http://127.0.0.1:4200**. If that port is occupied, change `WEB_PORT` in `.env`, then run the startup command again and open the new port.

For manual startup instead, copy `.env.example` to `.env`, replace both password placeholders, then run `docker compose up --build --detach --wait`. Existing `.env` settings and persistent volumes are retained on subsequent starts. Changing database passwords in `.env` does not change an already initialized MySQL account; keep the original values for that volume.

### Demo accounts

All three accounts are fictional demonstration users. Their shared demo-only password is **`AtelierDemo2026!`**.

| Email | Role |
| --- | --- |
| `recruiter@atelier.example.test` | Recruiter at Northstar Labs |
| `colleague@atelier.example.test` | Second recruiter at the same company |
| `candidate@atelier.example.test` | Candidate |

The demo creates three understandable job openings with deadlines relative to first startup. Candidates must complete a summary and upload a PDF CV before applying; the synthetic [fixture CV](web_app/frontend/e2e/fixture_cv.pdf) can be used for demonstration. To demonstrate company onboarding and the one-time join code, register new recruiter accounts.

### Stop, inspect and restart

```sh
docker compose ps
docker compose logs --tail=100
docker compose down
docker compose up --detach --wait
```

MySQL data and uploaded CVs persist in project-specific named Docker volumes. `docker compose down` keeps them. Do not use `down --volumes` unless you deliberately want to erase the Docker demo data. This deployment does not access or overwrite an existing host MySQL database or the author's local CV directory.

Only the frontend is published, bound to `127.0.0.1`; the database and backend are internal Compose services. This is a local demonstration setup, not a public production deployment. Three containers package a **single monolithic application** and its frontend/database; they do not constitute the separate business microservices from Questions 7–9.

## Functionality

- Candidate/recruiter registration, login, role checks and company ownership checks.
- Company profiles and recruiter join codes.
- Job drafts, publication, closing, filtering and interchangeable sorting.
- Candidate profiles and private PDF CV uploads up to 5 MiB.
- Application validation, immutable submitted snapshots, status history and terminal-state rules.
- Interview scheduling, changes, private recruiter feedback and in-app reminders.
- Candidate and recruiter inboxes with readable recruitment updates.
- Responsive Executive Navy interface, keyboard support and reduced-motion handling.

Notifications are in-app only. Email delivery and email simulation are excluded.

## Coursework files

| Folder | Contents |
| --- | --- |
| `part1-6/q1` | Selected design patterns — [PDF](part1-6/q1/question_1.pdf) |
| `part1-6/q2` | Pattern justifications — [PDF](part1-6/q2/question_2.pdf) |
| `part1-6/q3` | Integrated UML class diagram — [PDF](part1-6/q3/question_3.pdf) |
| `part1-6/q4` | Two detailed sequence diagrams — [PDF](part1-6/q4/question_4.pdf) |
| `part1-6/q5` | Java implementation explanation and evidence — [PDF](part1-6/q5/question_5.pdf) |
| `part1-6/q6` | Three architecture evaluations and six diagrams — [PDF](part1-6/q6/question_6.pdf) |
| `part7-9` | Reserved later-stage coursework |
| `docs` | SRS, architecture, plans, progress, design assets and review evidence |
| `web_app` | Maintained backend and frontend source |

The selected patterns are implemented within the existing recruitment design. Component/deployment diagrams for the distributed alternatives are proposals. Questions 7–9 are not implemented by this repository's local packaging.

## Native development without Docker

See [native Windows and macOS instructions](docs/cross_platform_setup.md). This path requires Java 21+, Node 22.12+ and MySQL. Database credentials are supplied locally; they are not included in the repository.

## Verification and distribution

The repository retains the recorded Java/MySQL, browser, security and UI evidence with their dates and scope. See [UI verification](docs/ui_refinement_report.md) and [distribution verification](docs/distribution_verification.md) for the current packaging checks and limitations. Existing local evidence does not establish testing on every physical OS or browser.

Local credentials, uploaded CVs, database files, backups, dependency caches, build outputs and obsolete nested ZIP packages are excluded from publication. Maven/Node dependencies are downloaded from their normal registries. The vendored PlantUML JAR is also excluded; the rendered diagrams and editable `.puml`/`.svg` sources remain available. Diagram regeneration requires installing PlantUML separately and making it available to the documentation scripts. Reading the PDFs or running the web app does not require it.
