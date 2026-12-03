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

import com.iqkv.foundation.usage.spi.UsageReportedEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal ingest fallback for services that report usage over REST rather than the message bus.
 *
 * <p>Trusted like the bus: no authentication is required because the endpoint is reachable only on
 * the internal network, and the subject carried in the payload is trusted exactly as a bus-delivered
 * {@link UsageReportedEvent} is. Ingestion is idempotent on {@code eventId}; duplicate reports and
 * reports for unregistered metrics are accepted and dropped, so the producer sees a uniform 202.
 */
@RestController
@RequestMapping("/api/v1/billing/internal/usage")
@Tag(name = "Usage Ingest Internal", description = "Internal usage ingest fallback — no auth required")
public class UsageInternalRestResource {

  private final UsageIngestService usageIngestService;

  public UsageInternalRestResource(final UsageIngestService usageIngestService) {
    this.usageIngestService = usageIngestService;
  }

  @PostMapping("/report")
  @Operation(
      summary = "Report one usage statement",
      description = "Ingests a neutral UsageReportedEvent. Idempotent on eventId; duplicate or "
                    + "unregistered-metric reports are accepted and dropped. No authentication "
                    + "required — the endpoint is internal-network only and trusts the producer.")
  @ApiResponses({
      @ApiResponse(responseCode = "202", description = "Usage statement accepted")
  })
  public ResponseEntity<Void> report(@RequestBody final UsageReportedEvent event) {
    usageIngestService.ingest(event);
    return ResponseEntity.status(HttpStatus.ACCEPTED).build();
  }
}
