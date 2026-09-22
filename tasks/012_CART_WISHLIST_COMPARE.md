012 cart wishlist compare
· MD
# Task 012 — Cart, Wishlist and Compare
 
**Branch:** `feature/cart-wishlist-compare`  
**Repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependency:** Task 011 merged  
**Stop before:** Task 013
 
---
 
## 1. Read first
 
Use current session/repository context and read only what is needed.
 
Authoritative references:
 
- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/13_CART_CHECKOUT_INVENTORY.md`
- `docs/21_FRONTEND_UX.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`
Inspect actual merged Task 011 code before implementation:
 
- inventory availability/read model
- reservation lifecycle and boundaries
- public product projection
- authenticated customer/session model
- current product detail/list frontend
- current API/error conventions
- current Flyway migration sequence
- existing browser/integration test patterns
Do not guess existing contracts.
 
---
 
## 2. Goal
 
Implement customer shopping-intent features:
 
- persisted cart for authenticated customers
- persisted wishlist for authenticated customers
- product comparison experience
- server-authoritative price and availability revalidation
The client may express intent, but it must never become authoritative for price, product state, or inventory availability.
 
---
 
## 3. Core rules
 
### Cart
 
Cart stores customer intent only. It must **not** reserve inventory.
 
Task 011 inventory remains authoritative.
 
Required behavior:
 
- add product
- update quantity
- remove product
- read current cart
- clear cart where appropriate
- reject invalid quantities
- avoid duplicate rows for the same customer/product
- define idempotent/merge behavior for repeated add
For each cart response, server revalidates:
 
- product still exists
- product is publicly purchasable
- current canonical VND price
- current authoritative availability
Never trust client-supplied:
 
```text
price
subtotal
availability
product status
```
 
If a product becomes unavailable, the UI must clearly show that state and must not treat the item as purchasable.
 
### Quantity
 
Use Task 011 inventory semantics.
 
Do not create reservations when cart quantity changes. Cart does not secure stock.
 
---
 
## 4. Wishlist
 
Wishlist is persisted per authenticated customer.
 
Required:
 
- add product
- remove product
- list wishlist
- duplicate add is idempotent
- stable behavior when removing an absent item
Wishlist does not:
 
- reserve inventory
- lock price
- guarantee future availability
Unavailable or unpublished products must never become purchasable because they remain referenced by wishlist data.
 
---
 
## 5. Compare
 
Implement customer-facing comparison suitable for gemstones/jewelry.
 
Preferred design:
 
- compare may remain client-side unless persistence is justified by current architecture
- compare only public products
- maximum 4 products
- prevent duplicates
- add/remove/clear
Compare useful aligned attributes where available:
 
```text
product name
price
primary image
jewelry type
species
primary color
transparency
treatment
Jade treatment classification
origin
relevant normalized dimensions
weight
certificate presence/laboratory
current availability
```
 
Use only authoritative fields from Tasks 007–011.
 
Do not use certificate snapshot JSON as the normalized gemology source.
 
Do not invent ratings, popularity, stock claims, authenticity claims, or recommendation scores.
 
---
 
## 6. Suggested API contract
 
Adapt exact names to existing repository conventions.
 
### Cart
 
```http
GET    /api/v1/cart
POST   /api/v1/cart/items
PUT    /api/v1/cart/items/{productId}
DELETE /api/v1/cart/items/{productId}
DELETE /api/v1/cart
```
 
Example mutation body:
 
```json
{
  "quantity": 1
}
```
 
The client must not submit authoritative price.
 
Server response should contain current price, current availability, line total, cart total, and current product/media projection.
 
### Wishlist
 
```http
GET    /api/v1/wishlist
PUT    /api/v1/wishlist/items/{productId}
DELETE /api/v1/wishlist/items/{productId}
```
 
Prefer idempotent add/remove semantics where practical.
 
### Compare
 
A backend compare endpoint is optional if no persistence or server computation is needed.
 
Reuse current public product/detail endpoints when sufficient. Do not create unnecessary persistence only for compare.
 
---
 
## 7. Authentication and authorization
 
Cart and wishlist require authenticated customers.
 
Required:
 
- ownership derived from authenticated session/principal
- never accept arbitrary customer ID from client
- prevent IDOR between customers
- preserve current session authentication
- preserve CSRF rules for state-changing requests
- compare may remain anonymous if fully client-side
ADMIN must not implicitly operate on another customer's cart through customer endpoints.
 
---
 
## 8. Persistence
 
Inspect current migration sequence first and add the next immutable Flyway migration only.
 
Prefer minimal schema, for example:
 
```text
cart
- id
- customer_id UNIQUE
- created_at
- updated_at
 
