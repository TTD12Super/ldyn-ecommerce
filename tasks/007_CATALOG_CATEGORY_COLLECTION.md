# Task 007 — Catalog, Category and Collection Foundation

**Branch:** `feature/catalog-foundation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 006 merged

---

## Read first

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/20_CONTENT_SEO_I18N_CURRENCY.md`
- `docs/09_API_CONTRACT_RULES.md`
- `docs/10_AUTH_SECURITY.md`
- `docs/21_FRONTEND_UX.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`

Before implementation, inspect the actual Task 006 identity/RBAC code and current Flyway migrations.

Do not guess existing security, persistence, error, API, or frontend contracts.

---

# Goal

Build the first real LDYN product catalog foundation.

Task 007 must provide:

- product identity,
- product lifecycle,
- canonical VND selling price,
- bilingual VI/EN product content,
- categories,
- collections,
- public published-product APIs,
- ADMIN catalog-management APIs,
- minimal public product listing/detail UI.

This task establishes catalog structure only.

Deep gemology, certificate/media, inventory, advanced search/filtering, cart, checkout and production-grade admin catalog UI belong to later tasks.

---

# Product lifecycle

Task 007 implements exactly:

```text
DRAFT
  ↓ publish
PUBLISHED
  ↓ archive
ARCHIVED
```

Also allow:

```text
DRAFT → ARCHIVED
```

Do not implement `SOLD` in this task.

`SOLD` must later be driven by inventory/order state rather than manually selected by ADMIN.

Rules:

- New products start as `DRAFT`.
- Only `PUBLISHED` products are visible through public customer APIs.
- `DRAFT` products are ADMIN-only.
- `ARCHIVED` products are ADMIN-only.
- Publishing must validate all required catalog data.
- Archived products must not appear in customer product lists or public detail APIs.
- No direct client-controlled arbitrary status assignment.
- Status changes use explicit application/service operations.
- Invalid lifecycle transitions return a stable domain/API error.

---

# Product identity

Each product must have at minimum:

```text
id
sku
slug
status
selling_price_vnd
created_at
updated_at
```

Requirements:

- `id` is server-generated UUID.
- `sku` is required and globally unique.
- `slug` is required, URL-safe and globally unique.
- `slug` is the stable public product identifier.
- Customer-facing URLs should use slug rather than exposing database IDs.
- `selling_price_vnd` is canonical.
- Java uses `BigDecimal`.
- PostgreSQL uses an appropriate `NUMERIC` column.
- Price must be greater than zero.
- API responses explicitly expose currency as `VND`.
- Do not store a second authoritative USD price.
- Do not use floating-point types for money.
- Do not allow customer requests to set security-sensitive/internal fields.

---

# Product translations

Do not duplicate the product business row for each language.

Use a translation table/object.

Recommended logical model:

```text
products
    │
    └── product_translations
            ├── vi
            └── en
```

Each translation should support at minimum:

```text
product_id
locale
name
description
seo_title
seo_description
```

Rules:

- Supported locales in this task: `vi`, `en`.
- Unique `(product_id, locale)`.
- Translation values belong to the same product.
- Do not create separate VI and EN products.
- Publishing requires the minimum bilingual customer-facing content required by this task.
- Public API selects the requested locale when provided.
- Unsupported locale input must return a stable validation error.
- Do not silently fabricate translations.
- Customer-facing frontend text must remain compatible with VI/EN switching.
- SEO metadata remains basic in this task; sitemap/SSR/prerender belongs to later work.

---

# Categories

Categories represent stable product classification such as:

```text
Bangles
Bracelets
Rings
Necklaces
```

Category must have a stable identity independent of language.

Recommended logical model:

```text
categories
category_translations
product_categories
```

Category fields should include at minimum:

```text
id
slug
created_at
updated_at
```

Translation fields:

```text
category_id
locale
name
description
```

Rules:

- category slug unique,
- VI/EN translation model,
- products may be associated with categories,
- no duplicated category row per language,
- relationship uniqueness enforced,
- invalid category references rejected,
- do not implement deep category hierarchy unless existing documentation explicitly requires it.

---

# Collections

Collections are merchandising/grouping concepts such as:

```text
New Arrivals
Premium Jadeite
Gift Selection
Featured Pieces
```

Recommended logical model:

```text
collections
collection_translations
product_collections
```

Collection fields should include:

```text
id
slug
created_at
updated_at
```

Translation fields:

```text
collection_id
locale
name
description
```

Rules:

