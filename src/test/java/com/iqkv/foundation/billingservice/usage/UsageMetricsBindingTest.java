package com.iqkv.foundation.billingservice.usage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * Guards the usage metric catalog binding.
 *
 * <p>Metric keys contain dots (e.g. {@code platform.members}); an unquoted dotted YAML key is split
 * into nested properties by Spring and the whole {@code metrics} map silently binds empty, so
 * {@link UsageMetricSeeder} seeds nothing. Each such key MUST be bracket-quoted
 * ({@code "[platform.members]"}). This test binds the real base configuration to catch a regression.
 */
@DisplayName("Usage metric catalog binding")
class UsageMetricsBindingTest {

  @Test
  @DisplayName("Binds every dotted metric key declared in the base configuration")
  void bindsDottedMetricKeys() throws IOException {
    final String location = "application.yml";
    final List<PropertySource<?>> sources =
        new YamlPropertySourceLoader().load(location, new ClassPathResource(location));
    final Binder binder = new Binder(ConfigurationPropertySources.from(sources));
    final UsageConfigurationProperties props =
        binder.bind("iqkv.usage", Bindable.of(UsageConfigurationProperties.class)).get();

    assertThat(props.metrics()).containsKey("platform.members");
    assertThat(props.metrics().get("platform.members").provider()).isEqualTo("iam");
  }
}
