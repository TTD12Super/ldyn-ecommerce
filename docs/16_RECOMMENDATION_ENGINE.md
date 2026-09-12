# 16 — Rules-Based Recommendation Engine

## V1 goal
Personalize products without requiring an ML model or large historical dataset.

## Events
Track meaningful events, for example:
- PRODUCT_IMPRESSION
- PRODUCT_VIEW
- LONG_PRODUCT_VIEW
- IMAGE_ZOOM
- VIDEO_PLAY
- CERTIFICATE_VIEW
- SEARCH
- FILTER_APPLIED
- PRODUCT_COMPARE
- ADD_TO_WISHLIST
- ADD_TO_CART
- CHECKOUT_STARTED
- PURCHASED
- ARTICLE_VIEW

## Trust boundary
Client submits events, not scores.
Server owns event weights and preference computation.

## Preference dimensions
Examples:
- gemstone/species,
- jewelry type,
- color,
- size/inner diameter,
- bead diameter,
- treatment,
- certification preference,
- price band,
- collection.

## Weighting
Weights are configuration/versioned rules.

Illustrative ordering:
purchase > checkout > cart > wishlist > certificate view > sustained product view > simple view/impression.

Do not freeze business weights in frontend code.

## Recency
Older behavior decays.

Concept:
`effective = event_weight * recency_factor`

Exact decay function is configurable and tested.

## Recommendation score
Candidate score may combine:
- gemstone match,
- jewelry-type match,
- size match,
- color match,
- price fit,
- treatment/certificate fit,
- popularity,
- freshness,
- diversity/exploration.

Keep explainable diagnostics for admin/debugging.

## Diversity
Avoid a filter bubble.
Initial mixture guideline may resemble:
- personalized majority,
- popular/trending minority,
- exploration minority.

Exact percentages are product-tuned, not guaranteed constants.

## Availability
Never surface unavailable/sold product as a buyable personalized result.

## Anonymous session
Create a privacy-aware anonymous session identifier.
May maintain temporary preferences.
On login, merge only according to documented policy.

## Architecture
Behavior ingestion should not block page navigation:
React -> batch events -> API -> RabbitMQ -> preference worker -> DB/Redis.

## Cache
Cache recommendation snapshots per user/session with short TTL and invalidate/recompute on high-value events when useful.

## Future ML
Rules remain a signal after adding:
- content similarity,
- collaborative filtering,
- embeddings,
- learning-to-rank.

Do not prematurely build ML before data volume/quality exists.
