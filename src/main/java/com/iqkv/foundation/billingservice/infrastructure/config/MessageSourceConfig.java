package com.iqkv.foundation.billingservice.infrastructure.config;

import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

/**
 * i18n configuration.
 *
 * <p>Locale is resolved from the {@code Accept-Language} HTTP header on every request.
 * Falls back to {@link Locale#ENGLISH} when the header is absent or the requested locale
 * has no matching message bundle.
 */
@Configuration
public class MessageSourceConfig implements WebMvcConfigurer {

  @Bean
  public MessageSource messageSource() {
    final var source = new ReloadableResourceBundleMessageSource();
    source.setBasename("classpath:i18n/messages");
    source.setDefaultEncoding("UTF-8");
    source.setCacheSeconds(3600);
    source.setFallbackToSystemLocale(false);
    return source;
  }

  @Bean
  public MessageSource validationMessageSource() {
    final var source = new ReloadableResourceBundleMessageSource();
    source.setBasename("classpath:i18n/ValidationMessages");
    source.setDefaultEncoding("UTF-8");
    source.setCacheSeconds(3600);
    source.setFallbackToSystemLocale(false);
    return source;
  }

  @Bean
  public LocalValidatorFactoryBean validator() {
    final var factoryBean = new LocalValidatorFactoryBean();
    factoryBean.setValidationMessageSource(validationMessageSource());
    return factoryBean;
  }

  /**
   * Resolves locale from the {@code Accept-Language} request header.
   * Defaults to English when the header is missing.
   */
  @Bean
  public LocaleResolver localeResolver() {
    final var resolver = new AcceptHeaderLocaleResolver();
    resolver.setDefaultLocale(Locale.ENGLISH);
    return resolver;
  }

  /**
   * Allows switching locale via a {@code lang} query parameter (e.g. {@code ?lang=fr}).
   * Useful for testing; production traffic should rely on the {@code Accept-Language} header.
   */
  @Bean
  public LocaleChangeInterceptor localeChangeInterceptor() {
    final var interceptor = new LocaleChangeInterceptor();
    interceptor.setParamName("lang");
    return interceptor;
  }

  @Override
  public void addInterceptors(final InterceptorRegistry registry) {
    registry.addInterceptor(localeChangeInterceptor());
  }
}
