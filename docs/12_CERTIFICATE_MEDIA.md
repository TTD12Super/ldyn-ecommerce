# 12 — Certificates and Media

## Product media
Support:
- primary image,
- gallery images,
- high-resolution zoom source,
- video,
- sort/order,
- alt text VI/EN where appropriate.

## Certificate
Store:
- lab,
- report number,
- issue date if present,
- verification URL/data,
- certificate images,
- PDF if available,
- reported gemological snapshot.

## Object storage
Production binaries belong in S3-compatible object storage.
Database stores:
- object key,
- media type,
- size,
- dimensions/duration where useful,
- checksum,
- visibility/ownership metadata.

## Upload flow
Prefer direct-to-object-storage presigned upload for large media when implemented safely:
1. admin requests upload authorization,
2. backend validates intended type/size,
3. storage upload,
4. backend finalizes media record after validation.

## Processing
Optional worker can create:
- thumbnails,
- WebP/AVIF derivatives,
- metadata,
- virus/malware scan result,
- video preview.

## CDN
Public product images/videos are delivered through CDN.
Private/admin-only files must not accidentally inherit public cache rules.

## Certificate trust
Showing an uploaded certificate does not mean LDYN independently verified every claim unless a verification process/status explicitly records that.
