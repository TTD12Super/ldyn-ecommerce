#!/usr/bin/env bash
set -euo pipefail
repository_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
# Uses the existing e2e Playwright installation. Java 21 and Docker are required.
mvn -f "$repository_root/backend/pom.xml" -Dit.test=AuthBrowserE2E verify
