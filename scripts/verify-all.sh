#!/usr/bin/env bash
set -euo pipefail

root="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"
./scripts/verify-repository.sh
./scripts/verify-backend.sh
./scripts/verify-frontend.sh
if [[ "${RUN_E2E:-0}" == "1" ]]; then
  ./scripts/verify-e2e.sh
else
  printf '%s\n' 'E2E skipped locally; set RUN_E2E=1 when the frontend preview/browser dependencies are available.'
fi
