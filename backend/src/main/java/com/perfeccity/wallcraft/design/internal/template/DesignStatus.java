package com.perfeccity.wallcraft.design.internal.template;

/**
 * Save ≠ Publish (S1 §6). Only PUBLISHED designs can be selected for a new project. UNPUBLISHED means withdrawn: the
 * content stays locked, and projects already created from it keep reading their Reference BOM.
 */
public enum DesignStatus {
    DRAFT, PUBLISHED, UNPUBLISHED
}
