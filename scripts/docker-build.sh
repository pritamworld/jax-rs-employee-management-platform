#!/usr/bin/env bash
set -euo pipefail
IMAGE_NAME="${1:?usage: docker-build.sh image-name image-tag}"
IMAGE_TAG="${2:?usage: docker-build.sh image-name image-tag}"
docker build --pull -f docker/Dockerfile -t "$IMAGE_NAME:$IMAGE_TAG" .
