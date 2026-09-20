# Task 009 — Media and Certificate

**Branch:** `feature/media-certificate`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 008 merged

---

## Read first

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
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
- `backend/GEMOLOGY.md`

Before implementation, inspect the actual merged Task 008 code and current `main`:

- current Flyway migration sequence,
- Task 007 product lifecycle and DRAFT-only editing rules,
- Task 008 gemology APIs and public product-detail contract,
- current `USER` / `ADMIN` RBAC implementation,
- persistent session authentication,
- CSRF and CORS configuration,
- existing `ApiError` contract,
- catalog repositories/services/controllers,
- frontend `/products` and `/products/:slug`,
- current test/browser scripts.

Do not guess existing contracts. Extend the current implementation cleanly.

---

# Goal

Implement secure product media and laboratory certificate management for LDYN.

Task 009 must provide:

- multiple ordered product media assets,
- one primary product image,
- optional high-resolution zoom source,
- video support at the metadata/storage-contract level,
- localized VI/EN alt text,
- laboratory certificate metadata,
- certificate image/PDF attachments,
- a certificate-reported gemological snapshot distinct from LDYN commercial/gemology data,
- a storage abstraction that keeps binary objects out of PostgreSQL,
- a safe local-development storage implementation,
- a secure ADMIN upload authorization + upload + finalize flow,
- explicit public/private access rules,
- customer-facing product media/certificate display,
- regression-safe integration with Task 007 catalog and Task 008 gemology.

This task must make the storefront capable of displaying real product assets without turning the database into binary storage.

Task 009 does **not** implement inventory, search/filter, cart, checkout, production admin catalog workflows, image recommendation, AI, or future commerce tasks.

---

# Current architecture to preserve

Task 007 currently owns:

- product identity,
- SKU/slug,
- DRAFT/PUBLISHED/ARCHIVED lifecycle,
- VND selling price,
- VI/EN product content,
- categories/collections,
- public published-only catalog,
- ADMIN catalog APIs.

Task 008 currently owns:

- `gemological_profiles`,
- `jewelry_attributes`,
- Task 008 normalized gemology/jewelry values,
- DRAFT-only gemology mutation,
- published-only public product detail,
- customer gemology display.

Task 009 must preserve those contracts.

In particular:

1. Do not edit published/archived product media or certificates if the established catalog rule is DRAFT-only mutation.
2. Do not make media/certificate data a second source of truth for product identity, price, or Task 008 gemology.
3. Do not change current auth/session/RBAC architecture.
4. Do not disable CSRF or loosen CORS for file uploads.
5. Do not expose storage object keys as authorization.
6. Do not modify V1–V5 migrations.

---

# Core media principles

The implementation must satisfy all of the following:

1. Binary image/video/PDF data is never stored directly in PostgreSQL.
2. PostgreSQL stores metadata and relationships only.
3. Product media supports deterministic ordering.
4. At most one product media item is the primary image.
5. A high-resolution zoom source is associated with an image, not shown as a duplicate gallery item.
6. Localized alt text is stored separately from object identity.
7. Storage keys are server-generated and unpredictable.
8. Original client filenames are never trusted as filesystem/object paths.
9. Public URLs must not make private/staged objects public accidentally.
10. Staged uploads remain inaccessible to guests.
11. A finalized media/certificate record is created only after server-side verification of the stored object.
12. Product publication remains independent from temporary upload state.
13. Public product pages must not claim that an uploaded certificate has been independently verified unless an explicit verification state actually supports that claim.

---

# Supported product media

Support at minimum:

```text
IMAGE
VIDEO
```

A product image may optionally have a separate zoom source.

Recommended logical media fields:

```text
id
product_id
media_type
primary
sort_order
display_object_id
zoom_object_id nullable
created_at
updated_at
```

For `IMAGE`:

- `display_object_id` points to the gallery/display object.
- `zoom_object_id` may point to a higher-resolution image.
- `primary=true` is allowed.
- only one media row per product may be primary.

For `VIDEO`:

- `display_object_id` points to the video object.
- `zoom_object_id` must be null.
- video may be part of ordered product media.
- do not make video the product primary image unless the existing product UX explicitly requires it.

Do not store base64 media in JSON/API records.

---

# Localized media text

Product media should support VI/EN alt text.

Recommended translation identity:

```text
media_id
locale
alt_text
```

Locales:

```text
vi
en
```

Rules:

- use the same locale conventions as Task 007/008,
- alt text is bounded plain text,
- trim surrounding whitespace,
- reject control characters,
- reject HTML/script markup,
- do not use filename as automatic customer alt text,
- missing alt text may be represented safely, but the primary customer image should have meaningful alt text before publication where practical,
- frontend uses the requested locale only; do not duplicate one business media row per language.

---

# Stored object metadata

Introduce a storage-object metadata concept.

Recommended logical fields:

```text
id
object_key
purpose
state
content_type
size_bytes
checksum_sha256
width_px nullable
height_px nullable
duration_ms nullable
visibility
created_by
created_at
finalized_at nullable
expires_at nullable
```

Recommended object purposes:

```text
PRODUCT_IMAGE
PRODUCT_ZOOM
PRODUCT_VIDEO
CERTIFICATE_IMAGE
CERTIFICATE_PDF
```

