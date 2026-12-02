FROM ubuntu:24.04
ARG RUNNER_VERSION=2.338.2
ARG RUNNER_SHA256=baebf204307bac6193480852732f0aba2ae97b6c5597c244f4d5558390147c40
ARG DOCKER_CLI_VERSION=5:29.10.1-1~ubuntu.24.04~noble
ARG COMPOSE_VERSION=5.8.1-1~ubuntu.24.04~noble
ARG BUILDX_VERSION=0.39.1-1~ubuntu.24.04~noble
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update && apt-get install -y --no-install-recommends bash curl git jq tar unzip ca-certificates gnupg gosu python3 rsync openssl util-linux libicu74 libssl3t64 libkrb5-3 zlib1g liblttng-ust1t64 && rm -rf /var/lib/apt/lists/*
# Solo CLI: el motor es Docker Desktop, no se instala dockerd.
RUN install -m 0755 -d /etc/apt/keyrings && curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc && chmod a+r /etc/apt/keyrings/docker.asc && echo 'deb [arch=amd64 signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu noble stable' > /etc/apt/sources.list.d/docker.list && apt-get update && apt-get install -y --no-install-recommends docker-ce-cli=${DOCKER_CLI_VERSION} docker-compose-plugin=${COMPOSE_VERSION} docker-buildx-plugin=${BUILDX_VERSION} && rm -rf /var/lib/apt/lists/*
RUN useradd --uid 1001 --create-home --shell /bin/bash runner && mkdir -p /opt/runner /runner-data /deploy && curl --fail --location --retry 3 https://github.com/actions/runner/releases/download/v${RUNNER_VERSION}/actions-runner-linux-x64-${RUNNER_VERSION}.tar.gz -o /tmp/runner.tar.gz && echo "${RUNNER_SHA256}  /tmp/runner.tar.gz" | sha256sum --check - && tar -xzf /tmp/runner.tar.gz -C /opt/runner && rm /tmp/runner.tar.gz && /opt/runner/bin/installdependencies.sh && chown -R runner:runner /opt/runner /runner-data /deploy
COPY entrypoint.sh /usr/local/bin/aquacontrol-runner
RUN chmod 755 /usr/local/bin/aquacontrol-runner
WORKDIR /runner-data
ENTRYPOINT ["/usr/local/bin/aquacontrol-runner"]
