# 20 — Content, SEO, i18n and Currency

## Knowledge center
Dedicated public area with content such as:
- Jadeite vs Nephrite
- Fei Cui treatment concepts
- Agate and other stones
- Ring/bangle sizing
- Reading a laboratory report
- Care guidance
- Buying guides

## Translations
Do not duplicate business rows per language.

Use translation tables/objects for:
- product name/description/SEO,
- categories,
- collections,
- articles.

## Frontend i18n
No hard-coded customer-facing text that blocks VI/EN switching.

## Currency
Canonical storage and settlement for current scope:
VND.

USD:
- display conversion,
- clearly approximate if rate is informational,
- exchange rate cached and timestamped.

Do not store two independent mutable "authoritative prices" for VND and USD.

## SEO
Public pages:
- stable slug,
- title/description,
- canonical URL,
- OpenGraph/social metadata,
- sitemap,
- robots rules,
- structured data where appropriate,
- image alt text.

## Rendering consideration
If SPA-only SEO becomes insufficient, evaluate pre-render/SSR strategy based on measured indexing/business needs rather than rewriting frontend prematurely.
