# Migration location

Flyway scans this directory. Task 002 adds no SQL or business tables.
Task 004 owns the database foundation. Add a new versioned migration for each
future schema change; never edit an applied migration. Hibernate validates schema.
