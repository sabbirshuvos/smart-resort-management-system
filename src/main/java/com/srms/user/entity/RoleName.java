package com.srms.user.entity;

/** The four roles of the system. Names match the rows in the roles table. */
public enum RoleName {

    ADMIN("Administrator", "/admin/dashboard"),
    MANAGER("Manager", "/manager/dashboard"),
    EMPLOYEE("Employee", "/employee/dashboard"),
    GUEST("Guest", "/guest/dashboard");

    private final String label;
    private final String dashboardPath;

    RoleName(String label, String dashboardPath) {
        this.label = label;
        this.dashboardPath = dashboardPath;
    }

    public String getLabel() {
        return label;
    }

    public String getDashboardPath() {
        return dashboardPath;
    }

    /** Authority string used by Spring Security, for example ROLE_ADMIN. */
    public String getAuthority() {
        return "ROLE_" + name();
    }
}