- collection slug unique,
- VI/EN translations,
- a product may belong to multiple collections,
- relationship uniqueness enforced,
- invalid collection references rejected,
- collections must not duplicate the product business record.

---

# Database

Create the next immutable Flyway migration.

Inspect the current migration sequence first.

Task 006 currently owns V3, therefore Task 007 will normally add:

```text
V4__catalog_foundation.sql
```

unless the repository has gained another migration before implementation.

Do not rename, edit or replace previous applied migrations.

The migration should create the catalog tables, constraints, foreign keys and indexes required by this task.

Recommended table set:

```text
products
product_translations
categories
category_translations
product_categories
collections
collection_translations
product_collections
```

At minimum enforce database-level integrity for:

- product SKU uniqueness,
- product slug uniqueness,
- category slug uniqueness,
- collection slug uniqueness,
- supported lifecycle values,
- valid monetary storage,
- translation locale uniqueness,
- supported locale values,
- product/category relationship uniqueness,
- product/collection relationship uniqueness,
- foreign-key integrity,
- required timestamps where applicable.

PostgreSQL is authoritative.

Hibernate/JPA remains:

```text
ddl-auto=validate
```

Do not use schema auto-update.

Add indexes that support actual access patterns such as:

- public lookup by product slug,
- public list by product status,
- admin lookup by SKU,
- category slug lookup,
- collection slug lookup,
- translation lookup by owner + locale.

Do not add speculative indexes without a real query path.

---

# Public API

All APIs use:

```text
/api/v1
```

Public customer catalog endpoints:

```text
GET /api/v1/products
GET /api/v1/products/{slug}

GET /api/v1/categories
GET /api/v1/categories/{slug}

GET /api/v1/collections
GET /api/v1/collections/{slug}
```

Public product APIs must expose only `PUBLISHED` products.

Anonymous users may use these endpoints.

Public APIs must not expose:

- draft products,
- archived products,
- persistence internals,
- authorization metadata,
- audit/security data.

Example product response concept:

```json
{
  "id": "uuid",
  "sku": "LDYN-001",
  "slug": "jadeite-bangle-001",
  "status": "PUBLISHED",
  "name": "Vòng phỉ thúy",
  "description": "...",
  "price": {
    "amount": 12500000,
    "currency": "VND"
  }
}
```

Do not expose JPA entities or persistence records directly.

Use explicit response DTOs.

---

# Locale behavior

Public catalog endpoints should support deterministic locale selection.

Recommended contract:

```text
?locale=vi
?locale=en
```

Rules:

- default locale: `vi`,
- supported locales: `vi`, `en`,
- unsupported locale → validation error,
- do not silently return an arbitrary language,
- do not duplicate business rows by locale.

If the existing API conventions define another locale mechanism, follow the established project contract instead and document it.

---

# Pagination

`GET /api/v1/products` must be paginated.

Use project API conventions:

```text
page
size
sort
```

Requirements:

- bounded maximum page size,
- safe default page size,
- allowlisted sort fields only,
- deterministic ordering,
- invalid pagination returns stable validation errors,
- response includes sufficient pagination metadata for the frontend.

Do not implement advanced filtering/search in Task 007.

That belongs to Task 010.

---

# ADMIN API

All catalog mutation endpoints require authenticated `ADMIN`.

Reuse Task 006 RBAC.

Do not create a second admin authentication mechanism.

Recommended product API area:

```text
POST /api/v1/admin/products
GET  /api/v1/admin/products
GET  /api/v1/admin/products/{id}
PUT  /api/v1/admin/products/{id}

POST /api/v1/admin/products/{id}/publish
POST /api/v1/admin/products/{id}/archive
```

Category management:

```text
POST /api/v1/admin/categories
PUT  /api/v1/admin/categories/{id}
```

Collection management:

```text
POST /api/v1/admin/collections
PUT  /api/v1/admin/collections/{id}
```

Product association operations may be included through the product update contract or explicit endpoints.

Choose one clear contract and document it.

ADMIN list/detail should be able to inspect all catalog lifecycle states.

Do not implement a large admin dashboard UI in Task 007.

Task 024 owns production-grade admin catalog operations.

---

# Authorization

Task 006 security remains authoritative.

Required behavior:

```text
Guest
├── public published catalog → allowed
└── /api/v1/admin/** → 401

USER
├── public published catalog → allowed
└── /api/v1/admin/** → 403

ADMIN
├── public catalog → allowed
└── catalog management → allowed
```

Rules:

