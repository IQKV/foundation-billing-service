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
 * <p>Metric keys contain dots (e.g. {@code catalog.storage.bytes}, {@code salesroom.boards}); an
 * unquoted dotted YAML key is split into nested properties by Spring and the whole {@code metrics}
 * map silently binds empty, so {@link UsageMetricSeeder} seeds nothing. Each such key MUST be
 * bracket-quoted ({@code "[catalog.storage.bytes]"}). This test binds the real base configuration
 * to catch a regression.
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

    assertThat(props.metrics()).containsKeys(
        "platform.members", "catalog.storage.bytes", "catalog.objects",
        "catalog.venues", "salesroom.boards");
    assertThat(props.metrics().get("salesroom.boards").provider()).isEqualTo("salesroom");
  }
}
