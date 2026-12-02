package com.srms.notification.entity;

import java.util.EnumSet;
import java.util.Set;

import com.srms.user.entity.RoleName;

/** Who can read an announcement. */
public enum AnnouncementAudience {

    ALL("Everyone"),
    GUESTS("Guests only"),
    STAFF("All staff (managers and employees)"),
    MANAGERS("Managers only"),
    EMPLOYEES("Employees only");

    private final String label;

    AnnouncementAudience(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** The audiences a user with this role is part of. Admins see every announcement. */
    public static Set<AnnouncementAudience> visibleTo(RoleName role) {
        return switch (role) {
            case ADMIN -> EnumSet.allOf(AnnouncementAudience.class);
            case MANAGER -> EnumSet.of(ALL, STAFF, MANAGERS);
            case EMPLOYEE -> EnumSet.of(ALL, STAFF, EMPLOYEES);
            case GUEST -> EnumSet.of(ALL, GUESTS);
        };
    }

    /** The roles that should be notified when an announcement for this audience is posted. */
    public Set<RoleName> roles() {
        return switch (this) {
            case ALL -> EnumSet.of(RoleName.MANAGER, RoleName.EMPLOYEE, RoleName.GUEST);
            case GUESTS -> EnumSet.of(RoleName.GUEST);
            case STAFF -> EnumSet.of(RoleName.MANAGER, RoleName.EMPLOYEE);
            case MANAGERS -> EnumSet.of(RoleName.MANAGER);
            case EMPLOYEES -> EnumSet.of(RoleName.EMPLOYEE);
        };
    }
}
