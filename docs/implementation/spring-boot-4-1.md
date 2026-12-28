# Spring Boot 4.1

Status: **Implemented on a branch. Not independently audited, not accepted, not merged.**

## Authority

Owner approval of 2026-12-28: the approved stack changes from Spring Boot 3.5 to 4.1. This closes the open advisories in
[java-library-security.md](java-library-security.md).

## Change

- Spring Boot 4.1.4 and Spring Modulith 2.1.3. Spring Boot now manages all patched libraries, so the separate version pins
  are removed.
- JSON code uses Jackson 3 (`tools.jackson`). `spring.jackson.use-jackson2-defaults` keeps the earlier JSON rules, so requests
  and responses do not change.
- The unused asynchronous S3 client (Netty) is left out.
- No business rule, screen, database table or API route changes. No migration.
- New test: a TPS is written to and read back from an S3-compatible store.

## Support

Open source support for 4.1 ends on 2027-07-31. Plan the move to a later 4.x before that date.
