# Task 010 — Search, Filter and Sort

**Branch:** `feature/product-search-filter`  
**Repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependency:** Task 009 merged  
**Stop before:** Task 011

---

## 1. Read first

Read only what is relevant, but treat these as authoritative:

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`
- `docs/07_DATABASE_DESIGN.md`
- `docs/08_DATABASE_MIGRATION_POLICY.md`
- `docs/09_API_CONTRACT_RULES.md`
- `docs/10_AUTH_SECURITY.md`
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/12_CERTIFICATE_MEDIA.md`
- `docs/20_CONTENT_SEO_I18N_CURRENCY.md`
- `docs/21_FRONTEND_UX.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/30_CODING_STANDARDS.md`
- `docs/32_DEFINITION_OF_DONE.md`
- `tasks/007_CATALOG_CATEGORY_COLLECTION.md`
- `tasks/008_GEMOLOGY_PRODUCT_MODEL.md`
- `tasks/009_MEDIA_CERTIFICATE.md`
- `backend/GEMOLOGY.md`
- merged Task 009 media/certificate implementation and docs on `main`

Before coding, inspect actual merged code. Do not guess current contracts.

Inspect at minimum:

- latest Flyway migration number
- `GET /api/v1/products`
- current page/size/sort behavior
- product translations
- category/collection joins
- Task 008 gemology/jewelry schema + normalization
- Task 009 certificate/public visibility + primary media projection
- product lifecycle
- security/default-deny behavior
- `/products` frontend
- existing verification/browser scripts

---

## 2. Goal

Implement production-oriented public product discovery using:

- server-side keyword search
- allowlisted filters
- deterministic sorting
- stable page-based pagination
- PostgreSQL-backed execution
- measured indexes
- customer-facing URL-driven search/filter UI

Backend remains authoritative for public visibility, parsing/validation, AND/OR semantics, sort allowlists, pagination bounds, SQL execution, and published-only discovery.

Frontend only expresses discovery intent through documented query parameters.

---

## 3. Existing contracts to preserve

### Task 007
- product identity, SKU, slug
- VI/EN translations
- categories/collections
- canonical VND price
- published-only public catalog
- current page response contract

### Task 008
- normalized gemological profile
- jewelry type
- normalized measurements
- species, primary color, transparency, treatment
- jade treatment classification
- customer-safe gemology output

### Task 009
- product media
- primary image
- certificate metadata + attachments
- public/private asset visibility
- certificate-reported snapshot separate from normalized product gemology

Task 010 must search/filter normalized catalog fields. Do not use certificate snapshot JSON as the product search model.

---

## 4. Scope boundaries

Do **not** implement:

- stock quantity, reservation, TTL, oversell locking → Task 011
- cart/wishlist/compare
- checkout/payment/order/shipping
- review/rating persistence
- best-selling/highest-rated/most-viewed without authoritative data
- personalization/recommendation
- AI/RAG/vector/semantic search
- Elasticsearch/OpenSearch
- full storefront redesign
- production capacity claims

### Availability
If authoritative availability already exists on merged `main`, expose it.

If not, do not fabricate inventory. Public discovery remains based on current sellable/public catalog rules and true stock-aware filtering is deferred to Task 011.

Completion report must state exact implemented availability semantics.

---

## 5. Public discovery API

Extend:

```http
GET /api/v1/products
```

Recommended parameters:

```text
locale
q
jewelryType
species
primaryColor
transparency
treatment
jadeTreatmentClassification
origin
innerDiameterMinMm
innerDiameterMaxMm
beadDiameterMinMm
beadDiameterMaxMm
minPriceVnd
maxPriceVnd
hasCertificate
laboratory
collection
category
availability     # only if authoritative
page
size
sort
```

Exact names may adapt to existing conventions, but final names must be documented and contract-tested.

Do not silently accept undocumented aliases.

---

## 6. Filter semantics

Default semantics:

```text
different dimensions      -> AND
repeated same dimension   -> OR
lower + upper range       -> AND
q + filters               -> AND
```

Example meaning:

```text
PUBLISHED
AND q matches
AND jewelryType = BANGLE
AND (primaryColor = green OR lavender)
AND transparency = TRANSLUCENT
AND price >= 10,000,000
AND price <= 30,000,000
AND collection = high-jade
```

Prefer repeated query parameters over ambiguous comma parsing unless existing API conventions require otherwise.

Bound repeated values to prevent abuse.

---

## 7. Keyword search

Support bounded `q`.

Search must be server-side and locale-aware.

