# Java library security update, 2026-12-28

Status: **Merged on 2026-12-28. Not independently audited. Replaced by the move to Spring Boot 4.1, see
[spring-boot-4-1.md](spring-boot-4-1.md).**

## Patched

Fixed versions, set in `backend/pom.xml` above those that Spring Boot 3.5.16 manages: Tomcat 10.1.62, Jackson 2.21.7,
Netty 4.1.137, PostgreSQL driver 42.7.12, Log4j API 2.25.5, and for tests Commons Compress 1.28.0 with Commons Lang 3.18.0.

## Not patched

Spring Boot 3.5.16 is the last open source release of the 3.5 line (support ended 2026-06-30). Nine advisories have an open
source fix only in Spring Boot 4 (Spring Framework 7, Spring Security 7). The approved stack is Spring Boot 3.5.x, so moving to
4 is an owner decision and was not made here.

The code was searched for the feature each advisory needs. None is used. This is the author's reading, not a penetration test.

| Advisory | Needs | In this application |
|---|---|---|
| CVE-2026-59313 | Server-Sent Events, functional MVC | Not used |
| CVE-2026-47890 | Server-Sent Events with view fragments | Not used |
| CVE-2026-47884 | `XsltView` | Not used |
| CVE-2026-59414 | `EndpointRequest` or `PathRequest` in security rules | Not used; rules are path patterns ending in `denyAll` |
| CVE-2026-59282 | Data binding of request property paths | Not used; requests are JSON bodies or single parameters |
| CVE-2026-59281 | HTML escaped `Errors` | Not used |
| CVE-2026-47889 | WebFlux on Jetty | Not used; Spring MVC on Tomcat |
| CVE-2026-59276 | HTTP Digest, token service, two encoders or an OAuth2 server | Not used; HTTP Basic with BCrypt |
| CVE-2026-59273 | Untrusted input bound to `ELRequestMatcher` | Not used |

Until the move, do not introduce any feature in the second column. New advisories for 3.5 will not get open source fixes.
