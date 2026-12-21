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
 * <p>Metric keys contain dots (e.g. {@code platform.members}); an unquoted dotted YAML key is split
 * into nested properties by Spring and the meter silently fails to bind. Each such key MUST be
 * bracket-quoted ({@code "[platform.members]"}). This test binds the real profile YAML to catch a
 * regression.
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
  @DisplayName("Binds dotted meter keys declared in the UAT catalog")
  void bindsDottedMeterKeysFromUatCatalog() throws IOException {
    final BillingConfigurationProperties props = bindProfile("uat");
    final ProductSchema basic = props.planCatalog().products().get("basic-monthly");

    assertThat(basic).isNotNull();
    assertThat(basic.entitlement().meters()).containsKey("platform.members");
    assertThat(basic.entitlement().meters().get("platform.members").unit()).isEqualTo("COUNT");
    assertThat(basic.entitlement().meters().get("platform.members").limit()).isEqualTo(5L);
  }
}
