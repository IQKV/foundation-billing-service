package com.iqkv.foundation.billingservice.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.RestClient;

@Configuration
@ConditionalOnGateway(com.iqkv.foundation.billingservice.gateway.GatewayType.LEMON_SQUEEZY)
public class LemonSqueezyRestClientConfig {

  private static final String BASE_URL = "https://api.lemonsqueezy.com/v1";

  @Bean("lemonSqueezyRestClient")
  public RestClient lemonSqueezyRestClient(final LemonSqueezyConfigurationProperties props) {
    return RestClient.builder()
        .baseUrl(BASE_URL)
        .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.apiKey())
        .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.api+json")
        .defaultHeader(HttpHeaders.CONTENT_TYPE, "application/vnd.api+json")
        .build();
  }
}