- reuse existing persistent session authentication,
- reuse existing Task 006 role loading,
- CSRF remains required for ADMIN state-changing operations,
- do not disable CSRF for convenience,
- preserve explicit CORS behavior,
- add only HTTP methods/origins actually required,
- preserve default-deny behavior for unspecified routes,
- frontend visibility is not authorization.

---

# Validation

At minimum validate:

## Product

- SKU required.
- SKU bounded in length.
- SKU unique.
- Slug required.
- Slug bounded in length.
- Slug unique.
- Slug format safe for URLs.
- Price required.
- Price > 0.
- Currency is canonical VND.
- Supported lifecycle only.
- Required translations present before publish.
- Invalid category references rejected.
- Invalid collection references rejected.

## Translation

- locale must be `vi` or `en`,
- name cannot be blank,
- text field lengths bounded,
- one translation per locale.

## Category / Collection

- slug required,
- slug unique,
- translation names required,
- unsupported locale rejected,
- invalid references rejected.

Do not expose SQL/constraint/internal exception details.

---

# Lifecycle rules

Implement lifecycle as domain/application logic, not controller-only checks.

Required examples:

```text
Create product
→ DRAFT

DRAFT
→ update allowed
→ publish allowed only when valid
→ archive allowed

PUBLISHED
→ edit allowed only if project rules explicitly permit it
→ archive allowed

ARCHIVED
→ public visibility denied
```

If edit rules for `PUBLISHED` are not already defined elsewhere, choose the simplest safe contract and document it clearly.

Do not invent inventory-driven transitions in this task.

---

# Error contract

Reuse the existing LDYN error envelope:

```json
{
  "code": "PRODUCT_NOT_FOUND",
  "message": "Product was not found",
  "requestId": "...",
  "fieldErrors": []
}
```

Suggested stable catalog codes:

```text
PRODUCT_NOT_FOUND
CATEGORY_NOT_FOUND
COLLECTION_NOT_FOUND
PRODUCT_SKU_CONFLICT
PRODUCT_SLUG_CONFLICT
CATEGORY_SLUG_CONFLICT
COLLECTION_SLUG_CONFLICT
INVALID_PRODUCT_STATE
CATALOG_VALIDATION_FAILED
UNSUPPORTED_LOCALE
```

Use existing common validation/error infrastructure where possible.

Do not leak:

- SQL,
- stack traces,
- class names,
- internal exception details,
- secrets,
- database constraint names where not needed.

---

# Minimal customer frontend

Task 007 should make the storefront visibly begin behaving like an e-commerce site.

Add minimal public routes:

```text
/products
/products/:slug
```

Requirements:

- fetch real backend public APIs,
- no mocked production catalog,
- loading state,
- empty state,
- error state,
- retry where sensible,
- VI/EN display,
- VND price formatting,
- only published products visible,
- responsive layout,
- semantic HTML,
- keyboard-accessible interactions,
- visible focus,
- useful page titles.

Product list may use simple placeholders when no media exists yet.

Do not invent fake production product images.

Real media/gallery belongs to Task 009.

The visual direction remains:

```text
luxury
calm
minimal
product-focused
```

Prioritize:

- whitespace,
- readability,
- product information clarity,
- accessible navigation,
- restrained animation.

Do not build the complete final storefront in this task.

---

# Home page integration

The existing home shell may receive a minimal catalog entry point such as:

```text
View products
Shop collection
```

Do not redesign the entire home page unless required to connect the new catalog routes.

Do not introduce fake product content into production code merely to make the page look populated.

---

# Admin frontend scope

Task 007 does not require the final production admin dashboard.

At most, add only the minimal UI necessary for Task 007 E2E if existing Task 006 admin shell needs a catalog entry point.

Backend catalog APIs remain the authoritative implementation.

Do not duplicate Task 024.

---

# What Task 007 must NOT implement

Do not implement:

- gemstone species/variety/treatment data,
- Jadeite A/B/C/B+C modeling,
- dimensions or deep jewelry attributes,
- certificates,
- image/video upload,
- S3,
- inventory quantity/reservation,
- SOLD state,
- search engine,
- advanced filters,
- wishlist,
- compare,
- cart,
- checkout,
- payment,
- shipping,
- recommendation,
- reviews,
- Q&A,
- notification delivery,
- full admin dashboard,
- SUPPORT role,
- CONTENT_EDITOR role,
- AI/RAG.

These belong to later tasks.

---

# Acceptance criteria

Task 007 is complete only when all of the following are true:

- [ ] Product schema exists through a new Flyway migration.
- [ ] Existing migrations remain unchanged.
- [ ] Products support `DRAFT`, `PUBLISHED`, `ARCHIVED`.
- [ ] New products default to `DRAFT`.
- [ ] ADMIN can create a draft product.
- [ ] ADMIN can edit supported catalog fields.
- [ ] ADMIN can publish valid products.
- [ ] ADMIN can archive products.
- [ ] Invalid lifecycle transitions are rejected.
- [ ] Guest sees only published products.
- [ ] USER sees only public published catalog through customer APIs.
- [ ] ADMIN can inspect all catalog states through admin APIs.
- [ ] SKU uniqueness is enforced.
- [ ] Product slug uniqueness is enforced.
- [ ] Category slug uniqueness is enforced.
- [ ] Collection slug uniqueness is enforced.
- [ ] VI/EN translations use translation tables, not duplicate business rows.
- [ ] Unsupported locales are rejected deterministically.
- [ ] VND is the only authoritative selling-price currency.
- [ ] Java money representation uses `BigDecimal`.
- [ ] Public product list supports pagination.
- [ ] Public product detail uses stable slug.
- [ ] Category associations work.
- [ ] Collection associations work.
- [ ] Existing Task 005 authentication remains working.
- [ ] Existing Task 006 RBAC remains working.
- [ ] Minimal `/products` frontend works against real backend APIs.
- [ ] Minimal `/products/:slug` frontend works against real backend APIs.
- [ ] Loading/empty/error states are implemented for catalog pages.
- [ ] No Task 008+ functionality is introduced.

---

# Testing requirements

## Level 1 — Unit

Test at minimum:

- lifecycle transitions,
- invalid lifecycle transitions,
- publish validation,
- price validation,
- slug validation,
- translation validation,
- supported locale rules,
- public visibility decision logic where implemented as domain/application logic.

---

## Level 2 — Integration / PostgreSQL

Use real PostgreSQL/Testcontainers.

Verify:

- Flyway migration,
- Hibernate schema validation,
- SKU uniqueness,
- product slug uniqueness,
- category slug uniqueness,
- collection slug uniqueness,
- translation uniqueness,
- supported locale constraints,
- category relationships,
- collection relationships,
- foreign-key behavior,
- persisted lifecycle changes,
- published-only repository queries,
- transactional persistence behavior.

H2 is not authoritative for PostgreSQL behavior.

---

## Level 3 — API / Contract

Test at minimum:

### Public

- guest list published products → 200,
- guest detail published product → 200,
- draft product through public route → 404,
- archived product through public route → 404,
- unknown slug → 404,
- locale selection,
- unsupported locale validation,
- pagination validation,
- deterministic sort behavior.

### ADMIN

- anonymous admin API → 401,
- USER admin API → 403,
- ADMIN create → success,
- ADMIN update → success,
- ADMIN publish → success,
- ADMIN archive → success,
- duplicate SKU → conflict,
- duplicate product slug → conflict,
- duplicate category slug → conflict,
- duplicate collection slug → conflict,
- invalid price → validation error,
- invalid transition → stable error,
- invalid category/collection reference → stable error,
- missing CSRF on mutation → 403.

Verify:

- stable error envelope,
- request ID,
- no sensitive/internal detail leakage,
- correct authorization behavior.

---

## Level 4 — E2E / System

Run a complete real flow:

```text
ADMIN authenticated
        ↓
Create DRAFT product
        ↓
Add VI + EN content
        ↓
Assign category / collection
        ↓
Publish
        ↓
Guest opens storefront
        ↓
Product appears in /products
        ↓
Guest opens /products/{slug}
        ↓
Correct translated content and VND price shown
        ↓
ADMIN archives product
        ↓
Guest can no longer see it
```

Use:

- real backend,
- real PostgreSQL,
- built frontend,
- real Task 006 authorization path.

Do not mock authorization or catalog APIs for this gate.

---

# Frontend regression expectations

Verify existing frontend behavior remains valid:

- home route,
- VI/EN switching,
- unknown route handling,
- keyboard accessibility,
- responsive layout,
- existing `/admin` shell behavior.

New catalog routes must not break Task 001/006 behavior.

---

# Backend regression expectations

Task 005 and Task 006 behavior must remain green.

At minimum preserve:

- authentication,
- CSRF,
- CORS,
- `/users/me`,
- USER/ADMIN RBAC,
- `/admin/me`,
- role-management APIs,
- default-deny behavior,
- request IDs,
- error envelope,
- Flyway validation.

---

# Security requirements

Before marking complete verify:

- no public API returns draft/archived products,
- ADMIN mutations require ADMIN,
- ADMIN mutations require valid CSRF,
- USER cannot mutate catalog,
- no mass assignment of lifecycle/security fields,
- no SQL details exposed,
- no secrets committed,
- no old Flyway migration changed,
- default-deny preserved,
- CORS changed only as needed,
- product/category/collection inputs are validated,
- frontend does not attempt to enforce authorization as the security boundary.

---

# Performance requirements

Keep Task 007 simple and efficient.

At minimum:

- paginated product list,
- no unbounded list endpoint,
- indexes for public slug/status access,
- no N+1 query pattern for the basic public list/detail path where reasonably avoidable,
- no full-resolution media concerns yet because Task 009 owns media.

Do not introduce caching unless there is a measured need or existing architecture explicitly requires it.

---

# Documentation

Update relevant repository documentation for:

- catalog schema,
- product lifecycle,
- public catalog APIs,
- admin catalog APIs,
- translation strategy,
- VND canonical pricing,
- current Task 007 limitations.

Do not claim future features are implemented.

---

# Preflight

Before modifying production code:

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```

Requirements:

- official remote is correct,
- `main` is current,
- Task 006 merge exists,
- working tree is clean,
- Java 21 active,
- Docker available,
- required Node/npm version available for frontend work.

Verify:

```bash
java --version
mvn --version
node --version
npm --version
docker --version
```

If preflight fails, stop and report.

---

# Branch

Create:

```bash
git checkout -b feature/catalog-foundation
```

Never implement Task 007 directly on `main`.

---

# Implementation order

Recommended order:

```text
1. Inspect Task 006 + current migrations
2. Design catalog schema
3. Add Flyway migration
4. Add domain/lifecycle model
5. Add persistence/repositories
6. Add application services
7. Add public API
8. Add admin API
9. Extend security routing safely
10. Add minimal catalog frontend
11. Add unit tests
12. Add PostgreSQL integration tests
13. Add API/contract tests
14. Add browser/system test
15. Run full regression
16. Review diff
17. Commit
18. Push
19. Create PR
20. Merge after gates
21. Verify remote main
22. Stop
```

Do not start Task 008.

---

# Regression commands

Run applicable existing verification from repository root.

At minimum:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
```

Also run the current authentication/RBAC/browser regression gates required by the repository.

If the repository provides dedicated scripts such as:

```bash
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome npm --prefix e2e run verify
```

run them when applicable.

All failures must be fixed before commit/push.

---

# Diff review

Before commit:

```bash
git status
git diff
git diff --check
```

Confirm:

- no secrets,
- no unrelated files,
- previous migrations unchanged,
- no generated junk,
- no test bypass,
- no disabled tests,
- no weakened security,
- no speculative future-task implementation,
- no fake production data accidentally committed.

---

# Commit / Push / PR

After all required tests pass:

```bash
git add .
git commit -m "feat(catalog): add catalog foundation"
git push -u origin feature/catalog-foundation
```

Verify the branch exists remotely.

Create a Pull Request to `main`.

The PR must include:

- Summary
- Task / requirement
- Architecture impact
- Schema / migration
- Public API changes
- Admin API changes
- Authorization / CSRF impact
- Frontend routes
- Four test levels
- Regression results
- Screenshots for new storefront UI
- Known limitations
- Rollback notes

Merge only when required gates pass.

---

# Merge verification

After merge:

```bash
git checkout main
git pull --ff-only origin main
git branch --show-current
git log -1 --oneline
```

Verify the merged implementation exists on remote `main`.

---

# Rollback considerations

Task 007 migration is forward-only.

Do not:

- edit applied migrations,
- use Flyway clean,
- drop catalog data as a normal rollback strategy.

Application rollback must consider compatibility with the new additive catalog schema.

If correction is required after migration is applied, use a reviewed forward-fix migration.

---

# Definition of Done

Task 007 is DONE only when:

- implementation satisfies this task,
- all required tests pass,
- regression passes,
- security checks pass,
- migration is valid,
- previous migrations remain immutable,
- frontend uses real backend catalog APIs,
- branch is pushed,
- PR is created,
- merge gate passes,
- merged commit reaches remote `main`,
- repository is left in a known clean state,
- Task 008 has not started.

---

# Completion report

Report:

```text
Task:
Remote:
Branch:
Push status:
Changed files:
Migration:
Database tables:
Product lifecycle:
Public APIs:
Admin APIs:
Frontend routes:
Unit:
Integration:
API/Contract:
E2E:
Regression:
Security:
Commit:
PR:
Merge status:
Merge commit:
Known limitations:
Final status:
Next task:
```

Then stop.

Do not start Task 008 without explicit user instruction.
