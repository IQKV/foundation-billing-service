package com.iqkv.foundation.billingservice.gateway.command;

import java.time.Instant;

/**
 * Command to report usage for a metered subscription.
 */
public record ReportUsageCommand(
    String externalSubscriptionId,
    String metricName,
    Long quantity,
    Instant timestamp
) {
}
