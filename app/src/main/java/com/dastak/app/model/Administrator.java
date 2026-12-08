package com.dastak.app.model;

import java.util.Date;
import java.util.List;

/** ENTITY - administrator (also moderates). Created manually in the Firebase console. */
public class Administrator extends User {
    private final List<String> permissions;

    public Administrator(String userId, String fullName, String email,
                         AccountStatus accountStatus, Date createdAt, List<String> permissions) {
        super(userId, fullName, email, accountStatus, createdAt);
        this.permissions = permissions;
    }

    @Override
    public String getRole() { return "ADMIN"; }

    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }
}
