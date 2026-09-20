#!/usr/bin/env bash
set -euo pipefail
repository_root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
npm --prefix "$repository_root/frontend" run build
mvn -B -f "$repository_root/backend/pom.xml" -Dit.test=SearchBrowserE2E verify
