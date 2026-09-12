#!/usr/bin/env bash
# Task 000 checks only; application suites are added by their owning tasks.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."

fail() {
  printf 'FAIL: %s\n' "$*" >&2
  exit 1
}

official_remote='https://github.com/TTD12Super/ldyn-ecommerce.git'
[[ "$(git remote get-url origin)" == "$official_remote" ]] || fail 'Unexpected origin fetch URL'
[[ "$(git remote get-url --push origin)" == "$official_remote" ]] || fail 'Unexpected origin push URL'

for directory in frontend backend ai-service e2e infra scripts docs tasks \
  infra/docker infra/aws infra/cloudflare scripts/load-test .github/workflows; do
  [[ -d "$directory" ]] || fail "Missing directory: $directory"
done

for file in AGENTS.md README.md 00_EXECUTION_ORDER.md FILE_MANIFEST.md \
  .gitignore .gitattributes .editorconfig .github/README.md .github/pull_request_template.md \
  .github/workflows/.gitkeep e2e/.gitkeep infra/aws/.gitkeep \
  infra/cloudflare/.gitkeep scripts/load-test/.gitkeep \
  tasks/000_REPOSITORY_BOOTSTRAP.md; do
  [[ -f "$file" ]] || fail "Missing file: $file"
done

for example in frontend/.env.example backend/.env.example \
  ai-service/.env.example infra/docker/.env.example; do
  [[ -f "$example" ]] || fail "Missing environment example: $example"
  count=0
  while IFS= read -r line || [[ -n "$line" ]]; do
    [[ -z "$line" || "$line" == \#* ]] && continue
    [[ "$line" =~ ^[A-Z][A-Z0-9_]*=$ ]] || fail "$example must contain names with empty values only"
    count=$((count + 1))
  done < "$example"
  [[ "$count" -gt 0 ]] || fail "No variable names in $example"
done

# Probe hypothetical paths without writing secrets or generated files to disk.
for path in .env .env.local frontend/.env.production backend/.env \
  ai-service/.env infra/docker/.env .DS_Store .idea/workspace.xml \
  frontend/node_modules/example/index.js frontend/dist/index.html \
  backend/target/app.jar ai-service/.venv/bin/python \
  ai-service/app/__pycache__/main.pyc e2e/playwright-report/index.html \
  coverage/index.html data/customer.json datasets/products.csv \
  uploads/product.jpg generated-media/product.mp4 backend/uploads/certificate.pdf \
  backups/database.dump infra/docker/volumes/postgres/PG_VERSION \
  infra/aws/terraform.tfstate infra/aws/local.tfvars infra/secrets/private.key \
  backend/service-account-local.json backend/server-private.pem; do
  git -c core.excludesFile=/dev/null check-ignore --no-index -q -- "$path" \
    || fail "Expected Git exclusion: $path"
done

for path in frontend/.env.example backend/.env.example ai-service/.env.example \
  infra/docker/.env.example frontend/package-lock.json frontend/src/app.tsx \
  frontend/src/assets/logo.svg frontend/public/certificates/public.pem \
  backend/pom.xml backend/.mvn/wrapper/maven-wrapper.jar \
  backend/src/main/resources/db/migration/V1__example.sql \
  ai-service/pyproject.toml ai-service/uv.lock e2e/tests/example.spec.ts \
  infra/aws/main.tf infra/aws/terraform.tfvars.example \
  .github/workflows/.gitkeep .github/workflows/backend-ci.yml; do
  if git -c core.excludesFile=/dev/null check-ignore --no-index -q -- "$path"; then
    fail "Source or example unexpectedly ignored: $path"
  else
    result=$?
    [[ "$result" -eq 1 ]] || fail "Git ignore check failed: $path"
  fi
done

printf '%s\n' 'PASS: official remote, bootstrap structure, empty environment examples and Git ignore probes'
