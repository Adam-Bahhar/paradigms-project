# Native Windows and macOS development

The root Docker setup is the recommended portable route. Native setup is useful for editing and debugging the source.

## Prerequisites

- Java 21 or newer, with `JAVA_HOME` set. The build compiles for Java 21.
- Node.js 22.12 or newer with npm; use the Node 22 release line for the documented environment.
- MySQL 8.4 or 9.4 running locally. The packaged demo uses 8.4; the original developer database uses 9.4.
- Maven is downloaded by the included wrapper. Internet is needed on its first run.

Create a project-only schema and user using your MySQL administrative account:

```sql
CREATE DATABASE recruitment_platform CHARACTER SET utf8mb4;
CREATE USER 'recruitment_app'@'localhost' IDENTIFIED BY 'choose_your_own_local_password';
GRANT ALL PRIVILEGES ON recruitment_platform.* TO 'recruitment_app'@'localhost';
```

Copy `web_app/.local.env.example` to `web_app/.local.env`. Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` to your own connection. The file uses literal `NAME=value` lines without surrounding quotes. Do not publish it. Flyway creates the tables; there is no database dump to import.

## Windows

In PowerShell from the extracted project root:

```powershell
cd web_app
.\run_backend.ps1 -Demo
```

Open another terminal in `web_app/frontend`:

```powershell
npm ci
npm start
```

## macOS / Linux

In Terminal from the extracted project root:

```sh
sh web_app/run_backend.sh --demo
```

Open another terminal in `web_app/frontend`:

```sh
npm ci
npm start
```

Using `sh` avoids relying on executable permission bits after ZIP extraction. Shell files and the Maven wrapper are published with LF line endings. PowerShell/CMD files use Windows line endings.

Open http://127.0.0.1:4200. The Angular development server proxies API requests to backend port 8080. Use `127.0.0.1` consistently for session cookies. Ordinary startup without demo data uses the same commands without `-Demo` / `--demo`.

## Verification commands

From `web_app/backend`, run `mvnw.cmd test` on Windows or `sh mvnw test` on macOS. From `web_app/frontend`, run `npm ci` and `npm run build`.

Database integration checks require a **separate** `recruitment_platform_test` schema and privileges for it. Use `run_backend.ps1 -Verify` or `sh run_backend.sh --verify`. Do not point integration tests at your working application schema.

With both services running, install Chromium using `npx playwright install chromium` from the frontend directory. The original connected workflow creates isolated demonstration records. The later `e2e/ui-refinement.spec.ts` expects the richer prepared review dataset described in its evidence; it is not a fresh-three-job-demo acceptance test.

PDF answers can be read on either OS. Their optional regeneration tooling currently expects Windows Calibri fonts and a local PlantUML JAR. Those tooling assumptions do not affect the web application's portable runtime.