Recommended states:

```text
PENDING
READY
ABORTED
```

Recommended visibility semantics:

```text
PRIVATE
PUBLIC
```

Important:

- `PENDING` objects are always private.
- storage/object visibility is not itself authorization.
- customer access must still verify that the object is attached to an appropriate published product/certificate.
- public product media may remain physically private at the storage layer and be delivered through a controlled backend/CDN origin.
- `object_key` is internal metadata and must not be exposed as the customer contract.

---

# Object storage abstraction

Create an application/domain port for binary storage.

The exact interface may differ, but it must support the logical operations required by the upload flow:

```text
authorize/create upload target
store or accept local upload
inspect object
open/read object when authorized
delete/abort staged object
```

The core catalog/media service must not depend directly on local filesystem APIs or a future S3 SDK.

Production architecture remains:

```text
S3-compatible object storage
        +
CDN/origin access control
```

Task 009 must implement a **local-development adapter** suitable for deterministic integration/E2E tests.

The local adapter must:

- store files outside production Flyway/database data,
- use server-generated object paths,
- reject traversal,
- never write under source/resource directories,
- never commit uploaded files,
- support cleanup of test/dev objects,
- expose no local filesystem path in public API responses.

A configurable local root such as:

```text
LDYN_MEDIA_STORAGE_ROOT
```

is acceptable.

If a repository-local directory is used for developer convenience, it must be explicitly gitignored.

The local adapter must be enabled only by explicit local/test configuration. Production must not silently fall back to local disk.

A production S3-compatible adapter may be implemented if the project already has justified infrastructure/dependencies, but inventing credentials or requiring live cloud access is not allowed.

---

# Upload model

Use a staged upload flow.

Preferred logical flow:

```text
1. ADMIN requests upload authorization
2. backend validates product/certificate ownership + intended purpose/type/size
3. backend generates random object key and short-lived upload intent
4. binary is uploaded to the configured storage adapter
5. ADMIN requests finalize
6. backend inspects the stored object
7. backend validates actual type/size/checksum/metadata
8. backend atomically creates/updates the media/certificate association
9. object becomes READY
10. only finalized authorized assets may become publicly reachable
```

The exact HTTP contract may adapt to the existing codebase, but upload and finalize must remain separate logical phases.

Do not treat a client-supplied `Content-Type`, filename, size, checksum, dimensions, or duration as authoritative.

---

# Local upload transport

For local development, it is acceptable for upload authorization to return a local backend upload target.

Example:

```text
POST /api/v1/admin/products/{productId}/media/uploads
    -> uploadId + upload target

PUT /api/v1/admin/uploads/{uploadId}/content
    -> local/test binary transport only

POST /api/v1/admin/products/{productId}/media/uploads/{uploadId}/finalize
    -> finalized media record
```

The exact route naming may differ if a cleaner existing convention exists.

Rules:

- local binary upload endpoint must be conditionally enabled for local/test configuration only,
- it must still require the upload intent and correct ADMIN identity/authorization,
- state-changing app endpoints keep the existing CSRF strategy,
- upload intent must expire,
- an upload intent must be bound to its product/certificate/purpose,
- one upload intent cannot be replayed to attach the same object to another product,
- finalization must be idempotent or return a stable conflict; it must never duplicate the association silently.

Future S3-compatible implementations may replace the local upload target with a short-lived presigned target without changing core domain rules.

---

# File type policy

Use an explicit allowlist.

At minimum support safe practical formats required by the storefront.

Recommended minimum:

```text
Product/certificate images:
- image/jpeg
- image/png
- image/webp if actual-content validation is implemented safely

Product video:
- video/mp4
- optionally video/webm if safely validated

Certificate document:
- application/pdf
```

Do **not** accept:

```text
text/html
application/javascript
image/svg+xml
arbitrary XML
executables
archives
unknown binary types
```

Do not add a format unless actual-content validation is available.

Extension and `Content-Type` header alone are not sufficient.

Validate actual file signatures/container structure at minimum.

If a library is introduced for content detection, justify it and keep dependency scope minimal.

---

# File size and count limits

All upload limits must be bounded and configurable.

Choose conservative defaults appropriate for local development and product media.

Suggested defaults, unless current project configuration establishes different values:

```text
display/certificate image: 15 MiB
zoom image:                30 MiB
certificate PDF:           25 MiB
video:                    100 MiB
```

Also bound:

- maximum media items per product,
- maximum certificate attachments,
- maximum alt-text length,
- maximum certificate snapshot size,
- maximum upload-intent lifetime.

Do not permit unbounded uploads.

Tests must cover values just below, at, and above configured limits.

---

# File security

Task 009 is a security-sensitive upload task.

Required controls:

- allowlist MIME/type,
- inspect actual bytes/signature,
- validate actual stored size,
- randomize object keys,
- never trust client path/filename,
- prevent `..`, absolute-path and separator traversal,
- do not execute uploaded content,
- do not unpack archives,
- no user-controlled filesystem path,
- no public access before finalize,
- no secret values in object keys,
- no binary/body logging,
- no signed upload URL/token logging,
- sanitize download/display filename if one is retained,
- enforce `X-Content-Type-Options: nosniff`,
- use safe `Content-Disposition`,
- keep HTML/SVG/script-capable uploads disallowed.

