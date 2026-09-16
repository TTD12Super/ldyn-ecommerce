# Migration location

Flyway applies immutable `V1__initial_identity.sql` (users), followed by
`V2__customer_authentication.sql` (verification state, credentials, sessions,
challenges, external identity keys), `V3__rbac_admin_foundation.sql` (roles,
assignments and role audit), and `V4__catalog_foundation.sql` (products,
categories, collections, translations and associations).

V2 adds a normalized-email check compatible with Task 004's email normalization;
existing rows receive `email_verified=false`. It does not invent credentials.
The PostgreSQL suite tests both an empty database and a populated V1 upgrade.

Add a new versioned migration for corrections. Never edit an applied migration.
Hibernate remains `validate`; Flyway clean stays disabled. Roll back compatible
application code or forward-fix schema; never delete customer auth tables to
roll back a release. See `backend/AUTHENTICATION.md` for operating details.
See `backend/CATALOG.md` for catalog constraints, lifecycle, API and forward-only
rollback considerations. V4 does not alter V1–V3 or add future commerce tables.
