# Migration location

Flyway applies immutable `V1__initial_identity.sql` (users), followed by
`V2__customer_authentication.sql` (verification state, credentials, sessions,
challenges, external identity keys). Only customer identity tables exist.

V2 adds a normalized-email check compatible with Task 004's email normalization;
existing rows receive `email_verified=false`. It does not invent credentials.
The PostgreSQL suite tests both an empty database and a populated V1 upgrade.

Add a new versioned migration for corrections. Never edit an applied migration.
Hibernate remains `validate`; Flyway clean stays disabled. Roll back compatible
application code or forward-fix schema; never delete customer auth tables to
roll back a release. See `backend/AUTHENTICATION.md` for operating details.
