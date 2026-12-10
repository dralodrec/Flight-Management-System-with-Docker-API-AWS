# Sky Link — Screenshot Evidence

**Final Sprint | Deployment and integration record | December 9, 2026**

This evidence pack is organized for direct inclusion in the project repository. The PNGs are converted from the screenshots supplied in the project conversation; no screenshot contents have been altered. Dates and claims below are limited to what the screenshots establish. Historical troubleshooting and design references are kept separate from final deployment proof.

## Submission version

| Item | Recorded value |
| --- | --- |
| Website | [Sky Link on AWS Amplify](https://chore-amplify-cloud-deployment.d2jmk986i9inik.amplifyapp.com) |
| Frontend repository | [Deployment fork](https://github.com/dralodrec/flight-system-frontend) |
| Frontend source repository | [Upstream](https://github.com/feraszen/flight-system-frontend) |
| Frontend deployment branch | `chore/amplify-cloud-deployment` |
| Frontend deployed SHA | `0fed6658479bf5cc6c29ce9a781f7b02d26a0542` |
| Amplify deployment ID / status | `6` / `SUCCEED` |
| Completion time (UTC) | 2026-12-09 14:41:01 |
| Frontend PR | [#5](https://github.com/dralodrec/flight-system-frontend/pull/5) |
| Backend repository | [Spring Boot backend](https://github.com/dralodrec/Flight-Management-System-with-Docker-API-AWS) |
| Backend EC2 checkout | `main` / `224ab90d8c8328ec4bbace30edc9f35cf039a614` |
| Backend runtime | `flight-prod-backend-1`, image `flight-management-backend:production`, running |
| Backend image-to-commit traceability | Not independently verified; revision label absent in inspected container |

## Evidence status and gaps

- Verified: successful Amplify job 6 and exact frontend Git/AWS SHA match; EC2 backend checkout SHA and running production container.
- Verified historically: maintenance Docker ports, MySQL health, CORS preflight, backend merge, frontend PR #3 CI checks, automatic Amplify deployment trigger.
- Still needed for final acceptance: final deployed home, arrivals/departures, About us, mobile ticker, login and CRUD screenshots or Feras's documented acceptance results tied to job 6.
- Still needed: PR #5 target-repository CI evidence, backend unit-test evidence, AWS database evidence, Trello and demonstration video links, where applicable. No screenshots proving those items were supplied here.
- Production Compose file appears untracked on EC2; the running backend image revision is not recorded in the inspected container. Do not rebuild solely for evidence.
- Screenshots displaying actual environment credentials were excluded. No secrets should be committed. Rotate previously exposed credentials if still in use.

## How to use

Extract the ZIP at the repository root so that this file is at `docs/evidence/README.md`. If that folder already exists, merge the files without overwriting unrelated evidence. Link to this index from your main README using `[Deployment and integration evidence](docs/evidence/README.md)`. The first folder is the recommended core submission evidence; the remaining folders provide supporting history. Design references are optional and must not be presented as live acceptance proof.


## Final deployment and version evidence

### 01 Amplify Deployment 06

AWS Amplify deployment history and CloudShell output show job 6 succeeded, with its full commit SHA and completion time.

![01-amplify-deployment-06](01-final-deployment/01-amplify-deployment-06.png)

[Open full-size screenshot](01-final-deployment/01-amplify-deployment-06.png)

### 02 Github Frontend Commit Match

Local Git fetch and log show the same frontend deployment commit as Amplify, from merge PR #5.

![02-github-frontend-commit-match](01-final-deployment/02-github-frontend-commit-match.png)

[Open full-size screenshot](01-final-deployment/02-github-frontend-commit-match.png)

### 03 Ec2 Backend Source Version

EC2 checkout on main identifies the backend source SHA. The production Compose file is untracked; the default Compose status command fails due to missing variables. This is source-version evidence, not runtime failure evidence.

![03-ec2-backend-source-version](01-final-deployment/03-ec2-backend-source-version.png)

[Open full-size screenshot](01-final-deployment/03-ec2-backend-source-version.png)

### 04 Ec2 Production Container

Privileged Docker inspection shows flight-prod-backend-1 running with the production image. Revision label is blank; the precise source-to-image link is not proven.

![04-ec2-production-container](01-final-deployment/04-ec2-production-container.png)

[Open full-size screenshot](01-final-deployment/04-ec2-production-container.png)

## Backend Docker integration (FIX-001)

### 01 Isolated Maintenance Worktree

Separate maintenance branch and workspace; .env is ignored. Initial configuration checks produced no errors, before actual file changes were verified.

![01-isolated-maintenance-worktree](02-backend-docker/01-isolated-maintenance-worktree.png)

[Open full-size screenshot](02-backend-docker/01-isolated-maintenance-worktree.png)

### 02 Docker Config Validation

Explicit PASS messages for default configuration, Feras configuration and Git diff; only .env.example and docker-compose.yml shown modified. Docker socket permission error appears below those checks.

![02-docker-config-validation](02-backend-docker/02-docker-config-validation.png)

[Open full-size screenshot](02-backend-docker/02-docker-config-validation.png)

### 03 Port Conflict Diagnosis

Backend image built and MySQL became healthy, but backend host port 8081 was occupied. Historical troubleshooting evidence.

![03-port-conflict-diagnosis](02-backend-docker/03-port-conflict-diagnosis.png)

[Open full-size screenshot](02-backend-docker/03-port-conflict-diagnosis.png)

### 04 Isolated Containers Running

Maintenance MySQL healthy on host port 3308 and backend container running on 8082; internal ports unchanged.

![04-isolated-containers-running](02-backend-docker/04-isolated-containers-running.png)

[Open full-size screenshot](02-backend-docker/04-isolated-containers-running.png)

### 05 Cors Preflight Http 200

HTTP 200 preflight response with Access-Control-Allow-Origin for localhost:5173. This proves preflight behavior, not all authenticated CRUD methods.

![05-cors-preflight-http-200](02-backend-docker/05-cors-preflight-http-200.png)

[Open full-size screenshot](02-backend-docker/05-cors-preflight-http-200.png)

### 06 Backend Fix Merged

Git fetch and fast-forward to origin/main, commit 224ab90, clean maintenance working tree.

![06-backend-fix-merged](02-backend-docker/06-backend-fix-merged.png)

[Open full-size screenshot](02-backend-docker/06-backend-fix-merged.png)

## Frontend Git workflow and CI

### 01 Upstream Remote Fetch

Upstream and fork branches fetched locally; deployment branch comparison shows an additional fork merge commit.

![01-upstream-remote-fetch](03-github-frontend/01-upstream-remote-fetch.png)

[Open full-size screenshot](03-github-frontend/01-upstream-remote-fetch.png)

### 02 Feature Branch Synchronization

Remote branch list shows newly copied feature branches present in both remotes.

![02-feature-branch-synchronization](03-github-frontend/02-feature-branch-synchronization.png)

[Open full-size screenshot](03-github-frontend/02-feature-branch-synchronization.png)

### 03 Branch Commit Comparison

Bulk comparison shows zero behind for fetched branches; deployment branch one commit ahead. Historical snapshot.

![03-branch-commit-comparison](03-github-frontend/03-branch-commit-comparison.png)

[Open full-size screenshot](03-github-frontend/03-branch-commit-comparison.png)

### 04 Integration Pr02 Merged

PR #2 merged to the deployment branch; Checks: 0 is visible. Do not describe this PR as CI-validated.

![04-integration-pr02-merged](03-github-frontend/04-integration-pr02-merged.png)

[Open full-size screenshot](03-github-frontend/04-integration-pr02-merged.png)

### 05 Connected Admin Ancestry

Latest connected administration branch synchronized; earlier administration updates confirmed as ancestors.

![05-connected-admin-ancestry](03-github-frontend/05-connected-admin-ancestry.png)

[Open full-size screenshot](03-github-frontend/05-connected-admin-ancestry.png)

### 06 Integration Pr03 Ci Passed

PR #3 targets the fork deployment branch; two successful checks (Docker smoke test and frontend lint/test/build), no conflicts.

![06-integration-pr03-ci-passed](03-github-frontend/06-integration-pr03-ci-passed.png)

[Open full-size screenshot](03-github-frontend/06-integration-pr03-ci-passed.png)

### 07 Default Green Routes Identified

New upstream commit f5536e8 identified; its message describes promoting the approved green interface to default routes.

![07-default-green-routes-identified](03-github-frontend/07-default-green-routes-identified.png)

[Open full-size screenshot](03-github-frontend/07-default-green-routes-identified.png)

### 08 Default Green Routes Synchronized

Latest green routes branch copied to fork and ancestry verified. Later switch command reports remote branch ambiguity; historical evidence only.

![08-default-green-routes-synchronized](03-github-frontend/08-default-green-routes-synchronized.png)

[Open full-size screenshot](03-github-frontend/08-default-green-routes-synchronized.png)

## AWS Amplify configuration and automatic deployment

### 01 Amplify Repository Connection

Amplify application connected to dralodrec/flight-system-frontend.

![01-amplify-repository-connection](04-amplify-history/01-amplify-repository-connection.png)

[Open full-size screenshot](04-amplify-history/01-amplify-repository-connection.png)

### 02 Production Branch Autobuild

Branch chore/amplify-cloud-deployment is PRODUCTION with AutoBuild true.

![02-production-branch-autobuild](04-amplify-history/02-production-branch-autobuild.png)

[Open full-size screenshot](04-amplify-history/02-production-branch-autobuild.png)

### 03 Initial Successful Deployments

CloudShell shows initial successful jobs including deployment 2.

![03-initial-successful-deployments](04-amplify-history/03-initial-successful-deployments.png)

[Open full-size screenshot](04-amplify-history/03-initial-successful-deployments.png)

### 04 Automatic Deployment Trigger

Job 3 running after PR #2 merge; earlier deployments succeeded.

![04-automatic-deployment-trigger](04-amplify-history/04-automatic-deployment-trigger.png)

[Open full-size screenshot](04-amplify-history/04-automatic-deployment-trigger.png)

### 05 Deployment 03 Success

Amplify history shows deployment 3 deployed, with earlier deployments retained.

![05-deployment-03-success](04-amplify-history/05-deployment-03-success.png)

[Open full-size screenshot](04-amplify-history/05-deployment-03-success.png)

## Historical interface evidence (not final acceptance)

### 01 Cloud Arrivals Before Green Routes

Earlier AWS-hosted arrivals board showing flight records, airline logos and status badges. Captured before the final redesign; not evidence of deployment 6 UI.

![01-cloud-arrivals-before-green-routes](05-historical-ui/01-cloud-arrivals-before-green-routes.png)

[Open full-size screenshot](05-historical-ui/01-cloud-arrivals-before-green-routes.png)

## Design references (not deployed screenshots)

### 01 Home Design Preview

Supplied academic design preview of the intended homepage.

![01-home-design-preview](06-design-reference/01-home-design-preview.png)

[Open full-size screenshot](06-design-reference/01-home-design-preview.png)

### 02 Arrivals Design Preview

Supplied academic design preview of the intended arrivals page.

![02-arrivals-design-preview](06-design-reference/02-arrivals-design-preview.png)

[Open full-size screenshot](06-design-reference/02-arrivals-design-preview.png)

### 03 About Us Design Preview

Supplied academic design preview of the intended About us page; demonstration contact details are not verified contact information.

![03-about-us-design-preview](06-design-reference/03-about-us-design-preview.png)

[Open full-size screenshot](06-design-reference/03-about-us-design-preview.png)
