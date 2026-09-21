# Product discovery

`GET /api/v1/products` performs published-only search, filtering, sorting and
pagination in PostgreSQL. The selected `locale` translation is both searched
and returned. Different filters use AND; repeated values of one filter use OR.
Blank `q` behaves as no keyword search. Unknown parameters and invalid values
return the existing `CATALOG_VALIDATION_FAILED` envelope.

## Parameters

- `locale=vi|en`, `q` (maximum 120 Unicode code points)
- repeated `jewelryType`, `species`, `primaryColor`, `transparency`, `treatment`,
  `jadeTreatmentClassification`, `origin` (maximum 10 values each)
- `innerDiameterMinMm`, `innerDiameterMaxMm`, `beadDiameterMinMm`,
  `beadDiameterMaxMm` (positive decimal millimetres, scale <= 3)
- `minPriceVnd`, `maxPriceVnd` (non-negative whole VND)
- `hasCertificate=true|false`, repeated `laboratory`
- repeated stable `collection` and `category` slugs
- `availability=AVAILABLE|UNAVAILABLE` (Task 011 authoritative inventory)
- zero-based `page`, `size` 1–100
- `sort=createdAt,asc|desc`, `sellingPriceVnd,asc|desc`, or the backward-compatible
  `slug,asc|desc`; every order adds `p.id ASC` as an immutable tie-breaker

Search covers the chosen translation's name and description plus SKU and slug.
`%`, `_` and the escape character are treated literally. Certificate filters
use only `publicly_visible` Task 009 metadata; they do not imply independent
verification. An unknown category or collection slug returns an empty page.
Availability is defined by Task 011 inventory: enabled stock minus sold units and
unexpired active holds must be greater than zero. Missing inventory, disabled,
fully held or sold-out stock matches `UNAVAILABLE`. Both filters remain published-only.
Omitting availability preserves the existing all-published catalog. No private
reservation details are returned. Certificate JSON snapshots are never searched.

The response keeps the Task 007 page shape and Task 009 batched primary image.
Filtering/count predicates are identical. `EXISTS` avoids duplicate rows for
category, collection, gemology, jewelry and certificate relations. All customer
values are bound parameters; only `CatalogPage`'s fixed sort allowlist produces
SQL fragments.

## Index and plan evidence

V7 enables PostgreSQL `pg_trgm` and adds indexes for translation keyword search,
published price ordering, normalized gemology/jewelry predicates, reverse
category/collection membership, and public laboratory lookup. Existing V4
`(status, created_at DESC, id)` remains the newest-order index.

Measured on PostgreSQL 17.11 with 10,000 products, 20,000 translations, 10,000
gemology rows, 10,000 jewelry rows, 8,333 taxonomy links and 1,000 public
certificates. `EXPLAIN (ANALYZE, BUFFERS)` was run after `ANALYZE`; fixtures lived
only in a disposable container.

| Query shape | Observed plan summary | Time |
|---|---|---:|
| Published newest | `ix_products_status_created` index-only scan | 0.119 ms |
| Price range + ascending price | `ix_products_status_price` index-only scan | 0.074 ms |
| Species + jewelry type | status order + `ix_gemology_species`/PK probes | 0.227 ms |
| Bangle inner diameter | bounded status-order/PK probes | 0.114 ms |
| Collection + species | semi-join plus `ix_gemology_species` | 0.306 ms |
| Selective keyword | hash join/sequence scan chosen at 10k rows | 10.846 ms |
| Public laboratory | `ix_certificates_public_laboratory` index scan | 2.076 ms |
| Combined price/gemology/size/collection | price and jewelry indexes + semi-joins | 2.061 ms |

PostgreSQL preferred a sequence scan for the four-column keyword OR at this
small data volume despite trigram indexes. This is accepted measured behavior;
no external search service or more complex UNION query is justified yet.

Page ordering is deterministic for a fixed dataset, but offset pagination is not
a snapshot across concurrent writes. Capacity/concurrency claims remain deferred
to Task 030.

## Controlled gemstone discovery (additive)

V10 adds `product_discovery_profiles` and `product_discovery_attributes` beside
the existing gemology model. `gemological_profiles` and every legacy filter
remain authoritative for their original contract; products may have no new
profile while historical data is reviewed.

New repeated parameters are `gemstoneType`, `stoneGrade`, `stoneColor`,
`stoneOrigin`, `stoneTreatment`, and `productType` (up to 10 values each).
Values are uppercase controlled codes. Different dimensions combine with AND;
repeated values in one dimension combine with OR. A grade, color, origin, or
treatment must be supported by the selected gemstone type, otherwise the
existing `CATALOG_VALIDATION_FAILED` envelope is returned. The old `species`,
`primaryColor`, `treatment`, `origin`, `jewelryType`, certificate, taxonomy,
price, size, availability, search, sort, and pagination parameters are kept.

`GET /api/v1/products/facets?locale=vi|en` keeps the legacy facet fields and
adds `gemstones`, `productTypes`, and, when `gemstoneType` is selected,
`grades`, `colors`, `stoneOrigins`, and `stoneTreatments`. Counts are grouped
from published products matching the current discovery context; zero-count
options are omitted. Facet labels are localized by the backend registry.

The V10 backfill only copies exact, known legacy species, jewelry types, jade
treatment classes, generic colors, and approved origins. Unknown or ambiguous
legacy values stay in the old columns and are not guessed.
