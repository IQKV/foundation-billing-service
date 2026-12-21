package com.iqkv.foundation.billingservice.plan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlanMapper {

  /**
   * Returns the plan with the given ID, or empty if not found.
   */
  Optional<Plan> findById(UUID id);

  /**
   * Returns the plan with the given plan code, or empty if not found.
   */
  Optional<Plan> findByPlanCode(String planCode);

  /**
   * Returns the plan whose {@code external_price_id} matches the given value, or empty if not found.
   * Used to resolve a Stripe price ID back to the internal plan catalog entry.
   */
  Optional<Plan> findByExternalPriceId(String externalPriceId);

  /**
   * Returns all active plans ({@code active = true}), ordered by {@code plan_code ASC}.
   */
  List<Plan> findAllActive();

  /**
   * Returns all plans in the catalog (including inactive), ordered by {@code plan_code ASC}.
   */
  List<Plan> findAll();

  /**
   * Inserts a new plan into the catalog.
   */
  void insert(Plan plan);

  /**
   * Updates mutable fields of an existing plan identified by {@code plan_code}.
   */
  void update(Plan plan);

  /**
   * Deletes the plan with the given plan code.
   */
  void deleteByPlanCode(String planCode);
}
