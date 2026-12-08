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

package com.iqkv.foundation.billingservice.plan;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;

import com.iqkv.foundation.billingservice.infrastructure.config.BillingConfigurationProperties;
import com.iqkv.foundation.billingservice.infrastructure.config.ProductSchema;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * Guards the plan catalog's {@code entitlement.meters} binding.
 *
 * <p>Metric keys contain dots (e.g. {@code catalog.storage.bytes}, {@code salesroom.boards}); an
 * unquoted dotted YAML key is split into nested properties by Spring and the meter silently fails
 * to bind. Each such key MUST be bracket-quoted ({@code "[catalog.storage.bytes]"}). This test
 * binds the real profile YAML to catch a regression.
 */
@DisplayName("Plan catalog meters binding")
class PlanCatalogMetersBindingTest {

  private BillingConfigurationProperties bindProfile(final String profile) throws IOException {
    final String location = "application-" + profile + ".yml";
    final List<PropertySource<?>> sources =
        new YamlPropertySourceLoader().load(location, new ClassPathResource(location));
    final Binder binder = new Binder(ConfigurationPropertySources.from(sources));
    return binder.bind("iqkv.billing", Bindable.of(BillingConfigurationProperties.class)).get();
  }

  @Test
  @DisplayName("Binds dotted meter keys declared in the SIT catalog")
  void bindsDottedMeterKeysFromSitCatalog() throws IOException {
    final BillingConfigurationProperties props = bindProfile("sit");
    final ProductSchema basic = props.planCatalog().products().get("basic-monthly");

    assertThat(basic).isNotNull();
    assertThat(basic.entitlement().meters())
        .containsKeys("catalog.storage.bytes", "salesroom.boards");
    assertThat(basic.entitlement().meters().get("salesroom.boards").unit()).isEqualTo("COUNT");
    assertThat(basic.entitlement().meters().get("salesroom.boards").limit()).isEqualTo(10L);
  }
}
