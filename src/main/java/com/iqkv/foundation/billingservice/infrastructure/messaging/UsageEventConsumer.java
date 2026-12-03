/*
 * Copyright 2026 iQKV Foundation Team.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.iqkv.foundation.billingservice.infrastructure.messaging;

import com.iqkv.foundation.billingservice.infrastructure.config.RabbitMQConfig;
import com.iqkv.foundation.billingservice.usage.UsageIngestService;
import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Consumes neutral usage statements from {@code iqkv.billing.usage.events} and folds them into the
 * usage ledger.
 *
 * <p>The message body is the RabbitMQ-agnostic {@link UsageReportedEvent} published by production
 * services; the SPI record validates itself at the trust boundary, so a malformed body is rejected
 * before reaching the ingest service and is dead-lettered after the configured retries.
 */
@Component
@ConditionalOnProperty(name = "iqkv.messaging.rabbitmq.enabled", havingValue = "true")
public class UsageEventConsumer {

  private static final Logger log = LoggerFactory.getLogger(UsageEventConsumer.class);

  private final UsageIngestService usageIngestService;

  public UsageEventConsumer(final UsageIngestService usageIngestService) {
    this.usageIngestService = usageIngestService;
  }

  @RabbitListener(queues = RabbitMQConfig.USAGE_EVENTS_QUEUE)
  public void handleUsageReported(final UsageReportedEvent event) {
    final boolean applied = usageIngestService.ingest(event);
    if (!applied) {
      log.debug("Usage event not applied (duplicate or unregistered metric): eventId={}", event.eventId());
    }
  }
}
