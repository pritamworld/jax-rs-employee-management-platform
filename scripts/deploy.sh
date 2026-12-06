#!/usr/bin/env bash
set -euo pipefail
TARGET_ENV="${1:?environment required}"
IMAGE_NAME="${2:?image name required}"
IMAGE_TAG="${3:?image tag required}"
: "${VM_HOST:?VM_HOST credential is required}"
: "${VM_USER:?VM_USER credential is required}"
: "${SSH_KEY:?SSH_KEY credential is required}"
case "$TARGET_ENV" in dev|qa|prod) ;; *) echo 'Invalid environment' >&2; exit 2;; esac
SSH_OPTS=(-i "$SSH_KEY" -o BatchMode=yes -o StrictHostKeyChecking=yes -o ConnectTimeout=15)
# Registry credentials should be configured on the VM using a managed secret or
# a read-only deploy token. Never send registry passwords over this SSH command.
ssh "${SSH_OPTS[@]}" "$VM_USER@$VM_HOST" \
  "sudo /usr/local/sbin/deploy-employee-management-container '$TARGET_ENV' '$IMAGE_NAME' '$IMAGE_TAG'"
