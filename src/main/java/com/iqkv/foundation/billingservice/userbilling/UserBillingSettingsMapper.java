package com.iqkv.foundation.billingservice.userbilling;

import java.util.Optional;
import java.util.UUID;

import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserBillingSettingsMapper {

  /**
   * Returns the billing settings for the given user ID, or empty if not found.
   */
  Optional<UserBillingSettings> findByUserId(UUID userId);

  /**
   * Returns the billing settings for the given external customer ID, or empty if not found.
   */
  Optional<UserBillingSettings> findByExternalCustomerId(String externalCustomerId);

  /**
   * Returns true if billing settings exist for the given user ID.
   */
  boolean existsByUserId(UUID userId);

  /**
   * Inserts a new user billing settings record.
   */
  void insert(UserBillingSettings settings);

  /**
   * Updates mutable fields of an existing user billing settings record identified by {@code user_id}.
   */
  void update(UserBillingSettings settings);
}
