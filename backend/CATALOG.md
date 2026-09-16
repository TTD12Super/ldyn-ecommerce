# Task 007 catalog foundation

The catalog module owns product identity, lifecycle, bilingual content, VND selling
prices, categories and collections. It uses the existing application/domain/
infrastructure/web DTO boundaries and parameterized JDBC repositories. Identity
continues to own session authentication and USER/ADMIN roles.

## Lifecycle and validation

New products are always `DRAFT`. Only drafts may be updated. Publishing requires
both `vi` and `en` names and nonblank descriptions. `DRAFT → PUBLISHED`,
`DRAFT → ARCHIVED` and `PUBLISHED → ARCHIVED` are the only transitions; archived
products are terminal. Repeating a transition returns `409 INVALID_PRODUCT_STATE`.
Row locks serialize edits and transitions. Public queries always require
`PUBLISHED`, including requests from ADMIN sessions.

Slugs are lowercase ASCII kebab case, at most 160 characters, and immutable after
creation. PUT must include the existing slug. SKU is trimmed, case-sensitive,
globally unique and at most 64 characters. Names are bounded to 200 characters;
product descriptions to 10,000; SEO title to 200 and SEO description to 500.
Drafts may start with no translations. Each supplied translation must have a
nonblank name, and each locale may occur only once. Categories and collections
require both translated names; their descriptions are optional and bounded to
2,000 characters. No fallback or machine-created translation is used.

Prices use Java `BigDecimal` and PostgreSQL `NUMERIC(15,0)`. API input must be a
positive whole number of VND, at most `999999999999999`; fractional amounts are
rejected before PostgreSQL can round them. This bound also keeps JSON numeric
amounts exactly representable by the frontend. There is no authoritative USD
price. Responses expose `{ "amount": 12500000, "currency": "VND" }`.

## Migration

`V4__catalog_foundation.sql` adds eight tables:

| Table | Responsibility |
| --- | --- |
| `products` | UUID, unique SKU/slug, lifecycle, canonical price and timestamps |
| `product_translations` | Product VI/EN names, descriptions and basic SEO |
| `categories`, `collections` | Language-independent UUID/slug and timestamps |
| `category_translations`, `collection_translations` | VI/EN names and descriptions |
| `product_categories`, `product_collections` | Unique associations with foreign keys |

Foreign keys, uniqueness, supported statuses/locales and positive prices are
database-enforced. Unique indexes serve slug/SKU lookups; a status/order index
serves the public list. Translation primary keys serve owner/locale lookups.
List queries fetch the selected translation in SQL without loading associations
per product. Associations are loaded only for detail requests.

V1–V3 remain immutable. Flyway stays enabled with clean disabled, and Hibernate
stays in `validate` mode for its existing mappings. Catalog persistence is JDBC;
PostgreSQL integration tests validate its schema and constraints.

## Public APIs

All six endpoints allow anonymous GET requests:

| Endpoint | Response |
| --- | --- |
| `/api/v1/products` | Published product summaries, paginated |
| `/api/v1/products/{slug}` | Published localized product detail, otherwise 404 |
| `/api/v1/categories` | Localized categories, paginated |
| `/api/v1/categories/{slug}` | Localized category |
| `/api/v1/collections` | Localized collections, paginated |
| `/api/v1/collections/{slug}` | Localized collection |

`locale=vi` is the default; `en` is also supported. Other locales return
`400 UNSUPPORTED_LOCALE`. Lists use `page` (zero-based), `size` (default 20,
maximum 100) and `sort` (default `createdAt,desc`). Sort fields are `createdAt`
and `slug`, plus `sellingPriceVnd` for products; directions are `asc` and `desc`.
An ID tie-break keeps ordering deterministic. Invalid parameters are rejected.
Each list returns `{items,page,size,totalElements,totalPages}`.

A product summary contains `id`, `sku`, `slug`, `status`, localized `name` and
`price`. Detail adds `description`, `seoTitle`, `seoDescription`, `categories`
and `collections`. Each localized category/collection is
`{id,slug,name,description}`. Public responses use explicit DTOs without
persistence, identity or audit metadata.

## ADMIN APIs

