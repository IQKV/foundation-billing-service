package com.iqkv.foundation.billingservice.infrastructure.config;

import com.iqkv.foundation.audit.spi.context.AuditContextInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC configuration for the Billing service.
 * Registers interceptors for audit context propagation and other cross-cutting concerns.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

  @Override
  public void addInterceptors(final InterceptorRegistry registry) {
    registry.addInterceptor(new AuditContextInterceptor());
  }
}
