# 11 — Catalog and Gemology

## Goal
LDYN should model jewelry in a way that is useful to real buyers, not as a generic `name/price/image` CRUD demo.

## Product identity
- SKU
- slug
- status: draft/published/archived/sold as appropriate
- VI/EN content
- category/collection
- selling price
- inventory state
- featured/new flags

## Jewelry types
At minimum:
- BANGLE
- BEAD_BRACELET
- RING
- NECKLACE
- OTHER

## Searchable jewelry attributes
Depending on type:
- inner diameter,
- outer diameter,
- width,
- thickness,
- circumference,
- bead diameter,
- bead count,
- weight,
- adjustable,
- material/metal details.

## Gemological fields
Support common attributes seen in professional reports and useful commerce filtering:
- species,
- variety/trade designation when appropriate,
- color,
- color distribution/uniformity,
- transparency,
- shape/form,
- cut when relevant,
- weight,
- dimensions,
- origin when actually known/supported,
- treatment/enhancement,
- comments.

For Fei Cui/Jadeite-specific treatment, model values such as A/B/C/B+C when applicable to the report/business terminology, without assuming those values apply to every stone species.

## Laboratory-specific extensibility
A certificate may include attributes not shared by all labs or stones.
Store:
- normalized common fields for search,
- structured additional attributes for faithful report representation.

## Data integrity
Do not let admins type arbitrary inconsistent free text for every filterable field if a controlled value/reference model is appropriate.

## Certification display
Product pages should distinguish:
- LDYN-entered commercial description,
- certificate/lab-reported facts,
- optional educational explanation.

Do not present marketing claims as laboratory facts.

## Implemented Task 008 contract

See [the gemology implementation guide](../backend/GEMOLOGY.md) for the V5
schema, canonical units, controlled values, bounded numeric JSONB extensions,
ADMIN replacement API and customer-safe product-detail representation.
This implementation retains Task 007 DRAFT-only edits and published-only
visibility. Media/certificate verification and advanced filtering remain later tasks.