At minimum consider:

- selected locale product name
- selected locale description
- SKU when useful
- slug when useful

Rules:

- trim input
- normalize repeated whitespace if compatible
- case-insensitive expected matching
- Unicode-safe
- blank behavior explicitly defined
- max length around 100–128 code points
- reject control characters
- never render raw query as HTML
- never load full catalog into Java memory
- do not accidentally search one locale and return another

SKU/slug exact or prefix matching is acceptable if documented.

---

## 8. PostgreSQL search strategy

Use PostgreSQL only for Task 010.

Allowed choices:

- parameterized `ILIKE`/prefix search
- `pg_trgm` + GIN/GiST
- PostgreSQL full-text search

Choose based on current schema and measured query behavior.

If `pg_trgm` is used:

- add via new Flyway migration
- verify Testcontainers PostgreSQL support
- document why
- add only indexes actually used

Do not add external search infrastructure.

---

## 9. Gemology and jewelry filters

Use Task 008 normalized fields.

Support where present:

```text
species
primaryColor
transparency
treatment
jadeTreatmentClassification
origin
jewelryType
```

Jewelry types:

```text
BANGLE
BEAD_BRACELET
RING
NECKLACE
OTHER
```

Rules:

- controlled enums reject unsupported values
- null/unknown values do not match concrete requested filters
- species normalization follows Task 008
- Jade classification remains separate from generic treatment
- origin only if actually stored
- never infer gemology from certificate snapshot

### Measurement filters

At minimum where current fields exist:

```text
innerDiameterMinMm
innerDiameterMaxMm
beadDiameterMinMm
beadDiameterMaxMm
```

Additional normalized ranges only if clearly justified.

Rules:

- parse with `BigDecimal`
- explicit units in parameter names
- positive values where applicable
- lower <= upper
- respect Task 008 precision
- missing measurement does not match a requested concrete range
- no free-form unit conversion

---

## 10. Price filters

Use canonical VND only:

```text
minPriceVnd
maxPriceVnd
```

Rules:

- exact numeric type; no float/double
- validate according to existing price rules
- `min <= max`
- no authoritative USD filtering
- no live FX
- DB predicate uses canonical `selling_price_vnd`

---

## 11. Collection/category filters

Use stable slugs:

```text
collection=<slug>
category=<slug>
```

Rules:

- existing Task 007 relations only
- repeated values may be OR
- translated names are display-only, not identity
- unknown slug behavior must be explicit
- use `EXISTS` or duplicate-safe query construction
- never multiply result rows accidentally

---

## 12. Certificate filters

Use Task 009 public certificate metadata.

Minimum:

```text
hasCertificate
laboratory
```

`hasCertificate=true` means at least one customer-visible/finalized certificate permitted by Task 009 rules.

Rules:

- private/staged certificate data never matches public filters
- uploaded certificate is not proof of authenticity
- do not search certificate snapshot JSON by default
- do not fetch verification URLs
- do not invent `verified=true`

---

## 13. Sorting

Keep current style if practical:

```text
sort=createdAt,desc
sort=sellingPriceVnd,asc
sort=sellingPriceVnd,desc
```

Minimum supported:

- newest
- price ascending
- price descending

Optional: name sort only if locale behavior is clear.

Never implement fake best-selling, highest-rated, most-viewed, or personalized sorting.

All SQL sort fragments must come from a server-side allowlist. Never interpolate raw sort strings into SQL.

---

## 14. Pagination

Preserve page/size API unless a reviewed compatibility change is required.

Rules:

- zero-based `page` unless current contract says otherwise
- page >= 0
- size >= 1
- preserve current max size (typically 100)
- every sort gets immutable unique tie-breaker, usually `p.id`
- changing filters/search/sort resets frontend page to 0
- pagination preserves all active query params

Examples:

```sql
ORDER BY p.created_at DESC, p.id ASC
```

```sql
ORDER BY p.selling_price_vnd ASC, p.id ASC
```

Document:

```text
deterministic ordering for a fixed dataset != snapshot consistency during concurrent writes
```

Do not switch to cursor pagination in this task unless already justified.

---

## 15. Query construction

Required:

- bind parameters for all customer values
- raw query values never become SQL fragments
- sort field/direction from allowlist only
- public visibility predicate cannot be omitted
- count and item query use identical discovery predicates
- locale join remains correct
- optional Task 008/009 filters use correct `EXISTS`/join semantics
- avoid duplicate rows
- avoid N+1
- DB performs filtering/sorting/pagination
- no full-result filtering in application memory

