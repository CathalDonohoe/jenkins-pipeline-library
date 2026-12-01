# Jenkins controller for local CI: builds Java services, builds Docker images
# on the host's Docker, and deploys them to a local kind cluster.
FROM jenkins/jenkins:lts-jdk21

USER root

# Provided by BuildKit: amd64 or arm64, so this works on Intel/AMD and ARM laptops
ARG TARGETARCH
ARG KUBECTL_VERSION=v1.34.1
ARG HELM_VERSION=v3.19.0
ARG KIND_VERSION=v0.33.0

# A full JDK for builds (configured as the 'jdk21' tool in casc.yaml)
COPY --from=eclipse-temurin:21-jdk /opt/java/openjdk /opt/jdk21

# Docker CLI only: it talks to the host's Docker through the mounted socket.
# The buildx plugin makes `docker build` use BuildKit, which the services'
# Dockerfiles need (e.g. RUN --mount=type=cache for the Maven repository).
COPY --from=docker:cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker:cli /usr/local/libexec/docker/cli-plugins/docker-buildx /usr/local/libexec/docker/cli-plugins/docker-buildx

# kubectl, Helm and kind
RUN curl -fsSL -o /usr/local/bin/kubectl "https://dl.k8s.io/release/${KUBECTL_VERSION}/bin/linux/${TARGETARCH}/kubectl" \
 && curl -fsSL "https://get.helm.sh/helm-${HELM_VERSION}-linux-${TARGETARCH}.tar.gz" | tar -xz -C /tmp \
 && mv "/tmp/linux-${TARGETARCH}/helm" /usr/local/bin/helm \
 && rm -rf "/tmp/linux-${TARGETARCH}" \
 && curl -fsSL -o /usr/local/bin/kind "https://kind.sigs.k8s.io/dl/${KIND_VERSION}/kind-linux-${TARGETARCH}" \
 && chmod +x /usr/local/bin/kubectl /usr/local/bin/kind \
 && kubectl version --client && helm version --short && kind version \
 && docker buildx version

# Plugins are baked into the image, so a fresh Jenkins starts fully configured
COPY plugins.txt /usr/share/jenkins/ref/plugins.txt
RUN jenkins-plugin-cli --plugin-file /usr/share/jenkins/ref/plugins.txt

# Skip the setup wizard: everything is configured by casc.yaml
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"
ENV CASC_JENKINS_CONFIG=/var/jenkins_conf/casc.yaml

USER jenkins
