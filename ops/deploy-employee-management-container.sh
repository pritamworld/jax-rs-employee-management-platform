#!/usr/bin/env bash
# Install on the Azure VM as /usr/local/sbin/deploy-employee-management-container.
set -euo pipefail
ENVIRONMENT="${1:?environment required}"
IMAGE="${2:?image required}"
TAG="${3:?immutable tag required}"
case "$ENVIRONMENT" in dev|qa|prod) ;; *) echo 'Invalid environment' >&2; exit 2;; esac
ENV_FILE="/etc/employee-management/${ENVIRONMENT}.env"
CONTAINER="employee-management-${ENVIRONMENT}"
case "$ENVIRONMENT" in
  dev) PORT=18081 ;;
  qa) PORT=18082 ;;
  prod) PORT=18083 ;;
esac
[[ -r "$ENV_FILE" ]] || { echo "Missing protected env file: $ENV_FILE" >&2; exit 1; }
# Pull with a VM-side read-only registry credential already configured via docker login.
docker pull "$IMAGE:$TAG"
OLD="$(docker inspect -f '{{.Config.Image}}' "$CONTAINER" 2>/dev/null || true)"
docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
docker run -d --name "$CONTAINER" --restart unless-stopped \
  --env-file "$ENV_FILE" -p "127.0.0.1:${PORT}:8080" \
  --memory=768m --cpus=1.5 --read-only --tmpfs /tmp:rw,noexec,nosuid,size=64m \
  --security-opt no-new-privileges:true "$IMAGE:$TAG"
for i in $(seq 1 30); do
  if curl -fsS "http://127.0.0.1:${PORT}/api/v1/health" >/dev/null; then
    docker image prune -f >/dev/null || true
    echo "${ENVIRONMENT} deployment healthy: $IMAGE:$TAG"
    exit 0
  fi
  sleep 5
done
# Automatic rollback to the prior image if the new container does not become healthy.
docker logs "$CONTAINER" || true
docker rm -f "$CONTAINER" >/dev/null 2>&1 || true
if [[ -n "$OLD" ]]; then
  docker run -d --name "$CONTAINER" --restart unless-stopped \
    --env-file "$ENV_FILE" -p "127.0.0.1:${PORT}:8080" \
    --memory=768m --cpus=1.5 --security-opt no-new-privileges:true "$OLD"
fi
echo 'Deployment failed; previous image rollback attempted' >&2
exit 1
