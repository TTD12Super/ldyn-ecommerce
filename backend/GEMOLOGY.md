# Task 008 — Gemology and jewelry

Task 008 adds optional product-owned attributes. Task 007 identity, pricing,
translations, publish/archive rules, session authentication, RBAC and CSRF are
unchanged. No media, certificates, stock, search engine or admin form is added.

## Persistence and units

V5 adds `gemological_profiles` and `jewelry_attributes`. Each uses `product_id`
as primary key and foreign key to `products`; deletes are restricted, consistent
with catalog ownership. Timestamps are required; replacement preserves creation
time and updates modification time. V1–V4 are unchanged; no production seed data.

Profile columns: species, variety, primary_color, color_distribution,
transparency, shape, cut, origin, treatment, jade_treatment_classification,
stone_weight_ct, length_mm, width_mm, depth_mm, comments, additional_attributes.

Jewelry columns: jewelry_type, inner_diameter_mm, outer_diameter_mm, width_mm,
thickness_mm, circumference_mm, bead_diameter_mm, bead_count, jewelry_weight_g,
adjustable, material, metal_details, ring_size, necklace_length_mm,
additional_attributes.

All decimal dimensions and weights use Java BigDecimal / PostgreSQL
NUMERIC(12,3): greater than zero, less than 1,000,000,000, at most three
meaningful fractional digits. API rejects excess precision rather than rounding.
JSON numbers are required; numeric strings are rejected. Canonical units are
mm, ct and g (camelCase unit suffixes in JSON). Bead count is a positive 32-bit
integer; fractional JSON numbers are rejected. Unknown values remain null,
including adjustable (false means explicitly not adjustable).

The two primary keys index current product-detail lookups. Common fields are
normal columns, not JSONB. No filter endpoint currently queries them, so Task 010
may add secondary indexes based on actual predicates and query plans.

## Controlled values and validation

- Jewelry type: BANGLE, BEAD_BRACELET, RING, NECKLACE, OTHER (case-sensitive
  strings; numeric enum ordinals are rejected).
- Transparency: TRANSPARENT, TRANSLUCENT, OPAQUE, or null.
- Jade treatment classification: exactly A, B, C, B+C, or null. Only normalized
  species `jadeite` accepts it. `fei cui` and `fei-cui` map to `jadeite`.
  Classification is independent of general treatment; neither is inferred.
- Other searchable text is NFC, trimmed, whitespace-collapsed, lowercase,
  max 80 characters. This normalizes formatting/case, not every scientific
  synonym or language. No invented ontology or origin/treatment defaults.
- Comments: max 1,000 characters; metal details: 240; ring size: 80. These
  retain case. Blank supplied text, control characters and angle-bracket markup
  are rejected. Ring size is a bounded display designation, e.g. `US 7`;
  this task does not interpret or convert sizing systems.
- A jewelry section requires its type. BANGLE allows inner/outer diameter,
  width/thickness; outer diameter must exceed inner when both are known.
  BEAD_BRACELET allows circumference, bead diameter/count. RING allows ring
  size, width/thickness. NECKLACE allows necklace length. Irrelevant dedicated
  fields are rejected. Weight, adjustable, material and metal details are
  optional for all types. No type requires unknown measurements.

## Bounded extensions

Each section has a JSONB object (default `{}`). It deliberately accepts only
flat positive numeric measurements, maximum three allowlisted keys, at most
six meaningful fractional digits, less than 1,000,000, and at most 1,024
serialized characters (database limit: 1,024 UTF-8 bytes).

- Gemology: `refractiveIndex`, `specificGravity`, `birefringence`
  (dimensionless). Values are entered measurements, not validated lab findings.
- Jewelry: `pendantLengthMm`, `pendantWidthMm`, `pendantDepthMm`.
  These cover uncommon pendant dimensions without adding speculative subtypes.

Unknown keys, strings, null values, arrays, nested objects, zero/negative values
and executable content are rejected. Common fields cannot be duplicated in
JSONB. New extension keys require a reviewed contract change and, after V5 is
applied, a forward migration. No credentials or internal notes fit this numeric
allowlist. Comments and extensions are ADMIN-only and omitted from public DTOs.

## APIs

`GET /api/v1/admin/products/{productId}/gemology` returns both sections,
including null sections when no profile exists.
`PUT` at the same path creates or replaces both sections atomically and returns
200 with the stored, normalized data:

```json
{
  "gemology": {
    "species": "jadeite",
    "transparency": "TRANSLUCENT",
    "jadeTreatmentClassification": "A",
    "stoneWeightCt": 12.125,
    "additionalAttributes": { "specificGravity": 3.33 }
  },
  "jewelry": {
    "jewelryType": "BANGLE",
    "innerDiameterMm": 56.125,
    "outerDiameterMm": 72,
    "jewelryWeightG": 48.2
  }
}
```

