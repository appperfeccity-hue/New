/**
 * Infrastructure: database (G4 §3, S2 §10.1). The shared PostgreSQL DataSource and the central Flyway runner
 * (DR-36) are provided by Spring Boot auto-configuration from {@code application.yml}; migrations live in
 * {@code db/migration} and each one touches only its owning module's schema (DR-37). This package owns no
 * business tables and makes no business decision (S2 §10.3).
 */
package com.perfeccity.wallcraft.infrastructure.internal.database;
