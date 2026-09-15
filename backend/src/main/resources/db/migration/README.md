# Migration location

Flyway scans this directory. Task 004's `V1__initial_identity.sql` creates only
the minimal identity `users` table. Add a new versioned migration for every
future schema change; never edit an applied migration. Hibernate validates the
resulting schema and Flyway clean remains disabled.