If an abstraction is introduced, keep it small. Do not add a heavy query DSL without strong justification.

---

## 16. Migration and indexes

Inspect actual sequence first. Task 010 likely adds the next migration after V6, e.g.:

```text
V7__product_search_indexes.sql
```

Never edit applied migrations.

Add only indexes justified by real discovery paths.

Candidates to measure:

```text
products(status, created_at, id)
products(status, selling_price_vnd, id)
product_translations(locale, name)
gemological_profiles(species)
gemological_profiles(primary_color)
gemological_profiles(transparency)
gemological_profiles(jade_treatment_classification)
jewelry_attributes(jewelry_type)
jewelry_attributes(inner_diameter_mm)
jewelry_attributes(bead_diameter_mm)
product_collections(collection_id, product_id)
product_categories(category_id, product_id)
product_certificates(product_id)
```

Do not index every nullable column automatically.

---

## 17. Query-plan evidence

Document representative PostgreSQL plans using controlled data.

Measure at minimum:

1. published newest
2. price range + price sort
3. species + jewelry type
4. bangle inner-diameter range
5. collection + gemology
6. keyword search
7. certificate/laboratory
8. combined filters

Use:

```sql
EXPLAIN (ANALYZE, BUFFERS)
```

Document in a concise file such as:

```text
backend/SEARCH_FILTER.md
```

Include representative data volume, query shape, indexes considered, chosen indexes, observed plan summary, and deferred optimization.

Do not commit huge production benchmark seed data or make tests brittle to a specific valid query plan.

---

## 18. Public response

Preserve current page response shape unless a compatible additive field is needed.

Concept:

```json
{
  "items": [
    {
      "id": "...",
      "sku": "...",
      "slug": "...",
      "status": "PUBLISHED",
      "name": "...",
      "price": { "amount": 28000000, "currency": "VND" },
      "primaryMedia": {
        "id": "...",
        "type": "IMAGE",
        "url": "/api/v1/assets/...",
        "altText": "..."
      }
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 42,
  "totalPages": 3
}
```

Keep list payload compact. Do not return full gemology/certificate payload per list item unless already required.

Facets/counts are optional and should not be added blindly.

---

## 19. Error/security contract

Reuse existing `ApiError`.

Invalid query input must return sanitized 400 errors, including unsupported enum/sort, malformed decimal, negative range, `min > max`, invalid page/size, oversized q, or too many repeated values.

Security requirements:

- parameterized SQL
- bounded q length
- bounded repeated values
- bounded page size/ranges
- sort allowlist
- no raw regex
- no SQL fragments
- correct wildcard escaping
- no reflected XSS
- no private certificate/media data
- published-only visibility
- request IDs preserved
- existing CORS/security headers unchanged

Public GET search requires no CSRF. No admin mutation is needed.

---

## 20. Performance requirements

Required:

- search/filter/sort/page in PostgreSQL
- bounded response size
- no per-product gemology/media/certificate query
- no N+1
- count query matches filters
- measured indexes
- documented plans
- no speculative distributed search stack

For ~10k products, PostgreSQL remains default unless measurements prove otherwise.

No concurrency/capacity claims before Task 030.

---

## 21. Frontend `/products`

Upgrade existing list page into discovery UI.

URL query parameters are source of truth.

Required controls:

- keyword search
- sort
- jewelry type
- species
- color
- transparency
- treatment / Jade classification where relevant
- VND price range
- meaningful size ranges
- certificate presence/laboratory
- collection
- category if final API includes it
- availability only if authoritative
- clear filters
- active-filter summary/chips where practical

Suggested layout:

```text
Desktop:
Search + Sort
Filter sidebar/panel + product grid

Mobile:
Search + Sort
Accessible filter panel/drawer
Product grid
```

Do not perform the full future storefront redesign.

### Query behavior

- TanStack Query key includes every active discovery parameter
- obsolete requests cancelled where supported
- small debounce for text input is acceptable
- filter/search/sort change => `page=0`
- pagination keeps all filters
- refresh preserves state
- Back/Forward restores state
- clearing filters preserves intended locale/sort defaults
- invalid URL params handled consistently
- empty results are not application errors
- Task 009 primary image remains visible
- no client-side filtering of a paged server result

---

## 22. Accessibility / SEO

Accessibility:

- labeled controls
- semantic filter grouping
- keyboard access
- visible focus
- mobile filter panel keyboard-close
- selected state not color-only
- sensible result-status announcements
- explicit units
- VI/EN labels
- usable mobile layout

