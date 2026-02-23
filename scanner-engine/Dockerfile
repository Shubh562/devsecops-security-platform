FROM ubuntu:22.04
ENV DEBIAN_FRONTEND=noninteractive
WORKDIR /app

RUN apt-get update \
  && apt-get install -y curl unzip git python3 python3-venv python3-pip \
  && rm -rf /var/lib/apt/lists/*

# Install gitleaks
RUN curl -sSL https://github.com/gitleaks/gitleaks/releases/download/v8.18.2/gitleaks_8.18.2_linux_x64.tar.gz \
  | tar -xz -C /usr/local/bin gitleaks

# Install trivy
RUN curl -sSL https://github.com/aquasecurity/trivy/releases/download/v0.50.2/trivy_0.50.2_Linux-64bit.tar.gz \
  | tar -xz -C /usr/local/bin trivy

# Install semgrep
RUN python3 -m pip install --no-cache-dir semgrep

# Docker CLI for image scan (uses host docker socket)
RUN apt-get update \
  && apt-get install -y docker.io \
  && rm -rf /var/lib/apt/lists/*

COPY server.py /app/server.py
COPY scan-service.sh /app/scan-service.sh
COPY gitleaks-runner.sh /app/gitleaks-runner.sh
COPY semgrep-runner.sh /app/semgrep-runner.sh
COPY trivy-runner.sh /app/trivy-runner.sh

RUN chmod +x /app/*.sh

EXPOSE 9000
CMD ["/app/scan-service.sh"]
