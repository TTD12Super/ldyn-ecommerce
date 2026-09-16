#!/usr/bin/env bash
set -euo pipefail
repository_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
# Requires Java 21, Node 24, Docker, frontend/e2e npm ci and an installed Chromium.
npm --prefix "$repository_root/frontend" run build
mvn -f "$repository_root/backend/pom.xml" -Dit.test=AdminBrowserE2E verify
