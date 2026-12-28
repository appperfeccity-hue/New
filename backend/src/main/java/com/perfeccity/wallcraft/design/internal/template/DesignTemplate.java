package com.perfeccity.wallcraft.design.internal.template;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Design Template identity and lifecycle. {@code designId} is stable (BR-40). */
@Entity
@Table(name = "design_template", schema = "design")
public class DesignTemplate {

    @Id
    @Column(name = "design_id")
    private String designId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "wall_type", nullable = false, updatable = false)
    private WallType wallType;

    @Enumerated(EnumType.STRING)
    @Column(name = "wall_purpose")
    private WallPurpose wallPurpose;

    @Enumerated(EnumType.STRING)
    private Room room;

    @Enumerated(EnumType.STRING)
    @Column(name = "lighting_type")
    private LightingType lightingType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DesignStatus status = DesignStatus.DRAFT;

    @Column(name = "publication_reference")
    private String publicationReference;

    @Column(name = "publication_count", nullable = false)
    private int publicationCount;

    @Column(name = "published_at")
    private Instant publishedAt;

    /** False only for designs already withdrawn before V7, whose content may differ from their last publication. */
    @Column(name = "publication_content_verified", nullable = false)
    private boolean publicationContentVerified = true;

    @Column(name = "created_by")
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DesignTemplate() {
    }

    public DesignTemplate(String designId, String name, String description, WallType wallType, String createdBy) {
        this.designId = designId;
        this.name = name;
        this.description = description;
        this.wallType = wallType;
        this.createdBy = createdBy;
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    public void rename(String name, String description) {
        this.name = name;
        this.description = description;
        touch();
    }

    /** Facts stated by the Designer; each may stay empty until publication. */
    public void describe(WallPurpose wallPurpose, Room room, LightingType lightingType) {
        this.wallPurpose = wallPurpose;
        this.room = room;
        this.lightingType = lightingType;
        touch();
    }

    /**
     * True when the design states what contract 2 requires. Publication checks every fact, and a published design is
     * locked, so for a published design these three tell whether it was published under that check.
     */
    public boolean statesItsFacts() {
        return wallPurpose != null && room != null && lightingType != null;
    }

    /**
     * Publication (BR-40, BR-41). The first one issues the traceable publication reference. A withdrawn design is
     * locked, so offering it again is the same publication and keeps the same reference, count and date.
     */
    public void publish() {
        if (status == DesignStatus.DRAFT) {
            this.publicationCount++;
            this.publicationReference = designId + "-P" + publicationCount;
            this.publishedAt = Instant.now();
        }
        this.status = DesignStatus.PUBLISHED;
        touch();
    }

    /** Withdraws the design from new projects. Its content stays locked. */
    public void unpublish() {
        this.status = DesignStatus.UNPUBLISHED;
        touch();
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public boolean editable() {
        return status == DesignStatus.DRAFT;
    }

    public String getDesignId() {
        return designId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public WallType getWallType() {
        return wallType;
    }

    public WallPurpose getWallPurpose() {
        return wallPurpose;
    }

    public Room getRoom() {
        return room;
    }

    public LightingType getLightingType() {
        return lightingType;
    }

    public DesignStatus getStatus() {
        return status;
    }

    public String getPublicationReference() {
        return publicationReference;
    }

    public int getPublicationCount() {
        return publicationCount;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public boolean isPublicationContentVerified() {
        return publicationContentVerified;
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
