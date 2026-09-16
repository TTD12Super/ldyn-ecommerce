# Task 008 — Gemology and Jewelry Attributes

**Branch:** `feature/gemology-product-model`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 007 merged

---

## Read first

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/07_DATABASE_DESIGN.md`
- `docs/09_API_CONTRACT_RULES.md`
- `docs/10_AUTH_SECURITY.md`
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/20_CONTENT_SEO_I18N_CURRENCY.md`
- `docs/21_FRONTEND_UX.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`
- `tasks/007_CATALOG_CATEGORY_COLLECTION.md`

Before implementation, inspect the actual Task 007 catalog entities, repositories, DTOs, controllers, public product-detail contract, RBAC/security configuration, frontend product-detail page, and current Flyway migration sequence.

Do not guess existing contracts. Extend the current catalog cleanly.

---

# Goal

Add real gemstone and jewelry attributes to LDYN so products are modeled as actual jewelry/gemstone merchandise rather than generic `name/price` records.

Task 008 must provide:

- a normalized gemological profile linked to a product,
- jewelry-type classification,
- type-relevant measurements,
- common searchable gemological fields,
- Jade/Fei Cui A/B/C/B+C representation where applicable,
- controlled extensibility for legitimate lab-specific fields,
- ADMIN create/update/read APIs,
- public read representation for published products,
- customer product-detail display of gemology and jewelry attributes.

This task prepares data for later search/filtering and certificate/media integration.

Task 008 does **not** implement certificate files, product images, inventory, advanced search/filter UI, or the final production admin dashboard.

---

# Core domain principles

The model must satisfy all of the following:

1. Common attributes that matter for filtering must remain queryable as real database columns or controlled references.
2. Do not put the entire gemology model into one unstructured JSON blob.
3. `additional_attributes JSONB` may be used only for legitimate lab-specific or uncommon extension fields.
4. Jewelry types must not be forced to populate measurements that do not apply to them.
5. Missing/unknown data must remain distinguishable from confirmed values.
6. Marketing/commercial descriptions must not be silently presented as laboratory facts.
7. Do not invent scientific certainty, origin, treatment status, or lab findings when the data is not known.
8. Keep Task 009 certificate/media responsibilities out of this task.

---

# Jewelry types

Support at minimum the types required by the LDYN catalog documentation:

```text
BANGLE
BEAD_BRACELET
RING
NECKLACE
OTHER
```

Use a stable controlled value for `jewelry_type`.

Do not use translated display text as the database identity.

Frontend labels may be localized separately.

Examples:

```text
BANGLE         -> Vòng kiềng / Bangle
BEAD_BRACELET  -> Vòng hạt / Bead bracelet
RING           -> Nhẫn / Ring
NECKLACE       -> Dây chuyền / Necklace
OTHER          -> Khác / Other
```

The exact customer-facing wording should follow the existing i18n conventions.

---

# Gemological profile

Each product may have one gemological profile in Task 008.

The model should support common fields useful for commerce, search, later filtering, and report representation.

At minimum support:

```text
product_id
species
variety
primary_color
color_distribution
transparency
shape
cut
origin
treatment
jade_treatment_classification
stone_weight_ct
length_mm
width_mm
depth_mm
comments
additional_attributes
created_at
updated_at
```

Notes:

- `species` identifies the gemstone species when known.
- `variety` is optional and should not replace species.
- `primary_color` is a normalized/searchable commerce field, not an unrestricted marketing paragraph.
- `color_distribution` may describe uniformity/distribution when known.
- `transparency` should use a controlled value where practical.
- `shape` should be normalized enough to support future filtering.
- `cut` is optional because it is not meaningful for every product.
- `origin` is optional and must only be populated when actually known/supported.
- `treatment` represents treatment/enhancement information when known.
- `jade_treatment_classification` is nullable and only applicable to relevant jade/Fei Cui business/report terminology.
- stone measurements use explicit units in the field names.
- `comments` is descriptive context, not a substitute for normalized fields.
- `additional_attributes` is reserved for legitimate extensibility.

Do not require every field for every product.

---

# Jade / Fei Cui treatment classification

Task 008 must support these values where applicable:

```text
A
B
C
B+C
```

Rules:

- Classification is nullable.
- It must not be globally required.
- It must not be applied to unrelated gemstone species.
- Unsupported values are rejected.
- Do not silently coerce arbitrary text into A/B/C/B+C.
- Preserve the distinction between general `treatment` text/value and the jade-specific classification.
- The UI must not imply that an LDYN-entered value is a laboratory certificate unless/until Task 009 attaches verified certificate context.

If the existing domain model uses a different stable naming convention, follow that convention and document the mapping.

---

# Jewelry-specific attributes

Model jewelry measurements separately from the gemological stone profile.

Recommended logical fields:

```text
product_id
jewelry_type
inner_diameter_mm
outer_diameter_mm
width_mm
thickness_mm
circumference_mm
bead_diameter_mm
bead_count
jewelry_weight_g
adjustable
material
metal_details
ring_size
necklace_length_mm
additional_attributes
created_at
updated_at
```

The exact schema may use one nullable detail table or clearer subtype/detail tables if justified by the current repository design.

Do not over-engineer inheritance/table-per-type unless it materially improves clarity and validation.

## Type examples

### BANGLE

Relevant examples:

```text
inner_diameter_mm
outer_diameter_mm
width_mm
thickness_mm
jewelry_weight_g
```

### BEAD_BRACELET

Relevant examples:

```text
circumference_mm
bead_diameter_mm
bead_count
jewelry_weight_g
adjustable
```

### RING

Relevant examples:

```text
ring_size
width_mm
thickness_mm
jewelry_weight_g
material
metal_details
```

### NECKLACE

Relevant examples:

```text
necklace_length_mm
jewelry_weight_g
adjustable
material
metal_details
```

### OTHER

May retain legitimate uncommon measurements in controlled `additional_attributes` when no normalized field is appropriate.

Do not require irrelevant measurements merely because the database column exists.

---

# Units and numeric integrity

Use explicit canonical units in persistence and API contracts.

Recommended canonical units:

```text
millimeters -> *_mm
carats      -> *_ct
grams       -> *_g
```

Rules:

- Java uses `BigDecimal` for decimal measurements/weights.
- PostgreSQL uses appropriate `NUMERIC` precision/scale.
- Do not use binary floating point for authoritative measurements.
- Numeric measurements must be positive when present.
- `bead_count` must be a positive integer when present.
- Zero/negative dimensions are rejected.
- Avoid storing mixed units in the same column.
- Do not accept free-form strings such as `"about 5 cm"` in normalized numeric fields.
- Any display conversion must happen outside the canonical stored value.

---

# Controlled values and normalization

Task 008 should balance queryability with realistic gemology data.

At minimum, use controlled/stable values for fields where the project already has a clear finite domain, such as:

```text
jewelry_type
jade_treatment_classification
```

For fields such as species, transparency, shape, treatment, color, and origin:

- inspect current documentation and actual business needs,
- use controlled values/reference tables where clearly justified,
- otherwise normalize bounded text consistently,
- avoid creating a huge speculative gemstone ontology,
- avoid letting ADMIN input arbitrary spelling variants for every filterable field,
- document normalization decisions.

If reference tables are introduced, keep them minimal and justified by current Task 008 behavior.

Do not seed a large invented gemology taxonomy just to make the schema look complete.

---

# Additional attributes

The database may retain uncommon/lab-specific fields using structured JSONB.

Recommended concept:

```json
{
  "labSpecificField": "value",
  "otherMeasuredAttribute": {
    "value": "...",
    "unit": "..."
  }
}
```

Rules:

- JSONB is not the primary storage for common searchable fields.
- Keys and values must have bounded payload size.
- Reject invalid/non-object payloads.
- Do not allow arbitrary nested data of unlimited size/depth.
- Never place secrets, internal notes, credentials, raw binary, or executable content in JSONB.
- The public API must expose only fields intended for customer display.
- Later certificate snapshots may have their own structure in Task 009; do not preempt that schema here.

---

# Database migration

Create the next immutable Flyway migration.

Task 007 currently owns:

```text
V4__catalog_foundation.sql
```

Therefore Task 008 will normally add:

```text
V5__gemology_product_model.sql
```

unless another migration has been merged before implementation.

Always inspect the current migration sequence before naming the migration.

Do not rename, edit, replace, or reformat previously applied migrations.

Recommended logical tables:

```text
gemological_profiles
jewelry_attributes
```

Reference tables may be added only when justified by the chosen normalization strategy.

At minimum enforce database-level integrity for:

