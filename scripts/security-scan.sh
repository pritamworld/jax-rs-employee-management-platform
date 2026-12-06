#!/usr/bin/env bash
set -euo pipefail
if [[ -n "${NVD_API_KEY:-}" ]]; then
  mvn -B -ntp org.owasp:dependency-check-maven:check -DfailBuildOnCVSS=7 -DnvdApiKey="$NVD_API_KEY"
else
  mvn -B -ntp org.owasp:dependency-check-maven:check -DfailBuildOnCVSS=7
fi
