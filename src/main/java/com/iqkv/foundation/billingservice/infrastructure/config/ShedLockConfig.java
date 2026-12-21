package com.iqkv.foundation.billingservice.infrastructure.config;

import javax.sql.DataSource;

import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Wires ShedLock to its JDBC provider backed by the {@code public.shedlock} table.
 *
 * <p>The table is created by the Liquibase migration
 * {@code db/changelog/system/20250510192753-create-shedlock-table.xml}.
 *
 * <p>{@code usingDbTime()} ensures lock expiry is evaluated using the database clock,
 * which prevents split-brain issues on hosts with clock skew.
 *
 * <p>Required by every {@code @SchedulerLock} job — without it the scheduled jobs
 * (usage reconciliation, grace-period expiry, trial notifications) cannot acquire a lock.
 */
@Configuration
public class ShedLockConfig {

  @Bean
  public JdbcTemplateLockProvider lockProvider(final DataSource dataSource) {
    return new JdbcTemplateLockProvider(
        JdbcTemplateLockProvider.Configuration.builder()
            .withJdbcTemplate(new JdbcTemplate(dataSource))
            .usingDbTime()
            .build()
    );
  }
}
