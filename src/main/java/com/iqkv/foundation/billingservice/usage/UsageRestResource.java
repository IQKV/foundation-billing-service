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

import java.time.Instant;
import java.util.UUID;

import com.iqkv.foundation.billingservice.infrastructure.security.JwtClaimNames;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubject;
import com.iqkv.foundation.billingservice.subscription.SubscriptionSubjectResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Self-service and reporting surface over the current subject's resource consumption.
 *
 * <p>Resolves the subject the same way billing does (TENANT in multi-tenant mode, USER in
 * single-tenant mode) so consumption is attributed consistently with subscriptions.
 */
@RestController
@RequestMapping("/api/v1/billing/usage")
@Tag(name = "Usage", description = "Resource consumption metering for the current subject")
@SecurityRequirement(name = "bearerAuth")
@Validated
public class UsageRestResource {

  private final UsageQueryService usageQueryService;
  private final SubscriptionSubjectResolver subjectResolver;

  public UsageRestResource(final UsageQueryService usageQueryService,
                           final SubscriptionSubjectResolver subjectResolver) {
    this.usageQueryService = usageQueryService;
    this.subjectResolver = subjectResolver;
  }

  @GetMapping("/me")
  @PreAuthorize("hasAnyAuthority('TENANT_OWNER', 'ADMIN', 'MEMBER')")
  @Operation(
      summary = "Get current subject usage",
      description = "Returns the recorded running totals for every metric consumed by the current subject.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = true,
             description = "Tenant key propagated by the gateway")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Usage totals returned"),
      @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied", content = @Content)
  })
  public ResponseEntity<UsageDtos.SubjectUsageResponse> getMyUsage(
      @AuthenticationPrincipal final Jwt jwt) {
    return ResponseEntity.ok(usageQueryService.currentForSubject(resolveSubject(jwt)));
  }

  @GetMapping("/series")
  @PreAuthorize("hasAnyAuthority('TENANT_OWNER', 'ADMIN', 'MEMBER')")
  @Operation(
      summary = "Get usage time series",
      description = "Returns a metric's usage over time, bucketed by hour, day, week or month. "
                    + "Counters are summed per bucket; gauges take the peak level in the bucket.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = true,
             description = "Tenant key propagated by the gateway")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Series returned"),
      @ApiResponse(responseCode = "400", description = "Unknown metric or invalid bucket", content = @Content),
      @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied", content = @Content)
  })
  public ResponseEntity<UsageDtos.UsageSeriesResponse> getSeries(
      @Parameter(description = "Registered metric key, e.g. catalog.storage.bytes")
      @RequestParam final String metric,
      @Parameter(description = "Range start (ISO-8601); defaults to 30 days before 'to'")
      @RequestParam(required = false) final Instant from,
      @Parameter(description = "Range end (ISO-8601); defaults to now")
      @RequestParam(required = false) final Instant to,
      @Parameter(description = "Bucket size: hour | day | week | month; defaults to day")
      @RequestParam(required = false) final String bucket,
      @AuthenticationPrincipal final Jwt jwt) {
    return ResponseEntity.ok(usageQueryService.series(resolveSubject(jwt), metric, from, to, bucket));
  }

  @GetMapping("/report")
  @PreAuthorize("hasAnyAuthority('TENANT_OWNER', 'ADMIN')")
  @Operation(
      summary = "Get subject consumption report",
      description = "Returns a paginated consumption report for the current subject, optionally "
                    + "filtered to a single metric.")
  @Parameter(name = "X-Tenant-ID", in = ParameterIn.HEADER, required = true,
             description = "Tenant key propagated by the gateway")
  @ApiResponses({
      @ApiResponse(responseCode = "200", description = "Report returned"),
      @ApiResponse(responseCode = "401", description = "Unauthorized", content = @Content),
      @ApiResponse(responseCode = "403", description = "Access denied", content = @Content)
  })
  public ResponseEntity<UsageDtos.PagedUsageReportResponse> getReport(
      @ModelAttribute final UsageDtos.UsageReportQuery query,
      @AuthenticationPrincipal final Jwt jwt) {
    return ResponseEntity.ok(usageQueryService.report(resolveSubject(jwt), query));
  }

  private SubscriptionSubject resolveSubject(final Jwt jwt) {
    final String tenantKey = jwt.getClaimAsString(JwtClaimNames.TENANT_ID);
    final UUID userId = UUID.fromString(jwt.getClaimAsString(JwtClaimNames.USER_ID));
    return subjectResolver.resolveSubject(tenantKey, userId);
  }
}
