package com.srms.common.system;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.srms.config.AppProperties;

/** Checks that the database is reachable and Flyway has run. Used only by the dev page. */
@Service
public class SystemStatusService {

    private static final Logger log = LoggerFactory.getLogger(SystemStatusService.class);

    private final JdbcTemplate jdbcTemplate;
    private final Environment environment;
    private final AppProperties appProperties;

    public SystemStatusService(JdbcTemplate jdbcTemplate, Environment environment, AppProperties appProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.environment = environment;
        this.appProperties = appProperties;
    }

    public SystemStatus current() {
        String databaseVersion = queryForString("SELECT VERSION()");
        String schemaVersion = queryForString(
                "SELECT version FROM flyway_schema_history "
                        + "WHERE success = 1 AND version IS NOT NULL ORDER BY installed_rank DESC LIMIT 1");
        String phase = queryForString("SELECT info_value FROM app_info WHERE info_key = 'foundation_phase'");

        String[] profiles = environment.getActiveProfiles();
        String activeProfiles = profiles.length == 0 ? "default" : String.join(", ", profiles);

        return new SystemStatus(
                appProperties.resortName(),
                activeProfiles,
                databaseVersion != null,
                databaseVersion,
                schemaVersion,
                phase);
    }

    private String queryForString(String sql) {
        try {
            return jdbcTemplate.queryForObject(sql, String.class);
        } catch (DataAccessException ex) {
            log.debug("Status query failed: {}", ex.getMessage());
            return null;
        }
    }
}
