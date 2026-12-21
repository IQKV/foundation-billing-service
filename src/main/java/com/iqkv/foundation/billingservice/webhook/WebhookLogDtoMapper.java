package com.iqkv.foundation.billingservice.webhook;

/**
 * Mapper for converting between WebhookLog entity and DTOs.
 */
public final class WebhookLogDtoMapper {

  private WebhookLogDtoMapper() {
  }

  public static WebhookLogDtos.AdminWebhookLogResponse toAdminResponse(WebhookLog log) {
    return new WebhookLogDtos.AdminWebhookLogResponse(
        log.getId(),
        log.getExternalEventId(),
        log.getEventType(),
        log.getTenantKey(),
        log.getStatus(),
        log.getErrorMessage(),
        log.getReceivedAt(),
        log.getProcessedAt()
    );
  }
}