Certificate PDFs should default to safe download behavior rather than being treated as trusted same-origin HTML-like content.

Malware scanning, image transcoding and derivative generation may be added behind a processing abstraction if simple and testable, but are not mandatory unless already required by the repository.

Do not fake a malware scan result.

---

# Image and video metadata

When safely available, store:

```text
width_px
height_px
duration_ms
size_bytes
checksum_sha256
content_type
```

Rules:

- positive dimensions only,
- positive duration when present,
- metadata is derived/verified server-side where possible,
- client-provided metadata may be advisory only,
- checksum uses SHA-256,
- checksum does not replace authorization,
- do not expose local storage path.

Do not add heavyweight media-processing infrastructure only to extract optional metadata.

Thumbnail/WebP/AVIF derivative generation remains optional unless implemented cleanly without expanding scope.

---

# Product media ordering

Product media must have deterministic order.

Recommended rules:

- `sort_order >= 0`,
- unique `(product_id, sort_order)` or an equivalent transactionally safe ordering rule,
- one primary image per product,
- primary media must refer to an image,
- reordering must not leave duplicate positions,
- multiple gallery images are supported,
- public API returns media in stable order with a deterministic tie-breaker.

ADMIN must be able to:

- list media,
- attach/finalize media,
- update localized alt text,
- set/change primary image,
- reorder media,
- remove an attachment from a DRAFT product.

Do not physically delete an object before DB state makes it safe to do so.

If physical cleanup cannot be transactional with PostgreSQL, document the orphan-cleanup strategy and fail safely.

---

# Certificate model

Support multiple certificates per product unless the current merged domain contract explicitly requires only one.

Recommended logical certificate fields:

```text
id
product_id
laboratory
report_number
issue_date nullable
verification_url nullable
verification_reference nullable
reported_snapshot
publicly_visible
created_at
updated_at
```

Certificate attachments are stored as storage objects and linked separately.

Recommended attachment purposes:

```text
CERTIFICATE_IMAGE
CERTIFICATE_PDF
```

Rules:

- certificate metadata belongs to the product,
- certificate files remain separate from product gallery media,
- certificate may have multiple images and at most the bounded number of documents allowed by configuration,
- report number is bounded plain text,
- laboratory is bounded plain text,
- issue date is optional,
- verification URL is optional,
- verification URL must use a reviewed safe URL scheme; prefer HTTPS for real external laboratory links,
- server does not fetch arbitrary verification URLs in this task,
- therefore the verification URL is display/navigation metadata, not an SSRF fetch target.

Do not infer laboratory verification from the existence of a URL.

---

# Certificate-reported snapshot

Task 008 data represents LDYN product gemology.

Task 009 certificate-reported facts must remain distinguishable from Task 008 commercial/product data.

Support a bounded structured certificate snapshot.

Recommended concept:

```json
{
  "species": "jadeite",
  "variety": null,
  "color": "green",
  "transparency": "TRANSLUCENT",
  "shape": "bangle",
  "treatment": null,
  "jadeTreatmentClassification": "A",
  "weightCt": null,
  "dimensions": {
    "lengthMm": null,
    "widthMm": null,
    "depthMm": null
  },
  "additionalAttributes": {}
}
```

The exact schema must align with the current Task 008 terminology where sensible.

Rules:

- the snapshot is certificate/lab-reported data, not the primary searchable product profile,
- Task 010 search/filter must continue using normalized product gemology unless explicitly changed later,
- snapshot payload is bounded,
- reject unsupported executable/HTML content,
- limit nesting/depth/number of keys,
- common fields should follow a stable schema,
- lab-specific fields may be retained in a bounded `additionalAttributes` object,
- do not copy snapshot values automatically into Task 008 gemology,
- do not copy Task 008 values automatically into a certificate and call them lab-reported,
- no silent scientific inference.

Using JSONB for this certificate snapshot is acceptable because it is a bounded report representation, not the primary searchable product model.

---

# Certificate trust and verification wording

Showing an uploaded laboratory certificate does not prove LDYN independently verified every claim.

Public API/UI must clearly distinguish:

```text
LDYN product information
Task 008 gemology entered by LDYN
Laboratory/certificate-reported information
Verification link/reference when supplied
```

Do not display:

```text
Verified
Authentic
Certified by LDYN
Lab verified
```

unless an explicit future verification process actually establishes that state.

If a `verificationStatus` field is introduced in Task 009, it must have precise semantics and must default to a non-verified state.

Do not create a misleading boolean such as `verified=true` merely because a file was uploaded.

---

# Database migration

Create the next immutable Flyway migration.

Task 007 owns:

```text
V4__catalog_foundation.sql
```

Task 008 owns:

```text
V5__gemology_product_model.sql
```

Therefore Task 009 will normally add:

```text
V6__media_certificate.sql
```

unless another migration has already been merged before implementation.

Always inspect the actual migration sequence before naming it.

Do not modify V1–V5.

Recommended logical tables:

```text
stored_objects
product_media
product_media_translations
product_certificates
certificate_attachments
```

If staged upload intents need persistence, add a clear table such as:

```text
upload_intents
```

or model equivalent state safely inside `stored_objects`.

Do not create unnecessary duplicate tables if one clear model handles the lifecycle.

At minimum enforce database-level integrity for:

- valid product foreign keys,
- valid certificate foreign keys,
- unique object keys,
- supported object purposes,
- supported object states,
- positive object sizes,
- valid checksum shape,
- positive width/height/duration when present,
- non-negative media sort order,
- one primary image per product,
- supported locales,
- unique media translation `(media_id, locale)`,
- bounded certificate strings,
- required timestamps,
- certificate snapshot object structure where feasible,
- upload intent expiry/state constraints where applicable.

Use FK delete behavior consistent with current Task 007/008 ownership semantics. Do not invent destructive cascading without review.

PostgreSQL remains authoritative.

Keep:

```text
spring.jpa.hibernate.ddl-auto=validate
```

Do not use Hibernate auto-update.

---

# Indexing

Add only indexes justified by real access patterns.

Likely useful:

```text
stored_objects.object_key
stored_objects.state
stored_objects.expires_at
product_media.product_id + sort_order
product_media.product_id + primary
product_certificates.product_id
certificate_attachments.certificate_id + sort_order
```

Use a PostgreSQL partial unique index or an equivalent safe constraint to guarantee at most one primary image per product if appropriate.

Do not index every metadata field or JSON key.

---

# Domain/application behavior

Validation belongs in domain/application logic, not only controller code.

Required behaviors include:

- product must exist,
- media/certificate mutation follows existing product lifecycle rules,
- uploaded object purpose must match the target association,
- staged upload cannot be finalized for another product/certificate,
- object must be READY before public association,
- actual file validation must pass before finalize,
- primary media must be an image,
- primary uniqueness enforced transactionally,
- media order is deterministic,
- localized alt text validation,
- certificate metadata validation,
- certificate snapshot validation,
- private certificate files never leak through public DTOs,
- public media access respects product PUBLISHED status,
- archiving a product removes guest access to its media/certificates even if a previous asset URL is known.

Do not expose persistence entities directly through HTTP.

Use explicit DTOs.

---

# ADMIN API — product media

All ADMIN mutation endpoints reuse Task 006 persistent session/RBAC/CSRF behavior.

A recommended contract is:

```text
GET    /api/v1/admin/products/{productId}/media
POST   /api/v1/admin/products/{productId}/media/uploads
POST   /api/v1/admin/products/{productId}/media/uploads/{uploadId}/finalize
PUT    /api/v1/admin/products/{productId}/media/{mediaId}
DELETE /api/v1/admin/products/{productId}/media/{mediaId}
```

The update endpoint may support:

```text
primary
sortOrder
translations[vi/en].altText
```

If zoom upload requires a separate intent, bind it explicitly to the owning image/media operation.

The exact endpoint layout may differ if the existing codebase has a cleaner convention, but the contract must remain explicit and documented.

Rules:

- guest -> 401,
- USER -> 403,
- ADMIN -> allowed,
- state-changing requests require current CSRF behavior,
- product mutation remains DRAFT-only if that is the current catalog rule,
- product/media IDs are validated server-side,
- object ownership is checked server-side,
- upload intent expiry is enforced,
- stable `ApiError` returned for failure.

---

# ADMIN API — certificates

Recommended contract:

```text
GET    /api/v1/admin/products/{productId}/certificates
POST   /api/v1/admin/products/{productId}/certificates
GET    /api/v1/admin/products/{productId}/certificates/{certificateId}
PUT    /api/v1/admin/products/{productId}/certificates/{certificateId}
DELETE /api/v1/admin/products/{productId}/certificates/{certificateId}
```

Certificate attachment upload:

```text
POST /api/v1/admin/products/{productId}/certificates/{certificateId}/uploads
POST /api/v1/admin/products/{productId}/certificates/{certificateId}/uploads/{uploadId}/finalize
```

A local/test binary transport endpoint may be shared with product media upload intents.

Certificate mutation must follow the same DRAFT-only product rule unless current merged code establishes another reviewed lifecycle.

ADMIN must be able to:

- create/edit certificate metadata,
- attach certificate image(s),
- attach PDF where available,
- order certificate images,
- mark intended customer-visible attachments/metadata explicitly,
- update reported snapshot,
- remove a DRAFT certificate/attachment safely.

Do not build a second auth mechanism.

---

# Public API

Preserve:

```text
GET /api/v1/products
GET /api/v1/products/{slug}
```

Public product list should expose enough primary-media information for product cards without creating N+1 queries.

Recommended list addition:

```json
{
  "id": "...",
  "slug": "jadeite-bangle-001",
  "name": "Vòng phỉ thúy",
  "price": {
    "amount": 28000000,
    "currency": "VND"
  },
  "primaryMedia": {
    "id": "...",
    "type": "IMAGE",
    "url": "/api/v1/assets/...",
    "altText": "..."
  }
}
```

`primaryMedia` may be null.

Public product detail should extend the existing Task 007/008 response with ordered media and customer-visible certificates.

Example shape:

