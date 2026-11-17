# Public distribution verification

Date: 17 November 2026

## Package

The public repository contains the maintained recruitment app, all Questions 1–6 answers and diagrams, planning documents, design assets, and a placeholder for the later Questions 7–9. Native Windows and macOS launchers are included alongside a portable Docker Compose deployment.

Local database credentials, private uploaded CVs, database files, backups, build/dependency caches, machine logs, browser traces and obsolete nested ZIPs are excluded. The third-party PlantUML JAR is downloaded separately for optional diagram regeneration; the finished PDF/SVG diagrams and their sources are included. Publication scanning found no matches for the local database passwords, token signatures or private-key headers in the selected files, including extracted PDF text.

## Fresh-container verification

The following checks ran against newly created, project-specific Docker volumes on this Windows machine using Linux/AMD64 containers. No host MySQL database or existing local CV storage was used.

- Docker Compose configuration parsed successfully.
- Angular production build completed inside Node 22.
- Maven packaged the backend using Java 21; all seven Java unit tests passed.
- MySQL 8.4 initialized successfully and Flyway created/validated the schema.
- Spring Boot served the API through Nginx and the packaged Angular frontend.
- Four Playwright checks passed: security boundary/keyboard navigation; the connected recruitment workflow and responsive layouts; daylight-saving conversion; and recoverable network failure.
- The connected workflow registered recruiter/candidate accounts, created a company and job, published the job, uploaded a synthetic PDF, submitted an application, advanced its status, scheduled an interview, checked notifications/privacy, and withdrew the application using the confirmation dialog.
- Backend restart retained the same published job IDs after the workflow.
- Shell startup scripts passed POSIX syntax checks; the PowerShell startup script parsed successfully.
- Official base-image manifests include Linux AMD64 and ARM64 for MySQL, Maven, Temurin, Node and Nginx. See `container_platforms.json`.

The local test used port 4300 to avoid conflicting with an existing development server; a fresh download defaults to port 4200. Structured results are in `distribution_verification.json`.

## Compatibility and limitations

The source archive uses ordinary ZIP paths, includes both startup scripts, and does not require executable bits to survive extraction: macOS users run `sh start.sh`. Docker Desktop supplies the Linux runtime on Windows and macOS, including Intel and Apple Silicon machines. Docker must be installed, running and able to download the official images/dependencies on the first build.

A physical macOS machine was not available for execution testing. The verified Linux-container workflow and both image architectures establish the portable deployment route; they are not a claim of physical testing on every OS/hardware combination.

The existing Angular bundle-size warning and Temporal/jsbi optimization warning remain visible. The optional PDF-regeneration scripts retain Windows-font assumptions; reading the provided PDFs and running the app do not depend on those scripts. Containers package the existing monolith and do not implement the separate Q7–Q9 business-service requirements.
