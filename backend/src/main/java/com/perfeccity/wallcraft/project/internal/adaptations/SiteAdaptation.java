package com.perfeccity.wallcraft.project.internal.adaptations;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * A recorded site adaptation (BR-50). The approved adaptation rules come from G2 (BR-51, Q-26); until supplied,
 * adaptations are recorded as categorized technical notes and never alter the Designer-owned topology (BR-52).
 */
@Entity
@Table(name = "site_adaptation", schema = "project")
public class SiteAdaptation {

    public enum Category { CUTOUT, OBSTRUCTION, DIMENSION_DEVIATION, SURFACE_CONDITION, OTHER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "adaptation_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "source_layout_id")
    private Long sourceLayoutId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Column(nullable = false)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected SiteAdaptation() {
    }

    public SiteAdaptation(String configurationDesignId, Long sourceLayoutId, Category category, String description) {
        this.configurationDesignId = configurationDesignId;
        this.sourceLayoutId = sourceLayoutId;
        this.category = category;
        this.description = description;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getConfigurationDesignId() {
        return configurationDesignId;
    }

    public Long getSourceLayoutId() {
        return sourceLayoutId;
    }

    public Category getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