- one gemological profile per product,
- one jewelry-attribute record per product,
- valid product foreign keys,
- supported jewelry type values,
- supported jade classification values,
- positive numeric measurements when present,
- positive bead count when present,
- bounded strings,
- JSONB object validity where feasible,
- required timestamps,
- uniqueness constraints required by the chosen model.

Use `ON DELETE` behavior consistent with existing catalog ownership semantics. Do not invent destructive cascade behavior without reviewing Task 007 persistence rules.

PostgreSQL remains authoritative.

Hibernate/JPA remains:

```text
ddl-auto=validate
```

Do not use Hibernate schema auto-update.

---

# Indexing

Add indexes only for demonstrated access patterns.

Likely useful examples:

```text
product_id
jewelry_type
species / normalized species reference
primary_color
transparency
treatment / classification
```

Do not index every measurement or JSON key blindly.

Task 010 owns advanced search/filter implementation and may add additional indexes based on real query plans.

---

# Domain and application behavior

Gemology validation belongs in domain/application logic, not only controllers.

Required behaviors include:

- validate jewelry type,
- validate numeric ranges,
- validate bead count,
- validate jade-specific classification applicability,
- normalize supported textual values,
- preserve unknown/nullable fields rather than inventing values,
- prevent malformed additional attributes,
- reject references to nonexistent products,
- prevent public mutation.

Do not expose JPA entities directly through HTTP.

Use explicit DTOs.

---

# ADMIN API

All mutation endpoints require authenticated `ADMIN` and reuse Task 006 session/RBAC/CSRF behavior.

Recommended dedicated contract:

```text
GET /api/v1/admin/products/{productId}/gemology
PUT /api/v1/admin/products/{productId}/gemology
```

The PUT contract may create-or-replace the Task 008 gemology/jewelry details atomically for the product.

If a different contract integrates more cleanly with the existing Task 007 product update service, that is acceptable, but it must remain explicit and documented.

ADMIN must be able to:

- read current gemological data,
- create gemological data for a product,
- update gemological data,
- set jewelry type and relevant measurements,
- clear optional fields intentionally,
- receive stable validation errors.

Do not build a second authentication path.

Do not implement a full production admin dashboard in Task 008.

Task 024 remains responsible for production-grade admin catalog workflows.

---

# Public API

Published product detail must expose Task 008 data through the existing public product-detail contract.

Preferred behavior:

```text
GET /api/v1/products/{slug}
```

returns the existing Task 007 product data plus explicit nested sections such as:

```json
{
  "slug": "jadeite-bangle-001",
  "name": "Vòng phỉ thúy",
  "price": {
    "amount": 28000000,
    "currency": "VND"
  },
  "gemology": {
    "species": "Jadeite",
    "variety": null,
    "primaryColor": "Green",
    "transparency": "Translucent",
    "shape": "Bangle",
    "treatment": null,
    "jadeTreatmentClassification": "A",
    "stoneWeightCt": null,
    "dimensions": {
      "lengthMm": null,
      "widthMm": null,
      "depthMm": null
    }
  },
  "jewelry": {
    "type": "BANGLE",
    "innerDiameterMm": 56.0,
    "outerDiameterMm": 72.0,
    "widthMm": 12.0,
    "thicknessMm": 8.0,
    "weightG": 48.2
  }
}
```

The exact JSON shape should follow existing API naming conventions and DTO patterns.

Rules:

- only published products are publicly readable,
- draft/archived visibility remains unchanged from Task 007,
- public DTOs expose only customer-safe gemology data,
- no persistence internals,
- no admin notes,
- no audit/security metadata,
- no certificate claims that Task 009 has not established.

A separate public gemology endpoint is not required unless the existing API design strongly benefits from it.

---

# Authorization

Task 006/007 security remains authoritative.

Required behavior:

```text
Guest
├── published product gemology -> allowed
└── admin gemology APIs         -> 401

USER
├── published product gemology -> allowed
└── admin gemology APIs         -> 403

ADMIN
├── published product gemology -> allowed
└── gemology management        -> allowed
```

Rules:

- reuse persistent session authentication,
- reuse existing role loading,
- CSRF remains required for state-changing ADMIN operations,
- do not disable CSRF for convenience,
- preserve current CORS policy,
- preserve default-deny behavior,
- do not use frontend hiding as authorization.

---

# Validation

At minimum validate the following.

## Gemology

