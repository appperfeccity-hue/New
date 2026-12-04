package com.perfeccity.wallcraft.project.internal.tpsassociation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Project-to-TPS association (DR-16). Artifact metadata is owned by the tps module and is not duplicated here. */
@Entity
@Table(name = "project_tps_document", schema = "project")
public class ProjectTpsDocument {

    @Id
    @Column(name = "tps_document_id")
    private String tpsDocumentId;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "protection_reference", nullable = false, updatable = false)
    private String protectionReference;

    @Column(name = "requested_by")
    private String requestedBy;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    protected ProjectTpsDocument() {
    }

    public ProjectTpsDocument(String tpsDocumentId, String configurationDesignId, String protectionReference,
                              String requestedBy) {
        this.tpsDocumentId = tpsDocumentId;
        this.configurationDesignId = configurationDesignId;
        this.protectionReference = protectionReference;
        this.requestedBy = requestedBy;
        this.requestedAt = Instant.now();
    }

    public String getTpsDocumentId() {
        return tpsDocumentId;
    }

    public String getConfigurationDesignId() {
        return configurationDesignId;
    }

    public String getProtectionReference() {
        return protectionReference;
    }

    public String getRequestedBy() {
        return requestedBy;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }
}
