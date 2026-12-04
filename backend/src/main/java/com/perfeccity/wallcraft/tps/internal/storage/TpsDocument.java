package com.perfeccity.wallcraft.tps.internal.storage;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Technical artifact metadata of a generated TPS (DR-17). The project association lives in the project schema. */
@Entity
@Table(name = "tps_document", schema = "tps")
public class TpsDocument {

    @Id
    @Column(name = "document_id")
    private String documentId;

    @Column(nullable = false)
    private String title;

    /** Identity of the request subject (configurationDesignId) as supplied in the request — not an association. */
    @Column(name = "request_subject_id", nullable = false)
    private String requestSubjectId;

    @Column(name = "protection_reference", nullable = false)
    private String protectionReference;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false)
    private String sha256;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    protected TpsDocument() {
    }

    public TpsDocument(String documentId, String title, String requestSubjectId, String protectionReference,
                       String storageKey, String contentType, long sizeBytes, String sha256, Instant generatedAt) {
        this.documentId = documentId;
        this.title = title;
        this.requestSubjectId = requestSubjectId;
        this.protectionReference = protectionReference;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.generatedAt = generatedAt;
    }

    public String getDocumentId() {
        return documentId;
    }

    public String getTitle() {
        return title;
    }

    public String getRequestSubjectId() {
        return requestSubjectId;
    }

    public String getProtectionReference() {
        return protectionReference;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }
}
