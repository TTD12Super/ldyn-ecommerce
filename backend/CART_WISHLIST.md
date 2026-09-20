# Cart, wishlist and compare

Task 012 stores customer intent in `carts`, `cart_items` and `wishlists` (migration V9). Ownership comes from the authenticated persistent session; no customer id is accepted by the customer API. Cart changes never reserve inventory.

Cart reads and mutations recalculate the current VND price and availability from the published product and Task 011 inventory. A line may remain in the cart or wishlist after a product sells out or is archived, but its response is marked `UNAVAILABLE` or `UNPUBLISHED` and cannot be treated as purchasable. Cart quantities are merged on repeated add and bounded to 1–99.

Compare is an anonymous, in-memory frontend selection capped at four products. It fetches current public product details for the comparison table; it does not persist price, stock, or availability in browser storage.
