package com.iqkv.foundation.billingservice.infrastructure.config;

import com.iqkv.foundation.billingservice.subscription.SubscriptionMapper;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

@Configuration
public class MetricsConfig {

  private final SubscriptionMapper subscriptionMapper;
  private final MeterRegistry meterRegistry;

  public MetricsConfig(final SubscriptionMapper subscriptionMapper, final MeterRegistry meterRegistry) {
    this.subscriptionMapper = subscriptionMapper;
    this.meterRegistry = meterRegistry;
  }

  @EventListener(ApplicationReadyEvent.class)
  public void registerMetrics() {
    Gauge.builder("billing_subscriptions_active_count", () -> subscriptionMapper.countAll(null, "active", null))
        .description("Current number of active subscriptions")
        .register(meterRegistry);
  }
}
