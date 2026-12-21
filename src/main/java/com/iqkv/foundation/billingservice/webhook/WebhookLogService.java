package com.iqkv.foundation.billingservice.webhook;

import java.util.List;
import java.util.UUID;

import com.iqkv.foundation.billingservice.shared.exception.ResourceNotFoundException;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubject;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubjectResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for webhook log queries (admin-only and tenant-owner).
 */
@Service
public class WebhookLogService {

  private final WebhookLogMapper webhookLogMapper;
  private final SubscriptionSubjectResolver subscriptionSubjectResolver;

  public WebhookLogService(final WebhookLogMapper webhookLogMapper, final SubscriptionSubjectResolver subscriptionSubjectResolver) {
    this.webhookLogMapper = webhookLogMapper;
    this.subscriptionSubjectResolver = subscriptionSubjectResolver;
  }

  public WebhookLogDtos.AdminWebhookLogResponse getById(UUID id) {
    return webhookLogMapper.findById(id)
        .map(WebhookLogDtoMapper::toAdminResponse)
        .orElseThrow(() -> new ResourceNotFoundException("Webhook log not found with id: " + id));
  }

  @Transactional(readOnly = true)
  public WebhookLogDtos.PagedWebhookLogResponse listWebhookLogs(WebhookLogDtos.WebhookLogListQuery query) {
    final int offset = query.page() * query.size();

    final List<WebhookLogDtos.AdminWebhookLogResponse> content = webhookLogMapper
        .findAll(query.size(), offset, query.sortBy(), query.sortDir(), query.search(), query.status(), query.tenantKey())
        .stream()
        .map(WebhookLogDtoMapper::toAdminResponse)
        .toList();

    final long total = webhookLogMapper.countAll(query.search(), query.status(), query.tenantKey());
    final int totalPages = (int) Math.ceil((double) total / query.size());

    return new WebhookLogDtos.PagedWebhookLogResponse(content, query.page(), query.size(), total, totalPages);
  }

  public WebhookLogDtos.AdminWebhookLogResponse getByIdForSubject(UUID id, String tenantKey, UUID userId) {
    final SubscriptionSubject subject = subscriptionSubjectResolver.resolveSubject(tenantKey, userId);
    final String subjectKey = subject.key();
    return webhookLogMapper.findById(id)
        .filter(log -> subjectKey.equals(log.getTenantKey()))
        .map(WebhookLogDtoMapper::toAdminResponse)
        .orElseThrow(() -> new ResourceNotFoundException("Webhook log not found with id: " + id));
  }

  @Transactional(readOnly = true)
  public WebhookLogDtos.PagedWebhookLogResponse listWebhookLogsForSubject(
      WebhookLogDtos.WebhookLogListQuery query, String tenantKey, UUID userId) {
    final SubscriptionSubject subject = subscriptionSubjectResolver.resolveSubject(tenantKey, userId);
    final String subjectKey = subject.key();
    final int offset = query.page() * query.size();

    final List<WebhookLogDtos.AdminWebhookLogResponse> content = webhookLogMapper
        .findAll(query.size(), offset, query.sortBy(), query.sortDir(), query.search(), query.status(), subjectKey)
        .stream()
        .map(WebhookLogDtoMapper::toAdminResponse)
        .toList();

    final long total = webhookLogMapper.countAll(query.search(), query.status(), subjectKey);
    final int totalPages = (int) Math.ceil((double) total / query.size());

    return new WebhookLogDtos.PagedWebhookLogResponse(content, query.page(), query.size(), total, totalPages);
  }
}