This is full replacement: omitted/null sections delete that section;
omitted/null optional fields clear them. `{}` clears both. Empty gemology
objects are valid unknown profiles; a jewelry object must specify its type.
There is no PATCH behavior. Only DRAFT products are editable, preserving Task
007 policy; published/archived edits return 409 INVALID_PRODUCT_STATE. Reads
remain available to ADMIN for all states. The catalog application service
locks the product row inside the gemology transaction so publish and edits
serialize. A failure writing either table rolls back both. Modules do not call
each other's repositories.

Both ADMIN routes use existing session roles: guest 401, USER 403. PUT requires
the existing CSRF token/cookie exchange. Missing products return 404
PRODUCT_NOT_FOUND. Domain validation returns 400 GEMOLOGY_VALIDATION_FAILED
with fieldErrors; malformed JSON/type errors return existing 400 BAD_REQUEST.
Unknown request properties are rejected. Database conflicts return sanitized
409 GEMOLOGY_CONFLICT. All errors use ApiError and request IDs.

`GET /api/v1/products/{slug}?locale=vi|en` retains its existing contract and
adds nullable `gemology` and `jewelry` objects with the same camelCase field
names above. Comments, additionalAttributes, product foreign keys, timestamps
and persistence internals are excluded. Public list responses are unchanged.
Catalog checks published visibility before loading the two optional sections
(two fixed queries, no list N+1). Existing products require no attributes to
publish. Draft/archived/unknown slugs remain 404.

The customer `/products/:slug` page renders semantic definition lists with
VI/EN labels and localized numbers/explicit units. Only non-null, type-relevant
fields appear; false adjustable values remain visible. Text values use React
escaping. LDYN source attribution distinguishes these entries from laboratory
certification. Existing loading, fresh visibility, error and retry behavior remains.

## Verification

Use Java 21, Maven 3.9+, Node 24, npm 11+, Docker and installed frontend/e2e
dependencies. No local demo database is needed.

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-e2e.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-catalog-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-gemology-browser.sh
```

The browser Java classes may also run together with
`-Dit.test=AuthBrowserE2E,AdminBrowserE2E,CatalogBrowserE2E,GemologyBrowserE2E`
after building the frontend. Unit tests cover domain rules and strict DTO
mapping; PostgreSQL tests cover empty schema and V4 upgrade, constraints,
precision, JSONB, replacement/clear, rollback and publish/edit concurrency.
HTTP tests cover ADMIN/USER/guest, CSRF, validation envelopes and published-only
public additions. The gemology browser test independently authenticates ADMIN,
creates/updates/publishes fixtures via real APIs, then verifies guest bangle and
necklace pages in VI/EN at desktop/mobile sizes. Screenshots are ignored.

### Verification evidence — 2026-09-17

- Baseline main `878bdb2`: backend 50 unit + 63 integration/API tests;
  frontend 23 tests/typecheck/lint/build/audit; catalog browser and six home
  smoke tests passed before implementation.
- Final backend `clean verify`: 77 unit + 73 integration/API tests, zero
  failures/errors/skips; packaged production jar and Flyway/JPA validation PASS.
- Final combined browser gate: AuthBrowserE2E, AdminBrowserE2E,
  CatalogBrowserE2E and GemologyBrowserE2E all PASS. Gemology covers both device
  sizes and both languages, using four independent product fixtures.
- Frontend verification: typecheck, lint, all 30 tests, production build PASS;
  frontend and e2e audits report zero vulnerabilities. Home/routing/keyboard
  browser regression: six PASS.
- Task 003 read-only regressions: Compose configuration, PostgreSQL SELECT 1,
  Redis authenticated PONG, RabbitMQ connectivity and credentials PASS; all
  three local containers healthy. Repository verifier and diff checks PASS.
- Java 21.0.9, Maven 3.9.11, Node 24.19.0, npm 11.6.2. Backend/browser Maven
  runs used an isolated copy at `/private/tmp/ldyn008.09JQGm` to avoid the local
  IDE's interference with Maven target files. Source/test files were verified
  byte-identical to the feature checkout. No local demo data was changed.
- CI: N/A at this task's gate; `.github` has no executable workflow. CI
  implementation belongs to Task 028. No missing workflow is reported as PASS.
- Security review: existing auth/RBAC/session/CSRF/CORS configuration unchanged;
  explicit public DTOs omit comments/extensions/audit metadata; numeric JSONB
  allowlists reject executable/free-form content; no secret patterns found.
