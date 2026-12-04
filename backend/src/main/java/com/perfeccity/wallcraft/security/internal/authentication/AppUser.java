package com.perfeccity.wallcraft.security.internal.authentication;

import com.perfeccity.wallcraft.security.internal.accesspolicy.WallcraftRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Authentication record (DR-19, security schema). */
@Entity
@Table(name = "app_user", schema = "security")
public class AppUser {

    @Id
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WallcraftRole role;

    @Column(nullable = false)
    private boolean enabled = true;

    protected AppUser() {
    }

    public AppUser(String username, String passwordHash, String displayName, WallcraftRole role) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public WallcraftRole getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
