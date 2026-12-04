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
    @Column(nullable = false)
    private DesignStatus status = DesignStatus.DRAFT;

    @Column(name = "publication_reference")
    private String publicationReference;

    @Column(name = "publication_count", nullable = false)
    private int publicationCount;

    @Column(name = "published_at")
    private Instant publishedAt;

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

    /** Publication: a new traceable publication reference; designId is unchanged (BR-40, BR-41). */
    public void publish() {
        this.publicationCount++;
        this.publicationReference = designId + "-P" + publicationCount;
        this.publishedAt = Instant.now();
        this.status = DesignStatus.PUBLISHED;
        touch();
    }

    public void unpublish() {
        this.status = DesignStatus.UNPUBLISHED;
        touch();
    }

    public void touch() {
        this.updatedAt = Instant.now();
    }

    public boolean editable() {
        return status != DesignStatus.PUBLISHED;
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
