# LDYN frontend

Task 001 provides a React + strict TypeScript + Vite foundation. The app contains
a bilingual home shell and a translated fallback for unknown routes. It does not
call a backend or implement commerce features.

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

No `.env` is needed. `VITE_API_BASE_URL` in `.env.example` is an unused placeholder
for a later approved contract. Browser configuration is public; never put secrets
in `VITE_` variables. There is no API client, proxy, mock commerce service or
invented endpoint.

## Structure

- `src/app/`: application entry, router and providers.
- `src/components/`: shared layout and UI controls.
- `src/pages/`: home shell and not-found fallback.
- `src/i18n/`: bundled VI/EN resources and initialization.
- `src/hooks/`: page-title synchronization.
- `src/styles/`: plain CSS tokens, typography, responsive layout and focus styles.
- `src/features/`: reserved boundary for later business features; currently empty.
- `tests/unit/`: shell component smoke test.
- `tests/integration/`: routing, language and Query provider integration.
- `../e2e/`: Playwright tests against the production build.

`AppProviders` owns a stable TanStack Query client and the i18n provider.
`BrowserRouter` supplies the history router; `/` and the unknown-route fallback
are the only routes. Tests can provide isolated i18n/Query instances and a memory
router. The Query integration fixture resolves local test data and has no HTTP
contract.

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
API/contract tests are N/A because there is no API.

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
| TanStack React Query | Required server-state provider; no queries in the shell | MIT |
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
belongs to that host. Hosting, SSR/SEO, persisted locale, browser coverage beyond
Chromium and all business features remain outside Task 001.

The E2E config uses the pinned Playwright Chromium by default. On a machine with
Google Chrome already installed, `PLAYWRIGHT_CHANNEL=chrome bash
scripts/verify-e2e.sh` runs the same suite against that channel; this is the local
verification command used for Task 001. CI can install the pinned Chromium build
and leave the variable unset.
