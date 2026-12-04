-- Security module (technical, no business authority). Authentication and authorization records (DR-19).
CREATE SCHEMA IF NOT EXISTS security;

CREATE TABLE security.app_user (
    username      VARCHAR(64)  PRIMARY KEY,
    password_hash VARCHAR(100) NOT NULL,
    display_name  VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'DESIGNER', 'CONSULTANT')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE
);