- product must exist,
- species/value fields are bounded,
- controlled values are valid,
- optional origin is bounded and not fabricated,
- stone weight is positive when present,
- dimensions are positive when present,
- jade classification is one of the supported values when present,
- jade classification is only allowed where applicable,
- comments are bounded,
- additional attributes have bounded size and valid structure.

## Jewelry attributes

- jewelry type is required when jewelry attributes are provided,
- supported type only,
- measurements are positive when present,
- bead count is positive when present,
- type-specific irrelevant fields are not required,
- contradictory combinations are rejected where rules are clear,
- material/metal fields are bounded,
- ring/necklace measurements are validated if implemented.

## API

- malformed JSON -> existing bad-request envelope,
- invalid values -> stable validation errors,
- missing product -> product-not-found behavior consistent with Task 007,
- unauthorized/forbidden behavior unchanged.

Do not leak SQL, class names, stack traces, or constraint names.

---

# Error contract

Reuse the existing LDYN `ApiError` envelope.

Suggested stable codes where a specific new code is useful:

```text
GEMOLOGY_VALIDATION_FAILED
INVALID_JEWELRY_TYPE
INVALID_GEMOLOGY_VALUE
INVALID_MEASUREMENT
INVALID_JADE_CLASSIFICATION
```

Reuse existing codes such as:

```text
PRODUCT_NOT_FOUND
ACCESS_DENIED
AUTHENTICATION_REQUIRED
```

Do not create redundant error codes if an existing stable project error already expresses the condition.

---

# Customer frontend

Extend the existing Task 007 product detail page:

```text
/products/:slug
```

Add customer-facing sections for gemology and jewelry attributes.

Suggested visual structure:

```text
Product information

Gemology
├── Species
├── Variety
├── Color
├── Transparency
├── Shape/Cut
├── Treatment
├── Jade classification (when applicable)
└── Origin (only when present)

Measurements
├── type-relevant dimensions
├── jewelry weight
└── bead/ring/necklace measurements as applicable
```

Rules:

- do not render empty rows for every nullable field,
- do not show irrelevant bangle fields on a necklace, etc.,
- customer labels must support VI/EN,
- units must be explicit,
- maintain semantic HTML and accessibility,
- keep the visual direction luxury/calm/minimal,
- preserve loading/error/retry behavior,
- do not redesign the entire storefront in Task 008,
- do not add fake images,
- do not add certificate badges or lab verification claims yet.

Task 009 owns media/certificate display.

---

# Admin frontend scope

A full admin gemology form is **not required** unless needed by the established E2E strategy.

Backend ADMIN APIs are the authoritative implementation.

If a minimal test-only/admin-shell form is added, keep it narrowly scoped and do not duplicate Task 024.

Do not turn Task 008 into a full admin-dashboard redesign.

---

# Existing demo/local data

Local demo data created outside the repository is not authoritative project data.

Task 008 must not depend on the temporary three-product seed remaining in a developer database.

Automated tests must create their own deterministic fixtures.

Do not put demo gemstone values into production Flyway migrations merely to make the UI look populated.

If a reusable dev-only seed is intentionally introduced, it must be clearly isolated from production migrations and documented separately.

---

# Testing — mandatory four levels

All four test levels must be run unless a level is genuinely N/A and the reason is documented.

## Level 1 — Unit

Cover at minimum:

- jewelry type validation,
- measurement validation,
- positive numeric rules,
- value normalization,
- jade A/B/C/B+C validation,
- applicability rules,
- JSON/additional attribute validation,
- DTO/domain mapping where non-trivial.

## Level 2 — Integration

Use real PostgreSQL/Testcontainers according to the existing project strategy.

Cover at minimum:

- new Flyway migration applies from the current schema,
- existing V1–V4 migrations remain immutable,
- JPA/JDBC mappings validate against PostgreSQL,
- profile persistence,
- jewelry-attribute persistence,
- product foreign-key integrity,
- one-profile-per-product behavior,
- supported enum/check constraints,
- decimal precision,
- JSONB persistence if used,
- update/clear optional values,
- existing catalog migration/regression still passes.

## Level 3 — API / Contract

Cover at minimum:

- ADMIN can read/update Task 008 data,
- Guest -> ADMIN mutation = 401,
- USER -> ADMIN mutation = 403,
- ADMIN state-changing request requires valid CSRF,
- published product detail exposes gemology,
- draft/archived product remains hidden publicly,
- invalid jewelry type rejected,
- invalid measurements rejected,
- invalid jade classification rejected,
- nonexistent product rejected safely,
- stable error envelope preserved,
- existing Task 007 product contract remains backward compatible where expected.

