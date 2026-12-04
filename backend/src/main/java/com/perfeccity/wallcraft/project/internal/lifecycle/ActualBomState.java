package com.perfeccity.wallcraft.project.internal.lifecycle;

/**
 * Actual BOM lifecycle PREPARE → VALIDATE → APPROVE → PROTECT (S2 §6.6). Only PROTECTED is eligible for TPS
 * generation (BR-55). Transitions after PROTECT are not defined (Q-17): a protected project is immutable.
 */
public enum ActualBomState {
    PREPARED, VALIDATED, APPROVED, PROTECTED;

    public boolean editable() {
        return this == PREPARED;
    }
}
