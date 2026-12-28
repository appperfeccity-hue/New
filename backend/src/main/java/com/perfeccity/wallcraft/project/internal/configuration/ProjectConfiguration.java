package com.perfeccity.wallcraft.project.internal.configuration;

import com.perfeccity.wallcraft.project.internal.lifecycle.ActualBomState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Project configuration. Identity {@code configurationDesignId}; source traceability through
 * {@code sourceDesignId} + {@code sourcePublicationReference}, which are retained and immutable (§6.3, AC-27).
 */
@Entity
@Table(name = "project_configuration", schema = "project")
public class ProjectConfiguration {

    @Id
    @Column(name = "configuration_design_id")
    private String configurationDesignId;

    @Column(nullable = false)
    private String name;

    @Column(name = "site_name")
    private String siteName;

    @Column(name = "site_address")
    private String siteAddress;

    @Column(name = "source_design_id", nullable = false, updatable = false)
    private String sourceDesignId;

    @Column(name = "source_publication_reference", nullable = false, updatable = false)
    private String sourcePublicationReference;

    @Column(name = "source_design_name", nullable = false, updatable = false)
    private String sourceDesignName;

    @Enumerated(EnumType.STRING)
    @Column(name = "actual_bom_state", nullable = false)
    private ActualBomState actualBomState = ActualBomState.PREPARED;

    @Column(name = "validated_at")
    private Instant validatedAt;

    @Column(name = "approved_by")
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    /** A new one at every approval; null while not approved. */
    @Column(name = "approval_reference")
    private String approvalReference;

    @Column(name = "approval_count", nullable = false)
    private int approvalCount;

    /** Stated by the person who protected the BOM; null when protected before this was asked. No payment is stored. */
    @Column(name = "acceptance_and_payment_confirmed")
    private Boolean acceptanceAndPaymentConfirmed;

    @Column(name = "protection_reference")
    private String protectionReference;

    @Column(name = "protected_by")
    private String protectedBy;

    @Column(name = "protected_at")
    private Instant protectedAt;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Purpose and shape of the customer's wall, as plain facts (C5). There is no wall identifier. */
    @Column(name = "wall_purpose")
    private String wallPurpose;

    @Column(name = "wall_type")
    private String wallType;

    @Column(name = "furniture_checked", nullable = false)
    private boolean furnitureChecked;

    protected ProjectConfiguration() {
    }

    public ProjectConfiguration(String configurationDesignId, String name, String siteName, String siteAddress,
                                String sourceDesignId, String sourcePublicationReference, String sourceDesignName,
                                String createdBy) {
        this.configurationDesignId = configurationDesignId;
        this.name = name;
        this.siteName = siteName;
        this.siteAddress = siteAddress;
        this.sourceDesignId = sourceDesignId;
        this.sourcePublicationReference = sourcePublicationReference;
        this.sourceDesignName = sourceDesignName;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void rename(String name, String siteName, String siteAddress) {
        this.name = name;
        this.siteName = siteName;
        this.siteAddress = siteAddress;
        touch();
    }

    public void stateWall(String wallPurpose, String wallType) {
        this.wallPurpose = wallPurpose;
        this.wallType = wallType;
        touch();
    }

    /** A wall, Zone or furniture change makes an earlier confirmation out of date. */
    public void furnitureChecked(boolean checked) {
        this.furnitureChecked = checked;
        touch();
    }

    public String getWallPurpose() {
        return wallPurpose;
    }

    public String getWallType() {
        return wallType;
    }

    public boolean isFurnitureChecked() {
        return furnitureChecked;
    }

    public void markValidated() {
        this.actualBomState = ActualBomState.VALIDATED;
        this.validatedAt = Instant.now();
        touch();
    }

    public void approve(String user) {
        this.actualBomState = ActualBomState.APPROVED;
        this.approvedBy = user;
        this.approvedAt = Instant.now();
        this.approvalCount++;
        this.approvalReference = "APPR-" + configurationDesignId + "-" + approvalCount;
        touch();
    }

    /** The protection decision belongs to Project Truth (BR-56). The caller has checked the confirmation. */
    public void protect(String user) {
        this.acceptanceAndPaymentConfirmed = true;
        this.actualBomState = ActualBomState.PROTECTED;
        this.protectedBy = user;
        this.protectedAt = Instant.now();
        this.protectionReference = "PROT-" + configurationDesignId + "-" + protectedAt.toEpochMilli();
        touch();
    }

    public void reopen() {
        this.actualBomState = ActualBomState.PREPARED;
        this.validatedAt = null;
        this.approvedBy = null;
        this.approvedAt = null;
        this.approvalReference = null;
        touch();
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public String getConfigurationDesignId() {
        return configurationDesignId;
    }

    public String getName() {
        return name;
    }

    public String getSiteName() {
        return siteName;
    }

    public String getSiteAddress() {
        return siteAddress;
    }

    public String getSourceDesignId() {
        return sourceDesignId;
    }

    public String getSourcePublicationReference() {
        return sourcePublicationReference;
    }

    public String getSourceDesignName() {
        return sourceDesignName;
    }

    public ActualBomState getActualBomState() {
        return actualBomState;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }

    public String getApprovedBy() {
        return approvedBy;
    }

    public Instant getApprovedAt() {
        return approvedAt;
    }

    public String getApprovalReference() {
        return approvalReference;
    }

    public Boolean getAcceptanceAndPaymentConfirmed() {
        return acceptanceAndPaymentConfirmed;
    }

    public String getProtectionReference() {
        return protectionReference;
    }

    public String getProtectedBy() {
        return protectedBy;
    }

    public Instant getProtectedAt() {
        return protectedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