## Level 4 — E2E / System

Required business flow:

```text
ADMIN authenticates
    ↓
creates or uses a catalog product
    ↓
adds Task 008 gemology/jewelry attributes
    ↓
publishes / uses a published product
    ↓
Guest opens /products/:slug
    ↓
Gemology and type-relevant measurements are visible
    ↓
Irrelevant/null fields are not rendered
```

If the production admin UI does not yet exist, the E2E may use the authenticated ADMIN API to set gemology, then verify the customer UI in a real browser.

Do not build Task 024 merely to satisfy Task 008 E2E.

---

# Regression requirements

Task 008 must not break completed functionality from Tasks 001–007.

Run the repository's actual verification commands after inspecting current scripts.

At minimum expect equivalents of:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
```

Also run applicable existing browser/auth/admin/catalog regression gates.

Examples may include:

```bash
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-e2e.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-catalog-browser.sh
```

Use the scripts that actually exist in the repository; do not invent a passing command name.

Required frontend checks where available:

```text
typecheck
lint
unit/integration tests
production build
browser tests
npm audit / dependency checks according to project policy
```

---

# Security requirements

- Do not weaken Task 005/006 authentication or RBAC.
- Do not introduce JWT solely for Task 008.
- Keep session-cookie authentication authoritative.
- Keep CSRF protection enabled.
- Do not expose unpublished product data.
- Do not expose internal/admin-only fields in public DTOs.
- Validate all ADMIN input server-side.
- Bound string and JSON payload sizes.
- Do not persist executable content in extension fields.
- Do not log sensitive request bodies unnecessarily.
- Preserve sanitized error responses and request IDs.
- Do not add secrets or environment credentials to the repository.

---

# Performance requirements

Task 008 is not the advanced search task, but data modeling must not block Task 010.

Requirements:

- avoid N+1 queries on product detail,
- do not eagerly load large unrelated graphs everywhere,
- public product detail should retrieve Task 008 data predictably,
- add only justified indexes,
- JSONB extension fields must not replace normal indexed fields required for future filtering,
- avoid premature caching.

---

# Documentation

Update project documentation where implementation choices need to be recorded.

Document at minimum:

- final Task 008 schema,
- canonical units,
- controlled value strategy,
- jewelry-type behavior,
- jade classification behavior,
- additional-attributes rules,
- ADMIN API contract,
- public DTO additions,
- validation behavior,
- testing commands/results.

Do not rewrite unrelated documentation.

---

# What Task 008 must NOT implement

Do not implement:

- product image upload,
- product video upload,
- object storage/S3,
- laboratory certificate records,
- certificate images/PDF,
- certificate verification workflow,
- inventory quantity/reservation,
- SOLD lifecycle,
- advanced search/filter engine,
- Elasticsearch/OpenSearch,
- wishlist,
- compare,
- cart,
- checkout,
- payment,
- shipping,
- notification delivery,
- reviews/Q&A,
- recommendation engine,
- analytics,
- AI/RAG,
- full production admin dashboard,
- broad storefront redesign.

These belong to later tasks.

---

# Acceptance criteria

Task 008 is complete only when all applicable items are true:

- [ ] Current `main` and remote were verified before implementation.
- [ ] Work is performed on `feature/gemology-product-model`, not directly on `main`.
- [ ] A new immutable Flyway migration is added using the actual next version.
- [ ] V1–V4 remain unchanged.
- [ ] Product can store a gemological profile.
- [ ] Product can store a supported jewelry type.
- [ ] Product supports species.
- [ ] Product supports variety when applicable.
- [ ] Product supports primary color.
- [ ] Product supports color distribution when applicable.
- [ ] Product supports transparency.
- [ ] Product supports shape/form.
- [ ] Product supports cut when applicable.
- [ ] Product supports treatment/enhancement data.
- [ ] Product supports optional origin without fabricating it.
- [ ] Product supports stone weight/dimensions with explicit canonical units.
- [ ] BANGLE-specific measurements are supported without forcing them on other types.
- [ ] BEAD_BRACELET-specific measurements are supported without forcing them on other types.
- [ ] RING-specific measurements are supported without forcing them on other types.
- [ ] NECKLACE-specific measurements are supported without forcing them on other types.
- [ ] OTHER remains extensible without turning common fields into JSON.
- [ ] A/B/C/B+C can be represented for applicable jade/Fei Cui products.
- [ ] Jade classification is not globally required.
- [ ] Invalid jade classification values are rejected.
- [ ] Numeric measurements are validated.
- [ ] Common searchable fields remain queryable outside JSONB.
- [ ] Legitimate uncommon fields can be retained through bounded structured extensibility.
- [ ] ADMIN can create/update/read Task 008 product attributes.
- [ ] Guest cannot call ADMIN mutation endpoints.
- [ ] USER cannot call ADMIN mutation endpoints.
- [ ] CSRF is enforced for ADMIN mutations.
- [ ] Public published-product detail exposes customer-safe Task 008 data.
- [ ] Draft/archived visibility rules from Task 007 remain intact.
- [ ] Public DTOs do not expose persistence/security internals.
- [ ] Customer product detail displays gemology.
- [ ] Customer product detail displays only relevant/non-null measurements.
- [ ] VI/EN customer labels remain supported.
- [ ] No certificate/media functionality from Task 009 is implemented.
- [ ] Unit tests pass.
- [ ] PostgreSQL integration/migration tests pass.
- [ ] API/contract tests pass.
- [ ] E2E/system test passes.
- [ ] Task 001–007 regression gates pass.
- [ ] Typecheck/lint/build pass.
- [ ] `git diff --check` passes.
- [ ] Full diff is reviewed for scope and accidental artifacts.
- [ ] No secrets, build outputs, dependency folders, or local demo data are committed accidentally.
- [ ] Tested changes are committed and pushed to the official GitHub repository.
- [ ] PR is created against `main`.
- [ ] Merge occurs only after required gates pass.
- [ ] Remote `main` is verified after merge.
- [ ] Task 009 is not started.

---

# Preflight

Before coding:

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```

