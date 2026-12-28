package com.perfeccity.wallcraft.design.internal.wallitem;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Furniture or a decor light (ADD-ON) that the Designer placed on the wall, outside zones (BR-30 as approved
 * 2026-12-28). The position is the product's bottom-left corner, measured from the bottom-left corner of the wall.
 */
@Entity
@Table(name = "wall_item", schema = "design")
public class WallItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "wall_item_id")
    private Long wallItemId;

    @Column(name = "layout_id", nullable = false, updatable = false)
    private Long layoutId;

    @Column(name = "sku_id", nullable = false)
    private String skuId;

    @Column(name = "x_mm", nullable = false)
    private BigDecimal xMm;

    @Column(name = "y_mm", nullable = false)
    private BigDecimal yMm;

    /** False = the Consultant may leave it out. */
    @Column(nullable = false)
    private boolean required;

    /** The Designer checked that it does not block the installation, access or use of lights and trims. */
    @Column(name = "clear_of_fittings", nullable = false)
    private boolean clearOfFittings;

    private String notes;

    protected WallItem() {
    }

    public WallItem(Long layoutId, String skuId, BigDecimal xMm, BigDecimal yMm, boolean required,
                    boolean clearOfFittings, String notes) {
        this.layoutId = layoutId;
        update(skuId, xMm, yMm, required, clearOfFittings, notes);
    }

    public void update(String skuId, BigDecimal xMm, BigDecimal yMm, boolean required, boolean clearOfFittings,
                       String notes) {
        this.skuId = skuId;
        this.xMm = xMm;
        this.yMm = yMm;
        this.required = required;
        this.clearOfFittings = clearOfFittings;
        this.notes = notes;
    }

    public WallItem copyFor(Long newLayoutId) {
        return new WallItem(newLayoutId, skuId, xMm, yMm, required, clearOfFittings, notes);
    }

    /** Lights or trims changed, so the Designer's earlier check no longer holds. */
    public void recheckFittings() {
        this.clearOfFittings = false;
    }

    public Long getWallItemId() {
        return wallItemId;
    }

    public Long getLayoutId() {
        return layoutId;
    }

    public String getSkuId() {
        return skuId;
    }

    public BigDecimal getXMm() {
        return xMm;
    }

    public BigDecimal getYMm() {
        return yMm;
    }

    public boolean isRequired() {
        return required;
    }

    public boolean isClearOfFittings() {
        return clearOfFittings;
    }

    public String getNotes() {
        return notes;
    }
}