| Method | Endpoint | Result |
| --- | --- | --- |
| POST | `/api/v1/admin/products` | Create draft, 201 |
| GET | `/api/v1/admin/products` | Paginated products in all states |
| GET | `/api/v1/admin/products/{id}` | Full product with all translations |
| PUT | `/api/v1/admin/products/{id}` | Replace editable draft data, 200 |
| POST | `/api/v1/admin/products/{id}/publish` | Publish valid draft, 200 |
| POST | `/api/v1/admin/products/{id}/archive` | Archive draft/published product, 200 |
| POST / PUT | `/api/v1/admin/categories` / `/{id}` | Create/update category, 201/200 |
| POST / PUT | `/api/v1/admin/collections` / `/{id}` | Create/update collection, 201/200 |

Product create/update body:

```json
{
  "sku": "LDYN-001",
  "slug": "jade-bangle-001",
  "sellingPriceVnd": 12500000,
  "translations": [
    {"locale":"vi","name":"Vòng ngọc","description":"Mô tả sản phẩm","seoTitle":"","seoDescription":""},
    {"locale":"en","name":"Jade bangle","description":"Product description","seoTitle":"","seoDescription":""}
  ],
  "categoryIds": [],
  "collectionIds": []
}
```

Association arrays replace the draft's complete association set and accept at
most 50 unique IDs each. Unknown references are rejected transactionally.
Category/collection input is `{slug,translations:[{locale,name,description}]}`.
IDs and timestamps are generated by the server. Admin product responses contain
`id`, `sku`, `slug`, `status`, `sellingPriceVnd`, `translations`, `categoryIds`,
`collectionIds`, `createdAt`, `updatedAt`. Taxonomy responses contain `id`, `slug`,
`translations`, `createdAt`, `updatedAt`. Unknown JSON fields are rejected;
clients cannot assign lifecycle status or internal identity fields.

Use the existing HttpOnly session cookie. Fetch `/api/v1/auth/csrf`, retain its
cookie and send its returned token in `X-CSRF-TOKEN` for every mutation. Guest
admin requests are 401, authenticated USER requests are 403, and missing/invalid
CSRF is 403 even for ADMIN. CORS adds PUT only within `/api/v1/admin/**`;
allowlisted origins and default-deny routing are retained. No new auth scheme,
development bypass, or production seed account is added.

Errors retain `{code,message,requestId,fieldErrors}`. Catalog codes include
`PRODUCT_NOT_FOUND`, `CATEGORY_NOT_FOUND`, `COLLECTION_NOT_FOUND`, the corresponding
`*_SLUG_CONFLICT` codes, `PRODUCT_SKU_CONFLICT`, `INVALID_PRODUCT_STATE`,
`CATALOG_VALIDATION_FAILED` and `UNSUPPORTED_LOCALE`. Generic malformed HTTP errors
continue using the common envelope. SQL, constraints and submitted sensitive
values are not exposed.

## Storefront and verification

`/products` and `/products/:slug` use real same-origin APIs with locale selection,
VND formatting, pagination, loading/empty/error states, retry, responsive layout
and keyboard navigation. Home links to the catalog. There is no production
fixture content or fake product photography.

With Java 21, Node 24, Docker and existing dependencies installed:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-catalog-browser.sh
PLAYWRIGHT_CHANNEL=chrome npm --prefix e2e run verify
```

Unit tests cover domain validation/lifecycle and frontend states. PostgreSQL
tests cover migrations, constraints, transactions and public visibility. API
tests use real sessions, role loading and CSRF exchange. The catalog browser
test starts a real backend and PostgreSQL, serves the production frontend build,
logs in as a controlled test ADMIN, creates/updates/publishes a bilingual product
with associations, browses as a guest at desktop/mobile sizes, then archives it
and verifies it is hidden. Auth/admin browser suites remain separate regressions.
Only selected test-fixture screenshots belong in `docs/screenshots/task007`;
all other test artifacts remain ignored.

GitHub CI is N/A while `.github/workflows` contains only its placeholder; executable
CI belongs to Task 028. This does not waive locally executable gates.

## Limits and rollback

No gemology, media, certificates, stock/SOLD, advanced filtering/search, cart,
checkout, payments, delivery or complete admin dashboard is implemented.
Basic browser titles/content are supported; sitemap, SSR and full SEO are later
work. Catalog writes currently have no separate catalog audit trail.

V4 is additive and forward-only. An older compatible application can leave these
tables intact; do not drop catalog data, run Flyway clean or rewrite applied
migrations during rollback. Schema corrections require a new reviewed migration.
