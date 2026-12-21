package com.iqkv.foundation.billingservice.webhook;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface WebhookLogMapper {

  int insert(WebhookLog log);

  int insertIfNotExists(WebhookLog log);

  boolean existsByExternalEventId(String externalEventId);

  void updateStatus(@Param("externalEventId") String externalEventId,
                    @Param("status") String status,
                    @Param("errorMessage") String errorMessage,
                    @Param("processedAt") Instant processedAt);

  Optional<WebhookLog> findById(@Param("id") UUID id);

  List<WebhookLog> findAll(@Param("limit") int limit,
                           @Param("offset") int offset,
                           @Param("sortBy") String sortBy,
                           @Param("sortDir") String sortDir,
                           @Param("search") String search,
                           @Param("status") String status,
                           @Param("tenantKey") String tenantKey);

  long countAll(@Param("search") String search,
                @Param("status") String status,
                @Param("tenantKey") String tenantKey);
}
