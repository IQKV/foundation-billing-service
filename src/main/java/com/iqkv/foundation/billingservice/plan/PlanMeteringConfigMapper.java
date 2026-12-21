package com.iqkv.foundation.billingservice.plan;

import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PlanMeteringConfigMapper {
  Optional<PlanMeteringConfig> findByPlanId(UUID planId);

  void insert(PlanMeteringConfig config);

  void update(PlanMeteringConfig config);

  void deleteByPlanId(UUID planId);
}