cart_item
- cart_id
- product_id
- quantity
- created_at
- updated_at
- UNIQUE(cart_id, product_id)
```
 
Wishlist may use a simple customer/product association with a unique constraint.
 
Do not persist as authority:
 
- client price
- client subtotal
- fake availability
- reservation state owned by Task 011
Never edit applied migrations.
 
---
 
## 9. Transactions and concurrency
 
Mutations must be transactional.
 
Handle races such as:
 
```text
same user adds same product concurrently
same user updates/removes the same line concurrently
same user adds the same wishlist item concurrently
product availability changes during mutation
```
 
Use database constraints plus transaction-safe logic.
 
Avoid check-then-insert races without uniqueness protection.
 
Do not introduce inventory reservations/locks merely for cart or wishlist mutations.
 
---
 
## 10. Availability and stale data
 
Task 011 is authoritative.
 
Cart/wishlist/compare must use current product and inventory state when returning customer-facing data.
 
The UI must distinguish at least:
 
```text
available
unavailable/sold
unpublished/removed where appropriate
```
 
A cart item becoming unavailable must not silently appear valid.
 
A price change must be reflected from the server.
 
Cart does **not** guarantee price or stock until later checkout/reservation logic.
 
---
 
## 11. Money
 
Canonical currency remains VND.
 
Rules:
 
- server calculates current price and totals
- no float/double for authoritative money
- reuse current exact money type/contract
- frontend totals are display-only
- no live FX
- broader currency behavior remains Task 020
---
 
## 12. Backend requirements
 
Required:
 
- reuse current repository/service/controller/error patterns
- avoid N+1 product/media/gemology/inventory queries
- batch reads where practical
- bounded cart/wishlist size if justified
- stable response ordering
- sanitized errors
- request-ID behavior preserved
- security/default-deny preserved
Do not add heavy frameworks or query DSLs without clear need.
 
---
 
## 13. Frontend
 
### Cart
 
Implement:
 
- add to cart
- cart view/page/panel matching current UX conventions
- update quantity
- remove item
- current server price/total
- unavailable/stale state
- empty/loading/error states
### Wishlist
 
Implement:
 
- add/remove control
- persisted state after refresh/login
- wishlist view consistent with current architecture
- unavailable-product handling
### Compare
 
Implement:
 
- add/remove compare
- max 4 products
- aligned comparison table/cards
- responsive/mobile behavior
- missing values handled clearly
- duplicate prevention
Do not perform the full storefront redesign.
 
Do not implement checkout.
 
---
 
## 14. Frontend state
 
Use existing React/TanStack Query conventions.
 
Required:
 
- backend is source of truth for cart/wishlist
- mutations invalidate/update correct query keys
- no stale optimistic state claiming stock/price authority
- compare may use lightweight client state
- no localStorage price/availability authority
- preserve current auth/session conventions
Optimistic UI is allowed only with correct rollback/error handling.
 
---
 
## 15. Error contract
 
Reuse current `ApiError`.
 
Examples:
 
```text
invalid quantity       -> 400
unknown product        -> existing safe not-found behavior
unavailable product    -> stable conflict/validation behavior
unauthenticated        -> current auth behavior
forbidden ownership    -> current safe authorization behavior
```
 
Do not leak SQL, table names, stack traces, inventory internals, or another customer's data.
 
---
 
## 16. Security
 
Verify at minimum:
 
- auth required for cart/wishlist
- ownership derived from session
- IDOR protection
- CSRF on mutations
- parameterized SQL
- quantity bounds
- cart/wishlist count bounds if justified
- server-authoritative price
- Task 011 availability authority
- unpublished/private products cannot be forced into customer flows
- no private media/certificate leakage
---
 
## 17. Performance
 
Required:
 
- no N+1 cart item queries
- batch product/media/availability retrieval
- useful DB uniqueness/indexes for customer/product lookups
- bounded customer collections
- no unnecessary distributed/caching infrastructure
---
 
## 18. Testing
 
Use deterministic fixtures. Do not depend on manually created local data.
 
During development, run targeted Task 012 tests only.
 
### Level 1 — Unit
 
Cover:
 
- quantity validation
- add/update/remove rules
- duplicate handling
- server-side total calculation
- unavailable item behavior
- wishlist idempotency
- compare max/duplicate rules where applicable
- stale-price handling rules
### Level 2 — Integration
 
Use PostgreSQL/Testcontainers.
 
Cover:
 
- next migration from empty DB
- upgrade from Task 011 schema
- cart persistence
- wishlist persistence
- uniqueness constraints
- concurrent duplicate add
- current price revalidation
- current availability revalidation
- unavailable/sold handling
- unpublished handling
- ownership isolation
- duplicate-free/batched retrieval
### Level 3 — API/Contract
 
Cover:
 
- authenticated cart read
- add/update/remove cart item
- wishlist add/remove/list
- current server price returned
- arbitrary client price ignored/rejected
- unavailable product behavior
- unauthenticated behavior
- CSRF behavior
- ownership isolation
- sanitized `ApiError`
### Level 4 — E2E/System
 
Recommended flow:
 
```text
1. create customer + deterministic products
2. create authoritative Task 011 inventory
3. login
4. add product to wishlist
5. refresh and verify persistence
6. remove/re-add wishlist item
7. add product to cart
8. update quantity where supported
9. verify server price/total
10. make another product unavailable
11. verify stale/unavailable UI
12. add products to compare
13. verify aligned attributes
14. enforce compare max
15. remove compare item
16. verify mobile behavior
```
 
Do not implement checkout.
 
---
 
## 19. Final verification
 
Do not rerun all old suites before coding.
 
Before commit, run final verification once:
 
- Task 012 Unit
- Task 012 Integration
- Task 012 API/Contract
- Task 012 E2E/System
- backend `clean verify`
- frontend typecheck/lint/tests/build
- Task 011 inventory/availability regression
- relevant Task 010 catalog/search regression
- Flyway validation
- security/ownership review
- repository verification
- `git diff --check`
Run older regressions only when directly affected.
 
---
 
## 20. Out of scope
 
Do **not** implement:
 
- Task 013 checkout/address
- checkout-time reservation
- payment
- orders
- shipping
- reviews/ratings
- recommendation/personalization
- behavior tracking
- AI/RAG
- future admin features
- Task 013+ work
Cart must not reserve stock.
 
Stop before Task 013.
 
---
 
## 21. Preflight
 
Safely preserve any existing local documentation changes before switching branches.
 
Then:
 
```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```
 
Require:
 
```text
official remote correct
main synchronized
Task 011 merged
working tree safe
```
 
Inspect latest migration number and relevant merged code.
 
Create:
 
```bash
git checkout -b feature/cart-wishlist-compare
```
 
Do not implement on `main`.
 
Do not rerun the full Task 000–011 baseline before coding if it already passed in the current workflow.
 
---
 
## 22. Diff / delivery workflow
 
Before commit:
 
```bash
git status
git diff --stat
git diff
git diff --check
```
 
Verify:
 
- no secrets
- no unrelated files
- no previous migration modified
- no trusted client price
- no cart-based reservation logic
- no Task 013+ implementation
- no disabled security/tests
Suggested commit:
 
```bash
git add .
git commit -m "feat(commerce): add cart wishlist and compare"
```
 
Push:
 
```bash
git push -u origin feature/cart-wishlist-compare
```
 
Verify remote SHA, create PR to `main`, merge only after required gates pass, then sync and verify remote `main`.
 
Stop before Task 013.
 
---
 
## 23. Acceptance checklist
 
### Cart
- [ ] authenticated cart persisted
- [ ] add/update/remove works
- [ ] duplicate handling defined
- [ ] server-authoritative current price
- [ ] server-authoritative current availability
- [ ] no client-trusted price
- [ ] cart does not reserve inventory
- [ ] unavailable/stale items clearly handled
- [ ] server totals correct
### Wishlist
- [ ] authenticated wishlist persisted
- [ ] add/remove/list works
- [ ] duplicate add idempotent
- [ ] ownership isolated
- [ ] unavailable products handled safely
### Compare
- [ ] useful gemstone/jewelry attributes aligned
- [ ] duplicate prevention
- [ ] maximum 4 products
- [ ] public/current data only
- [ ] missing attributes handled clearly
- [ ] responsive UI
### Security / quality
- [ ] auth/IDOR/CSRF correct
- [ ] parameterized SQL
- [ ] Task 011 availability authority preserved
- [ ] no private data leakage
- [ ] Unit PASS
- [ ] Integration PASS
- [ ] API/Contract PASS
- [ ] E2E/System PASS
- [ ] backend/frontend verification PASS
- [ ] affected Task 010/011 regressions PASS
- [ ] Flyway PASS
- [ ] repository/security review PASS
- [ ] `git diff --check` PASS
### Git
- [ ] official remote verified
- [ ] feature branch used
- [ ] tested commit pushed
- [ ] remote SHA verified
- [ ] PR created and merged
- [ ] remote main verified
- [ ] Task 013 not started
---
 
## 24. Definition of Done
 
Task 012 is Done only when:
 
```text
Cart persistence             PASS
Wishlist persistence         PASS
Compare                      PASS
Server price authority       PASS
Availability revalidation    PASS
No cart reservation          PASS
Security/ownership           PASS
Unit                         PASS
Integration                  PASS
API/Contract                 PASS
E2E/System                   PASS
Regression/build             PASS
Migration validation         PASS
Diff review                  PASS
Commit                       PASS
Push                         PASS
PR                           PASS
Merge                        PASS
Remote main verified         PASS
Task 013 not started         PASS
```
 
Anything less is not Done.
 
---
 
## 25. Completion report
 
Keep the final report concise:
 
```text
Task:
Branch:
Migration:
Cart model:
Wishlist model:
Compare design:
Price authority:
Availability behavior:
Security/ownership:
API changes:
Frontend changes:
Unit:
Integration:
API/Contract:
E2E/System:
Regression/build:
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
