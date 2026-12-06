#!/usr/bin/env bash
set -euo pipefail
: "${IMAGE_NAME:?IMAGE_NAME is required}"; : "${IMAGE_TAG:?IMAGE_TAG is required}"
if ! command -v trivy >/dev/null 2>&1; then echo 'Trivy is required on the Jenkins agent'; exit 2; fi
trivy image --exit-code 1 --severity HIGH,CRITICAL "$IMAGE_NAME:$IMAGE_TAG"
