#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/../backend"
mvn --batch-mode --no-transfer-progress clean verify
