# Jenkins Pipeline Library

![CI](https://github.com/CathalDonohoe/jenkins-pipeline-library/actions/workflows/ci.yml/badge.svg)
![Groovy](https://img.shields.io/badge/Groovy-4298B8?logo=apachegroovy&logoColor=white)
![Jenkins](https://img.shields.io/badge/Jenkins-D24939?logo=jenkins&logoColor=white)

A [Jenkins shared library](https://www.jenkins.io/doc/book/pipeline/shared-libraries/) in Groovy, plus a local Jenkins that is configured entirely as code.

Instead of every service copying the same 100-line `Jenkinsfile`, each one calls a shared pipeline. A service's whole CI/CD definition becomes:

```groovy
@Library('pipeline-library') _

javaServicePipeline(
    imageName: 'node-upgrade-orchestrator',
    chart: 'helm/node-upgrade-orchestrator',
    port: 8081
)
```

That gives it a full build → test → image → deploy → smoke-test pipeline. Fixes and improvements happen once in the library and every service picks them up on its next build.

Used by [node-upgrade-orchestrator](https://github.com/CathalDonohoe/node-upgrade-orchestrator).

## The pipeline

```mermaid
flowchart LR
    A[Build & test<br/><i>mvnw verify</i>] --> B[Build image<br/><i>tag = version + commit</i>]
    B --> C[Load into kind]
    C --> D[Deploy<br/><i>helm upgrade --install --wait</i>]
    D --> E[Smoke test<br/><i>health endpoint</i>]
```

`javaServicePipeline` is a declarative pipeline built from the smaller steps below, so a service that needs something different can compose its own pipeline from the same parts.

## Steps

| Step | What it does |
|---|---|
| `javaServicePipeline(imageName, chart, ...)` | The full pipeline above. Options: `release`, `service`, `port`, `healthPath`, `kindCluster`, `namespace`, `mavenGoals` |
| `mavenVerify(goals: 'verify')` | Runs the Maven wrapper and always publishes JUnit results, even when tests fail |
| `projectVersion()` | Reads the version from `pom.xml` |
| `buildImage(name, tag, context, dockerfile)` | Builds a Docker image and returns its reference |
| `kindLoad(image, cluster)` | Loads an image into a kind cluster |
| `kindKubeconfig(cluster)` | Writes a kubeconfig that works from inside the Jenkins container |
| `helmDeploy(release, chart, namespace, values, timeout)` | `helm upgrade --install --wait`, so the stage fails if the rollout fails |
| `smokeTest(service, port, path)` | Port-forwards to the service and polls a health path until it returns 2xx |

Shared logic that needs unit tests lives in `src/` as plain Groovy classes. `ImageTag` turns `0.1.0-SNAPSHOT` plus commit `3f9c2ab…` into the tag `0.1.0-3f9c2ab`, so every build is traceable to a commit and Kubernetes never reuses a stale image.

## Local Jenkins

[`local-jenkins/`](local-jenkins) runs a complete Jenkins in Docker with no clicking through setup screens:

- **[`Dockerfile`](local-jenkins/Dockerfile):** Jenkins LTS plus JDK 21, the Docker CLI, kubectl, Helm and kind, with plugins baked in from [`plugins.txt`](local-jenkins/plugins.txt)
- **[`casc.yaml`](local-jenkins/casc.yaml):** [Configuration as Code](https://www.jenkins.io/projects/jcasc/) for the admin user, the JDK tool, this library, and the pipeline jobs (via Job DSL)
- **[`docker-compose.yml`](local-jenkins/docker-compose.yml):** runs it on port 8090, using the host's Docker and joining the kind cluster's network

### Running it

**Prerequisites:** Docker Desktop and a kind cluster called `dev` (`kind create cluster --name dev`).

```bash
cd local-jenkins
docker compose up -d --build
```

Open http://localhost:8090 and log in as `admin` / `admin` (set `JENKINS_ADMIN_PASSWORD` to change it). The `node-upgrade-orchestrator` job is already there; click **Build Now**. It also polls GitHub every 5 minutes and builds new commits.

### How it reaches Docker and Kubernetes

```mermaid
flowchart LR
    subgraph host[Docker Desktop]
        jenkins[Jenkins container]
        docker[(Docker engine)]
        subgraph kindnet[kind network]
            k8s[dev-control-plane<br/>Kubernetes]
        end
    end
    jenkins -- docker.sock --> docker
    jenkins -- kubectl / helm<br/>dev-control-plane:6443 --> k8s
```

- **Docker:** the host's Docker socket is mounted into the container, so builds and Testcontainers run on the host's Docker engine.
- **Kubernetes:** Jenkins joins the `kind` Docker network and uses the cluster's internal address, which `kind get kubeconfig --internal` provides.

These shortcuts suit a local sandbox. A shared Jenkins would run builds on separate agents, not on the controller with the host's Docker socket.

## Testing

```bash
./gradlew test
```

Compiles every step in `vars/` (so a syntax error fails CI, not a Jenkins run) and runs the unit tests for `src/`. CI also validates the Jenkins configuration files.

## Roadmap

- [ ] Pipeline unit tests with [JenkinsPipelineUnit](https://github.com/jenkinsci/JenkinsPipelineUnit) that check each step's shell commands
- [ ] SonarQube quality gate stage
- [ ] Build on Kubernetes agents instead of the controller
- [ ] Push images to a registry and deploy by digest

## License

MIT