```json
{
  "slug": "jadeite-bangle-001",
  "name": "Vòng phỉ thúy",
  "price": {
    "amount": 28000000,
    "currency": "VND"
  },
  "gemology": {},
  "jewelry": {},
  "media": [
    {
      "id": "...",
      "type": "IMAGE",
      "primary": true,
      "sortOrder": 0,
      "url": "/api/v1/assets/...",
      "zoomUrl": "/api/v1/assets/...",
      "altText": "Vòng phỉ thúy xanh"
    }
  ],
  "certificates": [
    {
      "id": "...",
      "laboratory": "Example Lab",
      "reportNumber": "RPT-001",
      "issueDate": "2026-09-01",
      "verificationUrl": "https://example-lab.test/verify/RPT-001",
      "reportedSnapshot": {},
      "attachments": [
        {
          "type": "IMAGE",
          "url": "/api/v1/assets/..."
        },
        {
          "type": "PDF",
          "url": "/api/v1/assets/..."
        }
      ]
    }
  ]
}
```

The exact JSON must follow current naming/DTO conventions.

Public rules:

- only PUBLISHED products are publicly readable,
- archived/draft product media is not publicly retrievable,
- only finalized READY assets may be returned,
- only customer-visible certificate data/attachments are returned,
- object keys/local paths are never returned,
- upload state, checksum, internal IDs not needed by the customer, createdBy and storage internals are omitted,
- certificate trust wording remains accurate,
- product list does not return the entire gallery/certificate payload.

---

# Public binary/content access

Provide a stable customer-safe way to retrieve finalized assets.

A logical route such as:

```text
GET /api/v1/assets/{assetId}
```

is acceptable for local development.

Production may later map logical asset URLs to CDN/origin delivery without changing product contracts.

The access layer must verify:

- asset exists,
- state is READY,
- asset is associated with a PUBLISHED product,
- the association is customer-visible,
- certificate attachment visibility allows guest access.

An asset URL learned while a product was published must not remain publicly usable after the product is archived if current business rules require published-only visibility.

Response requirements:

- correct trusted `Content-Type`,
- `X-Content-Type-Options: nosniff`,
- safe cache policy,
- safe `Content-Disposition`,
- bounded streaming,
- no filesystem path/object key leakage.

Do not read an entire large video/PDF into heap if streaming is available.

Range requests for video are useful but not mandatory unless required by the chosen frontend/video approach; document N/A if deferred.

---

# Authorization matrix

Task 006/007/008 security remains authoritative.

Required behavior:

```text
Guest
├── published product media                 -> allowed
├── public certificate metadata/files       -> allowed
├── staged/private/draft assets             -> denied/not found
└── admin media/certificate APIs            -> 401

USER
├── published public media/certificates     -> allowed
└── admin media/certificate APIs            -> 403

ADMIN
├── public reads                            -> allowed
├── media/certificate reads                 -> allowed
└── DRAFT media/certificate mutation        -> allowed
```

Rules:

- reuse current persistent session authentication,
- reuse current ADMIN role loading,
- preserve default-deny behavior,
- CSRF remains enabled for state changes,
- preserve current CORS policy,
- do not trust frontend hiding,
- do not use object ID/key secrecy as authorization,
- no public upload endpoints.

---

# Error contract

Reuse existing LDYN `ApiError`.

Suggested stable codes only where needed:

```text
MEDIA_VALIDATION_FAILED
UNSUPPORTED_MEDIA_TYPE
MEDIA_TOO_LARGE
UPLOAD_NOT_FOUND
UPLOAD_EXPIRED
UPLOAD_NOT_READY
UPLOAD_CONFLICT
MEDIA_NOT_FOUND
CERTIFICATE_NOT_FOUND
CERTIFICATE_VALIDATION_FAILED
ASSET_NOT_FOUND
```

Reuse existing codes where already appropriate:

```text
PRODUCT_NOT_FOUND
INVALID_PRODUCT_STATE
AUTHENTICATION_REQUIRED
ACCESS_DENIED
BAD_REQUEST
```

Do not create duplicate synonyms for existing stable codes.

Do not leak:

- filesystem paths,
- storage object keys,
- SQL,
- class names,
- stack traces,
- constraint names,
- upload authorization secrets.

---

# Customer frontend

Extend the current storefront without doing the future full UI/UX overhaul.

## `/products`

Add optional primary product image:

- use real backend media,
- lazy-load below-the-fold images,
- preserve current pagination,
- preserve VI/EN product content,
- localized alt text,
- stable card layout when image is missing,
- do not use fake production images.

## `/products/:slug`

Add a practical media gallery:

- primary/main image,
- ordered thumbnails,
- optional zoom/high-resolution source,
- video item when present,
- keyboard-accessible controls,
- visible focus states,
- correct alt text,
- responsive behavior,
- loading/error behavior consistent with current app.

Add certificate section:

```text
Certificate / Chứng thư
├── Laboratory
├── Report number
├── Issue date when present
├── Verification link/reference when present
├── certificate image(s)
├── PDF download when present
└── certificate-reported facts
```

Clearly separate:

```text
Product information
Gemology entered in LDYN
Laboratory/certificate-reported information
```

Do not label uploaded documents as independently verified unless that state truly exists.

Use React escaping. Do not render raw HTML from metadata/snapshot.

