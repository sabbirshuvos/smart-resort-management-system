package com.srms.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Turns on automatic createdAt / updatedAt handling for every entity extending BaseEntity.
 * Kept separate from the main class so it is easy to find and to exclude in slice tests.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
