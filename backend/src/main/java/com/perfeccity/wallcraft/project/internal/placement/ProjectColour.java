package com.perfeccity.wallcraft.project.internal.placement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Colour the Consultant chose for one wall panel, from those the published design offers. It is a fact of the project,
 * beside the Designer's placement, which stays unchanged (OWN-1).
 */
@Entity
@Table(name = "project_colour", schema = "project")
public class ProjectColour {

    @Id
    @Column(name = "project_placement_id")
    private Long projectPlacementId;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "sku_id", nullable = false)
    private String skuId;

    protected ProjectColour() {
    }

    public ProjectColour(Long projectPlacementId, String configurationDesignId, String skuId) {
        this.projectPlacementId = projectPlacementId;
        this.configurationDesignId = configurationDesignId;
        this.skuId = skuId;
    }

    public Long getProjectPlacementId() {
        return projectPlacementId;
    }

    public String getSkuId() {
        return skuId;
    }
}
