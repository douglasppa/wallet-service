package com.douglas.wallet.persistence;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Minimal Spring Boot app for JPA slice tests.
 * Explicitly scans entities and repositories in this module.
 */
@SpringBootApplication
@EntityScan(basePackages = "com.douglas.wallet.persistence.entity")
@EnableJpaRepositories(basePackages = "com.douglas.wallet.persistence.repo")
public class TestApplication {
    // no content
}
