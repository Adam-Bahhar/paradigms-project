# Question 9 — Continuous integration and Docker deployment

## 1. Pipeline definition
The workflow is .github/workflows/part7-9-ci.yml at the repository root. Pushes and pull requests affecting the new stage trigger it; workflow_dispatch provides manual execution. It uses a GitHub-hosted Ubuntu runner, Java 21 and Node 22. Actions are pinned to commit identifiers and workflow permissions are limited to reading repository contents.

## 2. Build and test stages
The pipeline generates ephemeral credentials and starts isolated MySQL/RabbitMQ dependencies. Maven verify compiles both independent services and runs their unit and real-MySQL integration tests. npm ci installs the locked frontend dependencies; Angular unit tests and a production build follow. A failure prevents subsequent deployment steps.

## 3. Deployment and post-deployment checks
```yaml
- name: Build deployable images
  run: docker compose -p recruitment-q79-ci build
- name: Deploy tested images to runner Docker engine
  run: >-
    docker compose -p recruitment-q79-ci up -d
    --no-build --wait --wait-timeout 240
```

The runner starts the frontend, Recruitment, Notification, MySQL and RabbitMQ containers. Health checks gate readiness. Postman runs the exported feature collection against the deployed HTTP entry point, then API security/concurrency checks and Playwright exercise the workflows and accessibility. An allowlisted report contains test counts and results without session headers or credentials. Reports are uploaded even when a check fails; the final cleanup removes the temporary containers and volumes.

## 4. Deployment target and verified result
This is a temporary deployment to the GitHub runner's local Docker engine. It does not provide permanent public hosting and does not install a self-hosted runner on the owner's laptop. The same Compose application can be started locally on Windows or macOS using the README instructions.

GitHub Actions run 47434048390 completed successfully for commit 37b453c918bca8faa9758fddca0806eb43e36167 on branch implementation/questions-7-9. The inspected run built and tested both services and Angular, built images, deployed them to the runner's Docker engine, passed Postman/API/browser verification, uploaded reports and removed the temporary deployment.

Run evidence: https://github.com/Adam-Bahhar/paradigms-project/actions/runs/47434048390
