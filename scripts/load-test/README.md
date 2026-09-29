# LDYN load harness

This directory contains a reproducible [k6](https://k6.io/) scenario for the public browse/search/product paths and opt-in authenticated login/cart/checkout reads. It never creates a checkout, reserves inventory, creates a payment, or calls a payment webhook.

## Run

Install k6 on the load runner, then point it at a staging-like backend:

```bash
k6 run \
  -e BASE_URL=https://staging.example.com \
  -e PRODUCT_SLUG=jade-bangle \
  -e MAX_VUS=25 \
  -e STAGE_DURATION=1m \
  --summary-export=results/ldyn-$(date +%Y%m%d-%H%M%S).json \
  scripts/load-test/ldyn.js
```

Set `TEST_EMAIL`, `TEST_PASSWORD`, and optionally `CHECKOUT_ID` only with a disposable staging account and checkout. Without them the authenticated scenario is an intentional no-op. Keep payment and inventory mutations out of load tests.

The summary export is the evidence artifact. Record these values for each run: request rate, `http_req_duration` P50/P95/P99, `http_req_failed`, CPU/memory, DB pool saturation, cache hit/miss rate, and queue depth from the environment dashboards. A k6 run alone cannot measure infrastructure metrics.

The default thresholds are an initial guardrail (`p95 < 300ms`, errors `< 1%`), not a capacity claim. Do not claim support for 10,000 concurrent users until a staged run demonstrates the accepted profile with the infrastructure metrics above. Compare two exports before changing code and document any measured bottleneck and before/after result.

## Scenarios

| Scenario | Paths | Side effects |
| --- | --- | --- |
| `browse` | products, facets, product detail, categories | none |
| `authenticated` | CSRF, login, cart, optional checkout read | login session only; no checkout/payment mutation |

Unit and component tests are N/A for this data-only harness. Integration/API testing is supplied by the existing backend contract suite; the k6 run is the system-level capacity test.
