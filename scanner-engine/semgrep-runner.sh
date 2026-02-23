#!/usr/bin/env bash
set -euo pipefail
TARGET="${1:-}"
OUTPUT="${2:-}"

if [[ -z "${TARGET}" || -z "${OUTPUT}" ]]; then
  echo "Usage: semgrep-runner.sh <target> <output>"
  exit 1
fi

semgrep --config p/java --severity ERROR --json -o "${OUTPUT}/semgrep.json" "${TARGET}" || true