SEO:

- product detail slug remains canonical
- arbitrary filter combinations should not become uncontrolled canonical URLs
- search text must not be injected unsafely into metadata
- broader SEO remains Task 020

---

## 23. Deterministic test fixtures

Automated tests must create their own fixtures.

Include combinations like:

```text
jadeite bangle / green / translucent / A / 56 mm / certificate / collection A
jadeite bangle / lavender / opaque / B / 58 mm / no certificate / collection B
nephrite bracelet / green / bead size / certificate
agate ring / red / different price / no certificate
published product without gemology
archived product matching keyword
draft product matching every filter
```

Fixtures must prove AND between dimensions, OR within a repeated dimension, pagination ordering, and visibility exclusions.

Do not seed these through production Flyway.

---

## 24. Mandatory testing

All four levels must run unless genuinely N/A with written reason.

### Level 1 — Unit
Cover q normalization/bounds, enum parsing, repeated-value normalization, AND/OR semantics, price/measurement ranges, min > max, certificate/availability parsing where applicable, sort allowlist, page/size bounds, tie-breaker mapping, and no raw user interpolation into SQL fragments.

### Level 2 — Integration
Use PostgreSQL/Testcontainers.

Cover:

- new migration from empty DB
- upgrade from Task 009 schema
- old migrations unchanged
- extension creation if used
- keyword + locale behavior
- jewelry type, species, multi-color OR, transparency, treatment, Jade class
- measurement + price ranges
- collection/category where implemented
- certificate presence/lab
- availability if authoritative
- combined filters
- PUBLISHED-only
- DRAFT/ARCHIVED excluded
- stable ordering under equal `createdAt`/price
- correct counts/pages
- no duplicate rows
- primary media still works
- no private certificate leakage

### Level 3 — API/Contract
Cover happy paths, invalid input, visibility, page metadata, and stable `ApiError`.

Minimum happy path:

- q only
- one filter
- multiple filters
- repeated filter values
- price/measurement range
- certificate
- collection
- newest
- price asc/desc
- pagination
- VI + EN

Minimum invalid cases:

- unsupported enum
- bad decimal
- negative range
- min > max
- unsupported sort/direction
- oversized q
- too many repeated values
- invalid page/size

### Level 4 — E2E/System
Browser flow with real backend + PostgreSQL:

1. create deterministic products
2. add Task 008 attributes
3. attach Task 009 primary media/certificate where needed
4. include matching DRAFT and ARCHIVED products
5. guest opens `/products`
6. search
7. filter jewelry type/species/color
8. apply size/treatment/certificate/collection/price
9. sort price ascending
10. paginate
11. verify URL state
12. Back/Forward restores state
13. clear filters
14. switch VI/EN
15. verify mobile filter UX
16. verify DRAFT/ARCHIVED never appear

---

## 25. Verification gates

During development, prefer targeted tests.

Before completion run all required gates:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
git diff --check
```

Also run existing browser regressions present on merged `main`, including auth/admin/catalog/gemology/media, plus a Task 010 search/filter browser gate.

Likely examples:

```bash
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-e2e.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-catalog-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-gemology-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-media-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-search-browser.sh
```

Use actual scripts that exist on merged `main`.

Also verify Flyway, query plans, security/input handling, current dependency checks, and frontend typecheck/lint/tests/build.

CI may be reported N/A only if Task 028 still owns executable CI and none exists yet.

---

## 26. Documentation

Add/update concise documentation for:

- query parameters
- AND/OR semantics
- units
- locale behavior
- sort allowlist
- availability semantics
- certificate filter semantics
- pagination behavior/limitations
- search strategy
- indexes
- query-plan evidence
- known performance limits

Prefer:

```text
backend/SEARCH_FILTER.md
```

Do not duplicate entire catalog/gemology/media docs.

---

## 27. Preflight and branch

From repo root:

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
git log -1 --oneline
```

Require:

```text
origin = https://github.com/TTD12Super/ldyn-ecommerce.git
main clean
main up to date
Task 009 merged
```

Verify Java 21:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

