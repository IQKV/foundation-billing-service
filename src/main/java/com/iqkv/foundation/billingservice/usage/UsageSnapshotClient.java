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

import java.util.Optional;

import com.iqkv.foundation.usage.spi.UsageSnapshotProvider;
import com.iqkv.foundation.usage.spi.UsageSnapshotRequest;
import com.iqkv.foundation.usage.spi.UsageSnapshotResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Pulls authoritative metric levels from a domain service over the {@link UsageSnapshotProvider}
 * contract.
 *
 * <p>Resolves the provider's base URL and API prefix from {@code iqkv.usage.providers} and calls
 * {@code {base-url}{prefix}{PATH}} with the snapshot request. A provider that is unconfigured or
 * unreachable yields {@link Optional#empty()} — reconciliation is best-effort and must not fail the
 * scheduled pass.
 */
@Component
public class UsageSnapshotClient {

  private static final Logger log = LoggerFactory.getLogger(UsageSnapshotClient.class);

  private final RestClient restClient;
  private final UsageConfigurationProperties usageProps;

  public UsageSnapshotClient(final UsageConfigurationProperties usageProps) {
    this.restClient = RestClient.builder().build();
    this.usageProps = usageProps;
  }

  /**
   * Requests the authoritative levels a provider can report for the given subject and metrics.
   *
   * @param provider the provider name, keyed in {@code iqkv.usage.providers}
   * @param request  the subject and metric keys to reconcile
   * @return the reported levels, or empty when the provider is unconfigured or unreachable
   */
  public Optional<UsageSnapshotResponse> fetch(final String provider, final UsageSnapshotRequest request) {
    final UsageConfigurationProperties.ProviderEndpoint endpoint = usageProps.providers().get(provider);
    if (endpoint == null) {
      log.warn("No endpoint configured for usage provider '{}', skipping reconciliation", provider);
      return Optional.empty();
    }

    final String url = endpoint.baseUrl() + endpoint.prefix() + UsageSnapshotProvider.PATH;
    log.debug("Requesting usage snapshot from provider '{}' for subject={}/{} metrics={} url={}",
        provider, request.subjectType(), request.subjectKey(), request.metrics(), url);
    try {
      final UsageSnapshotResponse response = restClient.post()
          .uri(url)
          .contentType(MediaType.APPLICATION_JSON)
          .body(request)
          .retrieve()
          .body(UsageSnapshotResponse.class);
      log.debug("Provider '{}' returned {} snapshot(s) for subject={}/{}",
          provider, response == null ? 0 : response.snapshots().size(),
          request.subjectType(), request.subjectKey());
      return Optional.ofNullable(response);
    } catch (final RestClientException e) {
      log.warn("Usage snapshot request to provider '{}' failed for subject={}/{} url={}: {}",
          provider, request.subjectType(), request.subjectKey(), url, e.getMessage());
      return Optional.empty();
    }
  }
}
