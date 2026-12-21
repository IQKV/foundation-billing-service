package com.iqkv.foundation.billingservice.settings;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BillingSettingsMapper {

  void insert(BillingSettings settings);

  Optional<BillingSettings> findByTenantKey(String tenantKey);

  Optional<BillingSettings> findByExternalCustomerId(String externalCustomerId);

  boolean existsByTenantKey(String tenantKey);

  void updateExternalCustomerId(@Param("tenantKey") String tenantKey,
                                @Param("externalCustomerId") String externalCustomerId);

  void update(BillingSettings settings);

  int deleteByTenantKey(String tenantKey);

  int clearProfileOwnerById(@Param("profileOwnerId") java.util.UUID profileOwnerId);
}