PDF/customer file links must use safe asset endpoints.

---

# Admin frontend scope

A full production media/certificate dashboard is **not required**.

Task 024 remains responsible for production-grade admin catalog operations.

Task 009 may add only a minimal ADMIN UI if required by the established E2E strategy.

Backend ADMIN APIs remain authoritative.

Do not redesign the whole admin shell.

---

# Performance requirements

Avoid obvious media/catalog performance issues.

Required considerations:

- public product list must not run one media query per product,
- primary media for a product page must be resolved with a join/batch query,
- product detail may use a small fixed number of bounded queries,
- binary content is streamed rather than loaded fully into memory where practical,
- uploads are size-bounded before and during streaming,
- database does not contain binary blobs,
- product media ordering query is indexed,
- no unbounded certificate/media list.

Do not claim CDN performance before CDN deployment exists.

---

# Concurrency and consistency

Handle concurrent media operations safely.

At minimum:

- concurrent attempts to set two primary images must not leave two primaries,
- concurrent reorder/update must not violate unique ordering,
- finalize must not create duplicate associations,
- object purpose/product/certificate binding cannot change after authorization,
- product publish and media/certificate mutation should serialize consistently with existing product locking where needed,
- failed DB finalization must not make a staged object publicly reachable.

Storage and PostgreSQL cannot share one ACID transaction.

Therefore document compensating behavior:

- failed finalization may leave a private orphan object,
- orphan objects are not public,
- stale/private orphan cleanup is safe and bounded,
- do not delete a valid public object merely because a later unrelated DB operation fails.

---

# Local development data

Temporary local demo products/media are not authoritative project data.

Task 009 must not depend on the manually seeded three demo products.

Automated tests create deterministic fixtures.

Do not add product images/certificates to production Flyway migrations.

Do not commit large real product media merely to make the UI look populated.

Small intentional test fixtures are allowed only when required for actual-content validation and must be minimal, clearly named and reviewed.

---

# Testing — mandatory four levels

All four levels must run unless genuinely N/A with a written technical reason.

## Level 1 — Unit

Cover at minimum:

- media type allowlist,
- actual-content signature/type validation logic,
- size limits,
- object-key generation rules,
- filename/path rejection,
- upload expiry/state transitions,
- purpose binding,
- checksum validation,
- dimension/duration validation if implemented,
- primary-image rules,
- media ordering rules,
- alt-text normalization/validation,
- certificate metadata validation,
- verification URL validation,
- reported snapshot validation/bounds,
- safe DTO mapping.

## Level 2 — Integration

Use real PostgreSQL/Testcontainers according to the current strategy.

Cover at minimum:

- V6 migration applies from empty schema,
- upgrade path from current V5 schema,
- V1–V5 remain immutable,
- stored-object metadata persistence,
- upload intent persistence if applicable,
- product-media relationships,
- primary uniqueness constraint,
- media ordering constraint,
- translation constraints,
- certificate persistence,
- attachment persistence,
- local object-storage adapter write/read/inspect/delete,
- actual bytes -> checksum/size/type validation,
- finalize transaction,
- failed finalize does not expose asset,
- stale upload cleanup behavior if implemented,
- DRAFT mutation lifecycle,
- publish/archive public visibility,
- JPA/JDBC schema validation,
- no binary column/blob introduced.

Do not require a developer's manually seeded database.

## Level 3 — API / Contract

Cover at minimum:

### Authorization

- Guest ADMIN endpoint -> 401
- USER ADMIN endpoint -> 403
- ADMIN valid session -> allowed
- missing/invalid CSRF on mutation -> 403
- untrusted origin behavior unchanged

### Upload

- create upload authorization,
- unsupported type rejected,
- oversized requested upload rejected,
- expired upload rejected,
- upload bound to wrong product rejected,
- wrong purpose rejected,
- actual type mismatch rejected,
- actual size mismatch rejected,
- path traversal filename cannot affect storage path,
- finalize valid object,
- duplicate/replayed finalize safe,
- staged object not guest-readable.

### Product media

- multiple ordered assets,
- set/change one primary image,
- two primary images impossible,
- reorder stable,
- localized alt text,
- DRAFT-only mutation,
- public published list primary media,
- public product detail full ordered media,
- archive removes public access.

### Certificates

- create/update certificate metadata,
- upload image/PDF,
- private attachment omitted from guest response,
- public attachment exposed only for PUBLISHED product,
- snapshot returned as certificate-reported facts,
- verification link metadata does not imply verified state,
- safe errors.

### Asset delivery

- correct content type,
- `nosniff`,
- safe content disposition,
- draft/private asset unavailable,
- unknown asset -> stable 404,
- no object key/path leak.

## Level 4 — E2E / System

Create an independent deterministic browser/system flow.

Recommended flow:

```text
1. authenticate ADMIN using existing Task 005/006 flow
2. create DRAFT product through current ADMIN catalog API
3. optionally set Task 008 gemology needed for realistic detail
4. create product image upload intent
5. upload a small valid image
6. finalize it
7. attach VI/EN alt text and set primary
8. attach second gallery/zoom asset
9. create certificate metadata
10. upload certificate image and/or PDF
11. mark intended customer-visible certificate content explicitly
12. publish product
13. guest opens /products
14. guest sees primary image
15. guest opens /products/:slug
16. guest sees ordered gallery
17. guest sees Task 008 gemology unchanged
18. guest sees certificate metadata/document link
19. switch VI/EN and verify localized alt/customer labels
20. verify desktop and mobile layouts
21. archive product through existing lifecycle
22. verify product and asset URLs are no longer publicly available
```

