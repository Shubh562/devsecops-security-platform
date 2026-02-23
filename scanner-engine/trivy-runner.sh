#!/usr/bin/env bash
set -euo pipefail

MODE="${1:-}"
TARGET="${2:-}"
OUTPUT="${3:-}"

if [[ -z "${MODE}" || -z "${TARGET}" || -z "${OUTPUT}" ]]; then
  echo "Usage: trivy-runner.sh <fs|image> <target> <output>"
  exit 1
fi

if [[ "${MODE}" == "fs" ]]; then
  trivy fs --format json --output "${OUTPUT}/trivy-fs.json" "${TARGET}" || true
  exit 0
fi

if [[ "${MODE}" == "image" ]]; then
  IMAGE_TAG="scan-image-${RANDOM}"
  if docker build -t "${IMAGE_TAG}" "${TARGET}"; then
    trivy image --format json --output "${OUTPUT}/trivy-image.json" "${IMAGE_TAG}" || true
    docker rmi "${IMAGE_TAG}" >/dev/null 2>&1 || true
  fi
  exit 0
fi

echo "Unknown mode: ${MODE}"
exit 1
