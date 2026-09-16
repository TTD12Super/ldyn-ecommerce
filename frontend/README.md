# LDYN frontend

React + strict TypeScript + Vite storefront with a bilingual home shell,
published-product list and detail pages, a protected admin shell, and a translated
fallback for unknown routes. Task 007 adds the first real public catalog.

## Local development

Use Node 24 LTS (the tested version is pinned in `.nvmrc`) and npm 11. From this
directory:

```bash
nvm use
npm ci
npm run dev
```

If that Node version is not installed, run `nvm install` first. Without nvm,
install a compatible Node version matching `package.json` and use the same npm
commands. Vite prints the local development URL.

No frontend `.env` is needed. Requests use same-origin `/api/v1` URLs with cookies.
Vite development/preview proxies `/api` to `http://localhost:8080`; set the
server-side `LDYN_BACKEND_URL` variable when running against another backend port.
Production hosting must route `/api` to the backend separately. Browser
configuration is public; never put secrets in `VITE_` variables. The existing
`VITE_API_BASE_URL` placeholder is unused.

## Structure

- `src/app/`: application entry, router and providers.
- `src/components/`: shared layout and UI controls.
- `src/pages/`: home, catalog, admin and not-found routes.
- `src/i18n/`: bundled VI/EN resources and initialization.
- `src/hooks/`: page-title and description synchronization.
- `src/styles/`: plain CSS tokens, typography, responsive layout and focus styles.
- `src/features/catalog/`: public API contracts, response checks and VND display.
- `tests/unit/`: shell accessibility and VND formatting.
- `tests/integration/`: routing, language, Query, admin access and catalog states.
- `../e2e/`: Playwright tests against the production build.

`AppProviders` owns a stable TanStack Query client and the i18n provider.
`BrowserRouter` supplies `/`, `/products`, `/products/:slug`, `/admin` and the
unknown-route fallback. Tests provide isolated i18n/Query instances and a memory
router. Catalog component tests stub only the HTTP boundary; the separate system
gate runs the built frontend against the actual backend and PostgreSQL.

## Catalog contract

`/products` calls `GET /api/v1/products?locale=vi&page=0&size=20&sort=createdAt,desc`.
The language selector supplies `vi` or `en`; the page index is reflected in the
browser URL. Responses contain `items`, `page`, `size`, `totalElements` and
`totalPages`. Keyboard-accessible Previous/Next controls request each page.
`/products/:slug` calls `GET /api/v1/products/{slug}?locale=vi` and displays the
localized description, category names, collection names and product code.

Only the backend decides publication visibility. No catalog fixtures are shipped
in production code. The frontend handles loading, empty, unavailable and retry
states. Public detail HTTP 404 produces a localized product-not-found page.
Requests use `cache: 'no-store'`; queries refetch on entry and do not retain data
after a visit. A refetch hides older results so an archived product is not shown
from a cached response while visibility is being checked. There is no live push
channel: an already open page refreshes on normal query refetch/navigation.

Prices display the server's whole-VND amount with localized separators and an
explicit `VND` currency code; there is no currency conversion or client price
calculation. Detail pages use translated SEO title/description when provided and
fall back to product name/description. Media, filtering, inventory, purchase
controls and production admin catalog management are later tasks.

Vietnamese is the default. The language selector changes content, document
language and page titles immediately. The selection lasts for the current page
session and resets to Vietnamese on a full reload; persistence is not part of
this task. Translation keys and matching VI/EN resource keys are checked by
TypeScript. Resources are bundled, so changing languages needs no network call.

The shell uses semantic landmarks, a keyboard skip link, labeled controls,
visible focus, system fonts and responsive CSS. Plain CSS is the styling
foundation allowed by Task 001; no styling framework or external font request is
needed for this scope.

## Verification

From this directory:

```bash
npm run typecheck
npm run lint
npm run test:unit
npm run test:integration
npm test
npm run build
npm audit
```

`npm run build` includes TypeScript checking and emits `dist/`. ESLint rejects
warnings. The unit and integration suites use Vitest, jsdom and Testing Library.
API/contract tests run in the backend test suite; browser-facing fetch behavior
and error states also have frontend integration coverage.

From the repository root, `bash scripts/verify-frontend.sh` runs the frontend
checks. For a first browser-test setup:

```bash
npm --prefix e2e ci
npm --prefix e2e exec -- playwright install chromium
bash scripts/verify-e2e.sh
```

The E2E command typechecks its own configuration/tests, builds the frontend and
starts a dedicated preview on `127.0.0.1:4173`. It refuses to reuse an existing
server. Desktop and mobile Chromium checks cover the home shell, VI/EN switching,
unknown-route recovery, keyboard access, overflow and unexpected network/runtime
errors. Screenshots and failure traces remain in ignored `e2e/test-results/`.
Task 007 also has a backend-driven catalog browser gate using real ADMIN sessions,
PostgreSQL, catalog creation/publication, guest VI/EN browsing, and archival.
Run its repository script alongside the existing auth/admin browser gates.

The current repository has no executable CI workflow; CI is N/A for this task
under the user's execution instruction. These commands are the local verification
entry points for future CI. No application CI or deployment workflow is added.

## Dependency choices

Versions are captured in `package-lock.json`; use `npm ci` for repeatable installs.
Direct packages use maintained releases with compatible engines/peer ranges.

| Packages | Purpose | License |
| --- | --- | --- |
| React, React DOM | Required component runtime | MIT |
| React Router | Required client routing foundation | MIT |
| TanStack React Query | Catalog loading/refetch and admin access queries | MIT |
| i18next, react-i18next | Required VI/EN framework and React binding | MIT |
| Vite, its React plugin | Required development/build tooling | MIT |
| TypeScript | Strict source, test and configuration checks | Apache-2.0 |
| ESLint, its JS config, typescript-eslint, globals, React hooks/refresh plugins | Static checks for the configured runtime and frameworks | MIT |
| Vitest, jsdom, Testing Library packages | Component/provider integration in a DOM environment | MIT |
| React/React DOM/Node type packages | Typed runtime/tooling interfaces | MIT |
| Playwright (separate E2E package) | Real browser navigation, focus and responsive verification | Apache-2.0 |

These tools cover framework and browser behavior that the standard library alone
cannot validate. No production dependency is included for a future feature.

## Hosting and limits

`npm run preview` is a local build check, not a production hosting service.
A future static host must serve `index.html` for app routes so direct navigation
works. Unknown routes display a client-side not-found page; HTTP status behavior
belongs to that host. Hosting, SSR/prerender, persisted locale and browser coverage
beyond Chromium remain outside the current task. Metadata is updated client-side;
this is not a claim of server-rendered SEO support.

The E2E config uses the pinned Playwright Chromium by default. On a machine with
Google Chrome already installed, `PLAYWRIGHT_CHANNEL=chrome bash
scripts/verify-e2e.sh` runs the same suite against that channel; this is the local
verification command used for Task 001. CI can install the pinned Chromium build
and leave the variable unset.
