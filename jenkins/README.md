# Jenkins CI/CD setup guide — Employee Management API

This directory follows the folder convention in the supplied Jenkins structure reference: `jenkins/` for the primary pipeline and pipeline helper, `pipelines/{dev,qa,prod}/` for environment entry points, `scripts/` for reusable shell operations, `docker/` for container packaging, and `charts/` for Kubernetes deployment templates.

## 1. Jenkins architecture and flow

`Git push / Pull Request -> Checkout -> Maven Build -> Unit Tests -> OWASP Dependency Check -> Docker Build -> Trivy Image Scan -> Push immutable image -> Deploy DEV/QA -> Smoke Test -> PROD approval -> Deploy PROD -> Smoke Test`

- Pull requests should run validation only; configure the Jenkins job/branch conditions so they do not deploy.
- `dev` and `qa` can deploy automatically after successful validation.
- `prod` requires a manual Jenkins `input` approval and should only run from `main`.
- The image is tagged with Jenkins build number and short Git commit, rather than relying on `latest`.
- The VM pulls the image from the registry. The VM has Oracle connectivity via private networking; Oracle port 1521 must not be exposed publicly.

## 2. Jenkins installation and tools

Recommended controller/agent split: Jenkins controller schedules jobs only; a dedicated Linux build agent runs Java/Maven/Docker/Trivy. Do not run untrusted PR builds on a privileged Docker host.

Install a supported Jenkins LTS release using the official Jenkins installation guide for your OS. Install these plugins from **Manage Jenkins -> Plugins**:

- Pipeline
- Pipeline: Stage View
- Git and Git Client
- Credentials Binding
- SSH Agent (optional for other SSH workflows; this pipeline uses SSH private-key credentials)
- JUnit
- Workspace Cleanup (`cleanWs`)
- Docker Pipeline (optional; shell Docker CLI is used here)
- Configuration as Code (recommended for repeatable Jenkins setup)

Configure **Manage Jenkins -> Tools** (or ensure tools are available on the agent PATH):

| Tool | Required setup |
|---|---|
| JDK | JDK 21; agent label `java21` |
| Maven | Maven 3.9+; ensure `mvn` is on PATH |
| Docker Engine/CLI | Agent label `docker`; Jenkins agent user can run Docker |
| Trivy | Install current Trivy CLI on agent |
| Git | Git CLI on agent |
| curl | Used for health checks |

The node label in the Jenkinsfiles is `linux && java21 && docker`. Change it to match your agent labels. Prefer a disposable/ephemeral build agent. Docker socket access is effectively root-equivalent; isolate it accordingly.

## 3. Jenkins credentials

Create credentials in **Manage Jenkins -> Credentials -> System -> Global credentials**. IDs must match exactly or be changed in `jenkins/pipeline.groovy`.

| Credential ID | Type | Value |
|---|---|---|
| `container-registry-credentials` | Username with password | Registry robot/service account with push permission |
| `azure-vm-dev-ssh` | SSH Username with private key | Dev VM deploy account key |
| `azure-vm-qa-ssh` | SSH Username with private key | QA VM deploy account key |
| `azure-vm-prod-ssh` | SSH Username with private key | Prod VM deploy account key |
| `azure-vm-dev-host` | Secret text | Dev VM DNS name/IP |
| `azure-vm-qa-host` | Secret text | QA VM DNS name/IP |
| `azure-vm-prod-host` | Secret text | Prod VM DNS name/IP |
| `azure-vm-dev-user` | Secret text | Dev VM SSH account name |
| `azure-vm-qa-user` | Secret text | QA VM SSH account name |
| `azure-vm-prod-user` | Secret text | Prod VM SSH account name |
| `dev-health-url` | Secret text | `https://dev-api.example.com/api/v1/health` |
| `qa-health-url` | Secret text | `https://qa-api.example.com/api/v1/health` |
| `prod-health-url` | Secret text | `https://api.example.com/api/v1/health` |
| `NVD_API_KEY` | Secret text (optional) | NVD API key for Dependency-Check database updates |

Also configure Jenkins global environment values (or folder properties):

- `DOCKER_REGISTRY=ghcr.io` (or your Azure Container Registry login server)
- `GITHUB_OWNER=your-org-or-user` (lowercase registry namespace)

For ACR, use a dedicated service principal/robot credential with `AcrPush` only for the CI identity and `AcrPull` for VM identities. Prefer Azure managed identity for VM pull where feasible. Never store DB passwords or JWT signing secrets in source control or build logs.

## 4. Azure VM setup

For each environment, provision a separate VM or isolated deployment target. Install Docker Engine, Nginx (or use Azure Application Gateway), curl, and Azure Monitor Agent. Configure the VM to reach Oracle through a private endpoint/VNet route.

