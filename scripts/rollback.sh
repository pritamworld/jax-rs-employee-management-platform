#!/usr/bin/env bash
set -euo pipefail
: "${VM_HOST:?VM_HOST required}"; : "${VM_USER:?VM_USER required}"; : "${SSH_KEY:?SSH_KEY required}"
: "${ROLLBACK_IMAGE:?Set ROLLBACK_IMAGE to a previously approved immutable image tag}"
ssh -i "$SSH_KEY" -o BatchMode=yes -o StrictHostKeyChecking=yes "$VM_USER@$VM_HOST" \
  "sudo /usr/local/sbin/deploy-employee-management-container '${TARGET_ENV:-qa}' '${ROLLBACK_IMAGE%:*}' '${ROLLBACK_IMAGE##*:}'"
