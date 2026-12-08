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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.iqkv.foundation.billingservice.infrastructure.persistence.PlanMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("PlanCatalogService Unit Tests")
class PlanCatalogServiceTest {

  @Mock
  private PlanMapper planMapper;

  @Mock
  private PlanFeatureRegistry planFeatureRegistry;

  @InjectMocks
  private PlanCatalogService planCatalogService;

  @Test
  @DisplayName("Should list all plans including inactive")
  void shouldListAllPlans() {
    final Plan p = samplePlan("a", true);
    when(planMapper.findAll()).thenReturn(List.of(p));

    assertThat(planCatalogService.listAllPlans()).containsExactly(p);
  }

  @Test
  @DisplayName("Should list active plans as PublicPlanEntry with typed entitlement from registry")
  void shouldListActivePlanEntries() {
    final Plan p = samplePlan("pro-monthly", true);
    final PlanEntitlement entitlement = new PlanEntitlement(50, 0, Collections.emptyMap(), "FLAT", Collections.emptyMap());
    when(planMapper.findAllActive()).thenReturn(List.of(p));
    when(planFeatureRegistry.resolveEntitlement("pro-monthly")).thenReturn(entitlement);
    when(planFeatureRegistry.pricingModelForPlan("pro-monthly")).thenReturn(PricingModel.FLAT);

    final List<PublicPlanEntry> entries = planCatalogService.listActivePlanEntries();

    assertThat(entries).hasSize(1);
    final PublicPlanEntry entry = entries.get(0);
    assertThat(entry.planCode()).isEqualTo("pro-monthly");
    assertThat(entry.entitlement()).isEqualTo(entitlement);
    assertThat(entry.pricingModel()).isEqualTo(PricingModel.FLAT);
    // gateway IDs must not be present — PublicPlanEntry has no such fields
    assertThat(entry.getClass().getDeclaredFields())
        .noneMatch(f -> f.getName().contains("external") || f.getName().contains("gateway"));
  }

  @Test
  @DisplayName("Should return single plan as PublicPlanEntry")
  void shouldGetPlanEntryOrThrow() {
    final Plan p = samplePlan("basic-monthly", true);
    final PlanEntitlement entitlement = new PlanEntitlement(5, 3, Collections.emptyMap(), "FLAT", Collections.emptyMap());
    when(planMapper.findByPlanCode("basic-monthly")).thenReturn(Optional.of(p));
    when(planFeatureRegistry.resolveEntitlement("basic-monthly")).thenReturn(entitlement);
    when(planFeatureRegistry.pricingModelForPlan("basic-monthly")).thenReturn(PricingModel.FLAT);

    final PublicPlanEntry entry = planCatalogService.getPlanEntryOrThrow("basic-monthly");

    assertThat(entry.planCode()).isEqualTo("basic-monthly");
    assertThat(entry.entitlement().maxUsers()).isEqualTo(5);
    assertThat(entry.entitlement().maxProjects()).isEqualTo(3);
  }

  @Test
  @DisplayName("Should deactivate plan")
  void shouldDeactivate() {
    final Plan existing = samplePlan("p1", true);
    when(planMapper.findByPlanCode("p1")).thenReturn(Optional.of(existing));

    planCatalogService.deactivatePlan("p1");

    assertThat(existing.getActive()).isFalse();
    verify(planMapper).update(existing);
  }

  private static Plan samplePlan(final String code, final boolean active) {
    final var p = new Plan();
    p.setId(UUID.randomUUID());
    p.setPlanCode(code);
    p.setDisplayName("Display " + code);
    p.setBillingPeriod("MONTHLY");
    p.setPriceMinor(100);
    p.setCurrency("USD");
    p.setScope("TENANT");
    p.setActive(active);
    p.setCreatedAt(LocalDateTime.now());
    p.setUpdatedAt(LocalDateTime.now());
    return p;
  }
}