1. Create a dedicated `deploy` Linux user and install its public SSH key in `~deploy/.ssh/authorized_keys`.
2. Restrict SSH ingress to the Jenkins agent egress IP, VPN or private network. Do not allow `0.0.0.0/0` SSH.
3. Copy `ops/deploy-employee-management-container.sh` to `/usr/local/sbin/deploy-employee-management-container`, owned by root and mode `0750`.
4. Create `/etc/employee-management/dev.env`, `qa.env`, and `prod.env`, owned by root and mode `0600`. Each file must contain `APP_ENV`, `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `JWT_ISSUER`, and `JWT_TTL_MINUTES`. Use different DB accounts and JWT secrets per environment.
5. Configure Docker registry pull access on the VM. Use a read-only registry token or managed identity; do not reuse the Jenkins push token.
6. Allow the deploy user to execute only the root-owned deployment script using `visudo`, for example:

```sudoers
deploy ALL=(root) NOPASSWD: /usr/local/sbin/deploy-employee-management-container
```

7. Configure Nginx/Application Gateway HTTPS routing to loopback ports: DEV `18081`, QA `18082`, PROD `18083`. Configure TLS certificates, request size limits, access logs, and rate limiting at the edge.
8. Verify each health URL from the Jenkins agent network before enabling the job.

The deploy script keeps the previous image reference and attempts to restore it if the new container fails its local health check. Database schema rollback is separate: use backward-compatible migrations and a tested DB restore plan.

## 5. Create Jenkins jobs

### Option A — One parameterized pipeline (recommended)

1. **New Item -> Pipeline**.
2. Select **Pipeline script from SCM**, SCM Git, and configure the repository URL and credentials.
3. Set branch specifier to `*/main` for the release job.
4. Set **Script Path** to `jenkins/Jenkinsfile`.
5. Run Build with Parameters and choose `dev`, `qa`, or `prod`.
6. Restrict production job permissions to release operators. Production also pauses for the explicit `input` approval.

### Option B — Separate environment jobs

Create three Pipeline-from-SCM jobs with Script Paths:
- `pipelines/dev/Jenkinsfile`
- `pipelines/qa/Jenkinsfile`
- `pipelines/prod/Jenkinsfile`

Each entry point loads `jenkins/pipeline.groovy` and invokes the same shared stages with its environment. Configure folder/job permissions so only authorized release users can trigger production.

### Option C — Multibranch Pipeline

Use a Multibranch Pipeline for PR and branch validation. Set its Script Path to `jenkins/Jenkinsfile`. Configure branch source discovery and webhook integration. Ensure PR builds cannot access deployment credentials; use a separate trusted release job for deployment.

## 6. Environment-specific pipeline files

The `pipelines/dev`, `pipelines/qa`, and `pipelines/prod` Jenkinsfiles are deliberately thin wrappers. Shared stage logic lives in `jenkins/pipeline.groovy`; this avoids copying and drifting build/test/security/deploy logic across environments. Environment-specific differences are selected by credential IDs and target environment.

## 7. Local verification before Jenkins

```bash
# Java/Maven build and tests
mvn -B clean verify

# Dependency scan (requires network; NVD API key is recommended)
mvn -B org.owasp:dependency-check-maven:check -DfailBuildOnCVSS=7

# Docker build (WAR must already exist)
./scripts/docker-build.sh ghcr.io/your-org/employee-management local

# Container scan
IMAGE_NAME=ghcr.io/your-org/employee-management IMAGE_TAG=local ./scripts/container-scan.sh

# Helm template sanity check, if Helm is installed
helm lint charts/employee-management
helm template employee-management charts/employee-management
```

## 8. Monitoring and operations

- Azure Monitor Agent + Log Analytics: VM CPU, memory, disk, syslog, Tomcat/container logs.
- Alerts: VM unavailable, CPU sustained above 85%, disk below 15%, repeated health-check failures, container restart loops.
- Prometheus Node Exporter is host-level only. The supplied `monitoring/prometheus/prometheus.yml` is a starting point; keep port 9100 private.
- Add Micrometer/OpenTelemetry/JMX exporter for JVM heap, GC, thread pools, API latency, request rate and 5xx rate. This application starter does not currently expose Prometheus application metrics.
- Preserve `X-Correlation-ID` across gateway and app logs. Never log bearer tokens, passwords, salary data, or personal employee payloads.
- Set log retention and alert routing; test alerts and recovery procedures quarterly.

## 9. Troubleshooting

| Symptom | Checks |
|---|---|
| Agent stuck in queue | Verify online agent labels `linux`, `java21`, `docker` |
| `mvn` not found | Configure JDK 21/Maven 3.9+ on the agent PATH |
| Docker permission denied | Agent service account must have controlled Docker access; restart agent after group changes |
| Trivy command missing | Install Trivy on the build agent |
| Registry push denied | Check registry URL, namespace, credential ID, and push scope |
| SSH host key failure | Pre-provision/pin VM host keys in agent `known_hosts`; do not disable host verification |
| Remote sudo denied | Verify exact root-owned script path and narrow sudoers rule |
| Health check fails | Inspect `docker logs employee-management-{dev,qa,prod}`, DB reachability, environment file and reverse proxy |
| Oracle connection error | Verify private network, PDB service name, DB grants and environment-specific secret values |

## 10. Security and release rules

- Never run untrusted pull-request code on a privileged Docker agent or with deployment secrets.
- Keep production credentials in a separate Jenkins folder with limited access.
- Pin Jenkins plugins and agent images; back up Jenkins home and test restore.
- Pin GitHub Actions/Jenkins plugin dependencies according to your organization's supply-chain policy.
- Generate an SBOM and sign container images before production for a hardened supply chain.
- Use immutable tags and keep a known-good image for rollback.
- Require peer review, passing tests, security scans, UAT smoke tests, and an approved production change ticket.
