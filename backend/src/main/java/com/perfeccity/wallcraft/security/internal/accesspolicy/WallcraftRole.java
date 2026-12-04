package com.perfeccity.wallcraft.security.internal.accesspolicy;

/**
 * Application roles (S2 §9.3). Exactly three application users exist. Manufacturing Team and Customer are
 * external TPS recipients and have no login in the MVP (BR-12, AC-08).
 */
public enum WallcraftRole {
    /** Owns Product Truth. */
    ADMIN,
    /** Owns Design Truth; permitted Product reads. */
    DESIGNER,
    /** Owns Project Truth; permitted Product and Design reads. */
    CONSULTANT;

    public String authority() {
        return "ROLE_" + name();
    }
}
