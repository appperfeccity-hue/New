-- TPS capability — technical document artifact metadata only (DR-17). No project data and no foreign key into
-- the project schema (TR-22).
CREATE SCHEMA IF NOT EXISTS tps;

CREATE SEQUENCE tps.document_seq START 1;

CREATE TABLE tps.tps_document (
    document_id             VARCHAR(30)  PRIMARY KEY,
    title                   VARCHAR(200) NOT NULL,
    request_subject_id      VARCHAR(20)  NOT NULL,
    protection_reference    VARCHAR(60)  NOT NULL,
    storage_key             VARCHAR(300) NOT NULL,
    content_type            VARCHAR(60)  NOT NULL,
    size_bytes              BIGINT       NOT NULL,
    sha256                  VARCHAR(64)  NOT NULL,
    generated_at            TIMESTAMPTZ  NOT NULL
);
