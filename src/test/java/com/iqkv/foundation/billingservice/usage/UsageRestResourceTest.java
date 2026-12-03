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

package com.iqkv.foundation.billingservice.usage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import com.iqkv.foundation.billingservice.infrastructure.security.JwtClaimNames;
import com.iqkv.foundation.billingservice.subscription.SubjectType;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubject;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubjectResolver;
import com.iqkv.foundation.usage.spi.MetricKeys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

@ExtendWith(MockitoExtension.class)
@DisplayName("UsageRestResource Authorization Tests")
class UsageRestResourceTest {

  private static final String TENANT_KEY = "tenant12";

  @Mock
  private UsageQueryService usageQueryService;

  @Mock
  private SubscriptionSubjectResolver subjectResolver;

  @Mock
  private Jwt jwt;

  private final UUID userId = UUID.randomUUID();
  private UsageRestResource resource;

  @BeforeEach
  void setUp() {
    resource = new UsageRestResource(usageQueryService, subjectResolver);
    when(jwt.getClaimAsString(JwtClaimNames.TENANT_ID)).thenReturn(TENANT_KEY);
    when(jwt.getClaimAsString(JwtClaimNames.USER_ID)).thenReturn(userId.toString());
  }

  @Test
  @DisplayName("Should resolve the subject from the JWT and return its usage")
  void shouldReturnUsageForResolvedSubject() {
    // Arrange
    final var subject = new SubscriptionSubject(SubjectType.TENANT, TENANT_KEY);
    final var response = new UsageDtos.SubjectUsageResponse(
        "TENANT", TENANT_KEY, List.of(new UsageDtos.UsageEntry(MetricKeys.CATALOG_OBJECTS, "COUNT", 3L, null)));
    when(subjectResolver.resolveSubject(TENANT_KEY, userId)).thenReturn(subject);
    when(usageQueryService.currentForSubject(subject)).thenReturn(response);

    // Act
    final var result = resource.getMyUsage(jwt);

    // Assert
    assertThat(result.getBody()).isEqualTo(response);
    verify(subjectResolver).resolveSubject(TENANT_KEY, userId);
  }

  @Test
  @DisplayName("Should attribute usage to the USER subject in single-tenant mode")
  void shouldAttributeUsageToUserSubject() {
    // Arrange
    final var userSubject = new SubscriptionSubject(SubjectType.USER, userId.toString());
    final var response = new UsageDtos.SubjectUsageResponse("USER", userId.toString(), List.of());
    when(subjectResolver.resolveSubject(TENANT_KEY, userId)).thenReturn(userSubject);
    when(usageQueryService.currentForSubject(userSubject)).thenReturn(response);

    // Act
    final var result = resource.getMyUsage(jwt);

    // Assert
    assertThat(result.getBody().subjectType()).isEqualTo("USER");
    verify(usageQueryService).currentForSubject(userSubject);
  }

  @Test
  @DisplayName("Should pass the metric and range through to the series query")
  void shouldReturnSeriesForResolvedSubject() {
    // Arrange
    final var subject = new SubscriptionSubject(SubjectType.TENANT, TENANT_KEY);
    final var response = new UsageDtos.UsageSeriesResponse(
        "TENANT", TENANT_KEY, MetricKeys.CATALOG_OBJECTS, "COUNT", List.of());
    when(subjectResolver.resolveSubject(TENANT_KEY, userId)).thenReturn(subject);
    when(usageQueryService.series(subject, MetricKeys.CATALOG_OBJECTS, null, null, "day")).thenReturn(response);

    // Act
    final var result = resource.getSeries(MetricKeys.CATALOG_OBJECTS, null, null, "day", jwt);

    // Assert
    assertThat(result.getBody()).isEqualTo(response);
  }

  @Test
  @DisplayName("Should return the paged report for the resolved subject")
  void shouldReturnReportForResolvedSubject() {
    // Arrange
    final var subject = new SubscriptionSubject(SubjectType.TENANT, TENANT_KEY);
    final var query = new UsageDtos.UsageReportQuery(null, null, null);
    final var response = new UsageDtos.PagedUsageReportResponse(List.of(), 0, 20, 0L, 0);
    when(subjectResolver.resolveSubject(TENANT_KEY, userId)).thenReturn(subject);
    when(usageQueryService.report(subject, query)).thenReturn(response);

    // Act
    final var result = resource.getReport(query, jwt);

    // Assert
    assertThat(result.getBody()).isEqualTo(response);
  }
}
