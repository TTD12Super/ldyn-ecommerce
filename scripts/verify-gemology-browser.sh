#!/usr/bin/env bash
set -euo pipefail
repository_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
# Real PostgreSQL, authenticated ADMIN APIs and built storefront on desktop/mobile.
npm --prefix "$repository_root/frontend" run build
mvn -B -f "$repository_root/backend/pom.xml" -Dit.test=GemologyBrowserE2E verify
