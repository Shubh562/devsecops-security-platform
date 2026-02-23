#!/usr/bin/env bash
set -euo pipefail
TARGET="${1:-}"
OUTPUT="${2:-}"

if [[ -z "${TARGET}" || -z "${OUTPUT}" ]]; then
  echo "Usage: gitleaks-runner.sh <target> <output>"
  exit 1
fi

gitleaks detect --source "${TARGET}" \
  --report-format json \
  --report-path "${OUTPUT}/gitleaks.json" \
  --redact || true
