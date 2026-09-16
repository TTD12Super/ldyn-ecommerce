#!/usr/bin/env bash
set -euo pipefail
repository_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
# Requires Java 21, Node 24, Docker and existing frontend/e2e npm dependencies.
npm --prefix "$repository_root/frontend" run build
mvn -B -f "$repository_root/backend/pom.xml" -Dit.test=CatalogBrowserE2E verify