No production credentials or real customer data.

---

# Regression and quality gates

After Task 009 implementation run the current repository verification commands.

At minimum:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
```

Run existing browser regressions applicable to the current repository, including current auth/admin/catalog/gemology flows.

Expected current examples:

```bash
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-e2e.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-catalog-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-gemology-browser.sh
```

Add a focused Task 009 gate such as:

```bash
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-media-browser.sh
```

if that matches existing naming conventions.

Also run:

```bash
git diff --check
```

and repository-specific dependency/security checks currently used by the project.

CI may remain N/A only if the repository still has no executable CI workflow and Task 028 still owns CI/CD. Report N/A accurately; do not report missing CI as PASS.

---

# Security review checklist

Before commit/PR, explicitly review:

- no storage credentials committed,
- no `.env` committed,
- no binary request-body logging,
- no upload token/presigned URL logging,
- no raw object key exposed publicly,
- no local filesystem path exposed,
- no filename traversal,
- no SVG/HTML/script upload,
- content type verified from bytes,
- size bounded during streaming,
- CSRF preserved,
- RBAC preserved,
- CORS preserved,
- product lifecycle preserved,
- staged objects private,
- archived/draft object access denied,
- certificate trust wording accurate,
- no SSRF fetch from verification URL,
- no accidental committed demo/generated media,
- no debug bypass,
- no disabled tests.

---

# Documentation updates

Update or add documentation for:

```text
backend media/certificate architecture
storage configuration
local storage root/config
upload flow
supported file types
size limits
public/private rules
certificate trust semantics
API contracts
migration
test commands
known limitations
```

A file such as:

```text
backend/MEDIA_CERTIFICATE.md
```

is appropriate if it matches current repository documentation style.

Update frontend README/docs only where runtime/config behavior changed.

---

# Rollback and compatibility

Task 009 migration is additive.

Rollback principles:

- never edit/drop V6 after it has been applied,
- never use `flyway clean`,
- old application versions should continue to ignore new media/certificate tables where compatible,
- rollback of application code does not require deleting stored objects,
- orphan/private objects remain non-public,
- cleanup can occur through a reviewed maintenance path,
- schema fixes after merge use a new forward migration,
- do not delete customer media automatically during emergency rollback.

Prefer additive nullable response fields so current frontend consumers remain compatible during rolling deployment.

---

# Out of scope

Do **not** implement:

- Task 010 advanced search/filter/sort,
- inventory/reservation,
- cart/wishlist/compare,
- checkout/payment/order/shipping,
- recommendation engine,
- RAG/AI,
- full production admin catalog dashboard,
- customer reviews/Q&A,
- notification delivery,
- CDN deployment configuration,
- production S3 credentials,
- speculative image-recognition AI,
- automatic certificate authenticity verification,
- OCR/extraction from certificate documents,
- automatic copying of certificate values into Task 008 gemology,
- video transcoding pipeline unless already justified and small,
- full malware-processing infrastructure unless an existing platform is available,
- future tasks early.

Stop before Task 010.

---

# Acceptance criteria

Task 009 is accepted only when all of the following are true:

## Storage

- [ ] Binary media/PDF is not stored in PostgreSQL.
- [ ] Storage is accessed through an abstraction.
- [ ] Safe local-development implementation exists.
- [ ] Production does not silently fall back to local disk.
- [ ] Object keys are server-generated and unpredictable.
- [ ] Staged objects are private.

## Product media

- [ ] Multiple ordered assets supported.
- [ ] One primary image enforced.
- [ ] Optional zoom source supported.
- [ ] Video storage/metadata contract supported.
- [ ] VI/EN alt text supported.
- [ ] Public product list can expose primary image without N+1.
- [ ] Public product detail exposes ordered finalized media.
- [ ] Draft/archived media is not guest-readable.

## Certificates

- [ ] Laboratory metadata supported.
- [ ] Report number supported.
- [ ] Optional issue date supported.
- [ ] Verification URL/reference metadata supported.
- [ ] Certificate image(s) supported.
- [ ] Certificate PDF supported.
- [ ] Reported snapshot is stored distinctly from Task 008 product gemology.
- [ ] Public/private certificate visibility is explicit.
- [ ] UI/API does not make false verification claims.

## Upload security

- [ ] ADMIN-only upload authorization/finalize.
- [ ] Existing session/RBAC reused.
- [ ] CSRF preserved.
- [ ] File type allowlist enforced.
- [ ] Actual content inspected.
- [ ] Size limits enforced.
- [ ] Path traversal impossible.
- [ ] Upload intent expiry enforced.
- [ ] Finalize verifies stored object.
- [ ] Replay/duplicate finalize handled safely.
- [ ] Public access before finalize impossible.

## Frontend

- [ ] `/products` displays primary media when present.
- [ ] `/products/:slug` displays gallery/media.
- [ ] Zoom source works when present.
- [ ] Video item is handled safely when present.
- [ ] Certificate metadata/files are customer-visible when configured.
- [ ] VI/EN labels/alt text work.
- [ ] Missing media has a safe fallback.
- [ ] Existing Task 008 gemology display still works.
- [ ] Responsive/accessibility basics pass.

## Testing

- [ ] Level 1 Unit PASS.
- [ ] Level 2 Integration PASS.
- [ ] Level 3 API/Contract PASS.
- [ ] Level 4 E2E/System PASS.
- [ ] Backend clean verify PASS.
- [ ] Frontend typecheck/lint/tests/build PASS.
- [ ] Existing auth/admin/catalog/gemology regressions PASS.
- [ ] Migration verification PASS.
- [ ] Security/upload review PASS.
- [ ] `git diff --check` PASS.

## Git/merge

- [ ] Official remote verified.
- [ ] Work performed on `feature/media-certificate`.
- [ ] No direct `main` edits.
- [ ] V1–V5 unchanged.
- [ ] Diff reviewed.
- [ ] Tested changes committed.
- [ ] Branch pushed to official GitHub.
- [ ] Remote branch SHA verified.
- [ ] PR created to `main`.
- [ ] Required checks/review passed.
- [ ] PR merged through policy.
- [ ] Remote `main` verified after merge.
- [ ] Task 010 not started.

---

# Mandatory workflow

## 1. Preflight

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
git log -1 --oneline
```

