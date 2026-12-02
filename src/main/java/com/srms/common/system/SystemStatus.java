package com.srms.common.system;

/** Read-only snapshot used by the development foundation page. */
public record SystemStatus(
        String applicationName,
        String activeProfiles,
        boolean databaseUp,
        String databaseVersion,
        String schemaVersion,
        String foundationPhase) {
}
