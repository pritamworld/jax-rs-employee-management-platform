#!/usr/bin/env bash
set -euo pipefail
mvn -B -ntp clean package -DskipTests
 test -s target/employee-management.war
