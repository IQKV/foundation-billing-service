package com.iqkv.foundation.billingservice.infrastructure.messaging;

import com.iqkv.foundation.billingservice.infrastructure.config.RabbitMQConfig;
import com.iqkv.foundation.tenancy.TenantLiquibaseRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Provisions the billing service schema for a newly created tenant.
 *
 * <p>Listens on {@code iqkv.billing.tenant.provisioning} for {@code tenant.created} events
 * published by the IAM service and runs Liquibase tenant migrations against the billing database.
 * Schema provisioning is independent of IAM — this service does not update tenant status or
 * publish outcome events; those are exclusively IAM's responsibility.
 */
@Component
@ConditionalOnProperty(name = "iqkv.messaging.rabbitmq.enabled", havingValue = "true")
@ConditionalOnBean(TenantLiquibaseRunner.class)
public class TenantProvisioningConsumer {

  private static final Logger log = LoggerFactory.getLogger(TenantProvisioningConsumer.class);

  private final TenantLiquibaseRunner tenantLiquibaseRunner;

  public TenantProvisioningConsumer(final TenantLiquibaseRunner tenantLiquibaseRunner) {
    this.tenantLiquibaseRunner = tenantLiquibaseRunner;
  }

  @RabbitListener(queues = RabbitMQConfig.TENANT_PROVISIONING_QUEUE)
  public void handleTenantProvisioning(final TenantEvent event) {
    final String tenantKey = event.getTenantKey();
    log.info("Received tenant provisioning event: tenantKey={}", tenantKey);

    try {
      tenantLiquibaseRunner.runMigrationsForTenant(tenantKey);
      log.info("Billing schema provisioning succeeded: tenantKey={}", tenantKey);
    } catch (final Exception e) {
      log.error("Billing schema provisioning failed: tenantKey={}", tenantKey, e);
      // Rethrow so the message is nacked and routed to the DLQ for redelivery / inspection.
      throw new RuntimeException("Billing schema provisioning failed for tenantKey=" + tenantKey, e);
    }
  }
}