Expected remote:

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

Verify:

- working tree clean or any intentional local change understood,
- Task 007 merged into `main`,
- current Flyway highest version,
- Java 21 active,
- Docker available,
- backend baseline passes,
- frontend baseline passes,
- current catalog/browser regression passes.

Then create:

```bash
git checkout -b feature/gemology-product-model
```

Never work directly on `main`.

---

# Implementation review before commit

Before committing:

```bash
git status
git diff --check
git diff --stat
git diff
```

Confirm:

- only Task 008 scope changed,
- previous migrations unchanged,
- no generated build artifacts,
- no `node_modules`,
- no `.env`/secret files,
- no temporary SQL/demo seed accidentally committed,
- no unrelated UI redesign,
- no Task 009+ implementation.

---

# Commit / push / PR

Suggested commit message:

```text
feat(catalog): add gemology product model
```

Push:

```bash
git push -u origin feature/gemology-product-model
```

Verify the remote branch points to the tested commit.

Create a PR to `main` containing:

- scope summary,
- schema/migration summary,
- API changes,
- frontend changes,
- validation decisions,
- four-level test evidence,
- regression evidence,
- security notes,
- known intentional limitations,
- CI status or valid N/A reason.

Merge only after required checks/review pass.

After merge:

```bash
git checkout main
git pull --ff-only origin main
git status
git log -1 --oneline
```

Verify remote `main` contains the merge commit.

---

# Rollback / forward-fix policy

Do not edit an applied Flyway migration to fix a problem after merge.

If schema correction is required:

- add a new forward migration,
- keep already-applied migration history immutable,
- use application rollback only when schema compatibility permits it,
- do not run Flyway clean on shared/real environments.

---

# Definition of Done

Task 008 is DONE only when:

```text
implementation complete
+ database migration validated
+ four test levels pass
+ Tasks 001–007 regressions pass
+ diff reviewed
+ tested commit pushed
+ PR created
+ required gates pass
+ PR merged
+ remote main verified
+ Task 009 not started
```

A local implementation without pushed/verified Git history is not complete.

---

# Completion report format

At the end, report:

```text
LDYN Task 008 Report

Branch:
Changed files:
Migration:
Gemology schema:
Jewelry attribute schema:
Controlled values:
ADMIN APIs:
Public API changes:
Frontend changes:

Tests:
- Unit:
- Integration/PostgreSQL:
- API/Contract:
- E2E/System:
- Frontend typecheck/lint/build:
- Regression:
- CI:

Feature commit:
PR:
Merge commit:
Remote main verification:
Final status:

Task 009 started: NO
```