Requirements:

```text
origin = https://github.com/TTD12Super/ldyn-ecommerce.git
working tree clean
main synchronized
Task 008 merged
```

Verify Java:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

Inspect current migration sequence before creating V6.

If preflight fails, stop and report.

## 2. Baseline before coding

Run current baseline appropriate to the merged repository.

At minimum:

```bash
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
```

Run current critical browser regressions where available.

Record baseline result before implementation.

## 3. Create branch

```bash
git checkout -b feature/media-certificate
```

Never implement Task 009 directly on `main`.

## 4. Implement only Task 009

Do not implement future tasks.

Add tests while implementing.

Do not modify old migrations.

## 5. Run all four test levels

Record:

```text
Unit:
Integration:
API/Contract:
E2E/System:
```

All must PASS unless a genuinely valid N/A is documented.

## 6. Regression/security/migration/build

Run:

- backend clean verify,
- frontend verification,
- repository verification,
- current browser regressions,
- Task 009 browser gate,
- Flyway migration tests,
- security/upload review,
- dependency checks currently used by the project.

Fix failures before continuing.

## 7. Diff review

Run:

```bash
git status
git diff --stat
git diff
git diff --check
```

Verify:

- no secrets,
- no generated local uploads,
- no old migration changed,
- no build artifacts,
- no accidental large binaries,
- no unrelated files,
- no debug bypass,
- no disabled security,
- no future-task implementation.

## 8. Commit

Suggested conventional commit:

```bash
git add .
git commit -m "feat(media): add product media and certificates"
```

Commit only tested changes.

## 9. Push

```bash
git push -u origin feature/media-certificate
```

Verify the remote branch and SHA.

A local-only completed implementation is not Done.

## 10. Pull Request

Create PR:

```text
feature/media-certificate -> main
```

PR description must include:

- Summary
- Linked Task 009
- Architecture/storage design
- Migration
- API contract
- File/upload security
- Public/private asset rules
- Certificate trust semantics
- Test Level 1
- Test Level 2
- Test Level 3
- Test Level 4
- Regression/build
- UI screenshots
- Rollback/compatibility
- Known limitations

## 11. Merge gate

Merge only when:

- acceptance criteria pass,
- tests pass,
- required checks pass,
- review has no blocker,
- migration is safe,
- security review is clean.

Do not bypass branch protection.

## 12. Synchronize and verify

After merge:

```bash
git checkout main
git pull --ff-only origin main
git branch --show-current
git log -1 --oneline
git status
```

Verify the merged commit exists on remote `main`.

Stop before Task 010.

---

# Definition of Done

Task 009 is Done only when:

```text
Scope                  PASS
Storage abstraction    PASS
Local storage          PASS
Media schema           PASS
Certificate schema     PASS
Upload security        PASS
Public/private access  PASS
Frontend display       PASS
Unit                   PASS
Integration            PASS
API/Contract           PASS
E2E/System             PASS
Regression/build       PASS
Migration validation   PASS
Security review        PASS
Diff review            PASS
Commit                 PASS
Push                   PASS
PR                     PASS
Merge gate             PASS
Remote main verified   PASS
Task 010 not started   PASS
```

Anything less is not Done.

---

# Completion report

At the end, report exactly enough evidence to verify completion:

```text
Task:
Remote:
Branch:
Changed files:
Migration:
Storage implementation:
Supported media types:
Upload flow:
Public API changes:
Admin API changes:
Frontend changes:
Unit:
Integration:
API/Contract:
E2E/System:
Regression/build:
Security:
Known limitations:
Commit:
Push status:
Remote branch SHA:
PR:
Merge status:
Merge commit:
Remote main verification:
Next task:
```

Then stop.

Do not start Task 010 unless explicitly instructed.