Run merged baseline before coding:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
```

Run current critical browser regressions.

Then:

```bash
git checkout -b feature/product-search-filter
```

If preflight fails, stop and report.

---

## 28. Completion workflow

After implementation:

1. Run all four test levels.
2. Run regression/security/performance/build gates.
3. Review:

```bash
git status
git diff --stat
git diff
git diff --check
```

Confirm:

- no secrets
- no unrelated files
- no previous migration changed
- no benchmark/generated dataset committed
- no fake inventory/sales/review data
- no raw SQL interpolation
- no disabled tests/security
- no Task 011+ implementation

Commit:

```bash
git add .
git commit -m "feat(catalog): add product search filters and sorting"
```

Push:

```bash
git push -u origin feature/product-search-filter
```

Verify remote branch SHA.

Create PR:

```text
feature/product-search-filter -> main
```

PR must summarize search/filter semantics, sort/pagination, availability semantics, migration/indexes, query-plan evidence, API/frontend changes, security impact, four test levels, regressions/build, rollback/compatibility, screenshots, and known limits.

Merge only when all required gates pass.

After merge:

```bash
git checkout main
git pull --ff-only origin main
git branch --show-current
git log -1 --oneline
git status
```

Verify merge commit exists on remote `main`.

Stop before Task 011.

---

## 29. Acceptance checklist

### Search / filters
- [ ] server-side locale-aware keyword search
- [ ] bounded/normalized q
- [ ] jewelry type
- [ ] species
- [ ] color
- [ ] transparency
- [ ] treatment
- [ ] Jade classification
- [ ] meaningful size ranges
- [ ] VND price range
- [ ] collection
- [ ] certificate presence
- [ ] laboratory
- [ ] category if final contract includes it
- [ ] availability authoritative or explicitly deferred
- [ ] AND across dimensions
- [ ] OR within repeated dimension
- [ ] null values do not falsely match

### Sort / pagination
- [ ] newest
- [ ] price asc
- [ ] price desc
- [ ] unsupported sort rejected
- [ ] unique deterministic tie-breaker
- [ ] page/size bounds
- [ ] frontend resets page on discovery changes
- [ ] query state preserved
- [ ] offset concurrency limitation documented

### Visibility / safety
- [ ] public products only
- [ ] DRAFT excluded
- [ ] ARCHIVED excluded
- [ ] private/staged certificate/media never leaks
- [ ] parameterized SQL
- [ ] no raw client sort SQL
- [ ] no N+1
- [ ] no duplicate rows

### Database / performance
- [ ] next immutable migration only
- [ ] useful indexes only
- [ ] representative EXPLAIN evidence
- [ ] no huge production benchmark seed
- [ ] PostgreSQL performs search/filter/sort/page

### Frontend
- [ ] search/filter/sort UI
- [ ] URL source of truth
- [ ] refresh + Back/Forward preserve state
- [ ] clear filters
- [ ] empty state
- [ ] Task 009 images still render
- [ ] VI/EN
- [ ] mobile interaction
- [ ] accessibility basics

### Verification
- [ ] Unit PASS
- [ ] Integration PASS
- [ ] API/Contract PASS
- [ ] E2E/System PASS
- [ ] backend clean verify PASS
- [ ] frontend verification PASS
- [ ] auth/admin/catalog/gemology/media regression PASS
- [ ] Task 010 browser gate PASS
- [ ] Flyway PASS
- [ ] security/input review PASS
- [ ] `git diff --check` PASS

### Git / merge
- [ ] official remote verified
- [ ] correct feature branch
- [ ] no direct main work
- [ ] diff reviewed
- [ ] tested commit
- [ ] pushed
- [ ] remote SHA verified
- [ ] PR created
- [ ] checks/review passed
- [ ] merged
- [ ] remote main verified
- [ ] Task 011 not started

---

## 30. Definition of Done

Task 010 is Done only when:

```text
Scope                     PASS
Search                    PASS
Filters                   PASS
Sort                      PASS
Pagination                PASS
Visibility                PASS
Indexes / query plans     PASS
Frontend discovery UX     PASS
Unit                      PASS
Integration               PASS
API/Contract              PASS
E2E/System                PASS
Regression/build          PASS
Migration validation      PASS
Security/input review     PASS
Diff review               PASS
Commit                    PASS
Push                      PASS
PR                        PASS
Merge                     PASS
Remote main verified      PASS
Task 011 not started      PASS
```

Anything less is not Done.

---

## 31. Final report

Keep the final report concise:

```text
Task:
Branch:
Migration:
Search strategy:
Supported filters:
Supported sorts:
Availability semantics:
Pagination:
Indexes:
Query-plan evidence:
API changes:
Frontend changes:
Unit:
Integration:
API/Contract:
E2E/System:
Regression/build:
Security:
Known limitations:
Commit:
Remote branch SHA:
PR:
Merge status:
Merge commit:
Remote main verification:
Next task:
```

Then stop.

Do not start Task 011 unless explicitly instructed.
