package com.iqkv.foundation.billingservice.infrastructure.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import com.iqkv.foundation.billingservice.gateway.GatewayType;
import com.iqkv.foundation.billingservice.gateway.port.PaymentGatewayPort;
import com.iqkv.foundation.billingservice.plan.Plan;
import com.iqkv.foundation.billingservice.plan.PlanMapper;
import com.iqkv.foundation.billingservice.plan.PlanMeteringConfigMapper;
import com.iqkv.foundation.billingservice.shared.exception.PaymentGatewayException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.transaction.PlatformTransactionManager;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(MockitoExtension.class)
@DisplayName("BillingSeedRunner Unit Tests")
class BillingSeedRunnerTest {

  @Mock
  private PaymentGatewayPort paymentGatewayPort;

  @Mock
  private PlanMapper planMapper;

  @Mock
  private PlanMeteringConfigMapper planMeteringConfigMapper;

  @Mock
  private PlatformTransactionManager transactionManager;

  @Test
  @DisplayName("Should keep seeding remaining products when one gateway sync fails")
  void shouldContinueSeedingAfterGatewaySyncFailure() throws Exception {
    // Arrange — a new plan per product, and the gateway blows up only for plan-a
    when(paymentGatewayPort.getGatewayType()).thenReturn(GatewayType.STRIPE);
    when(planMapper.findByPlanCode(any())).thenReturn(Optional.empty());
    when(paymentGatewayPort.syncProduct(argThat(plan -> "plan-a".equals(plan.getPlanCode()))))
        .thenThrow(new PaymentGatewayException("gateway down"));

    final BillingSeedRunner runner = newRunner(schema("plan-a"), schema("plan-b"));

    // Act — the run must swallow the plan-a failure and continue
    runner.run(new DefaultApplicationArguments(new String[0]));

    // Assert — both plans were inserted, both gateway syncs were attempted
    verify(planMapper, times(2)).insert(any(Plan.class));
    verify(paymentGatewayPort).syncProduct(argThat(plan -> "plan-a".equals(plan.getPlanCode())));
    verify(paymentGatewayPort).syncProduct(argThat(plan -> "plan-b".equals(plan.getPlanCode())));
  }

  @Test
  @DisplayName("Should persist external ids set by the gateway adapter")
  void shouldPersistExternalIdsReturnedByGateway() throws Exception {
    // Arrange — the adapter resolves and mutates the plan's external ids in place
    when(paymentGatewayPort.getGatewayType()).thenReturn(GatewayType.STRIPE);
    when(planMapper.findByPlanCode(any())).thenReturn(Optional.empty());
    doAnswer(invocation -> {
      final Plan plan = invocation.getArgument(0);
      plan.setExternalProductId("prod_123");
      plan.setExternalPriceId("price_123");
      return "price_123";
    }).when(paymentGatewayPort).syncProduct(any());

    // Act
    newRunner(schema("plan-a")).run(new DefaultApplicationArguments(new String[0]));

    // Assert — the adapter's ids are written back to the catalog
    verify(planMapper).insert(any(Plan.class));
    verify(planMapper).update(argThat(plan -> "prod_123".equals(plan.getExternalProductId())
        && "price_123".equals(plan.getExternalPriceId())));
  }

  private BillingSeedRunner newRunner(final ProductSchema... schemas) {
    final Map<String, ProductSchema> products = new LinkedHashMap<>();
    for (final ProductSchema schema : schemas) {
      products.put(schema.planCode(), schema);
    }
    final BillingConfigurationProperties props = new BillingConfigurationProperties(
        null, new BillingConfigurationProperties.PlanCatalogProperties(products), 15, 5);
    return new BillingSeedRunner(props, paymentGatewayPort, planMapper,
        planMeteringConfigMapper, JsonMapper.builder().build(), transactionManager);
  }

  private static ProductSchema schema(final String planCode) {
    return new ProductSchema(planCode, "Display " + planCode, null, "MONTHLY", 1000, "USD",
        null, "TENANT", true, 0, null, null, null);
  }
}
