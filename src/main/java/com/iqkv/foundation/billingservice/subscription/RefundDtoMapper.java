package com.iqkv.foundation.billingservice.subscription;

/**
 * Maps {@link Refund} domain objects to API response DTOs.
 */
public final class RefundDtoMapper {

  private RefundDtoMapper() {
  }

  /**
   * Maps a {@link Refund} to the rich {@link SubscriptionDtos.AdminRefundResponse}.
   * Used by {@code RefundAdminRestResource} (PLATFORM_ADMIN surface).
   */
  public static SubscriptionDtos.AdminRefundResponse toAdminResponse(final Refund refund) {
    return new SubscriptionDtos.AdminRefundResponse(
        refund.getId(),
        refund.getTenantKey(),
        refund.getExternalRefundId(),
        refund.getExternalPaymentId(),
        refund.getExternalCustomerId(),
        refund.getAmount(),
        refund.getCurrency(),
        refund.getStatus(),
        refund.getOccurredAt(),
        refund.getGatewayType(),
        refund.getSubjectType(),
        refund.getSubjectKey(),
        refund.getCreatedAt(),
        refund.getUpdatedAt()
    );
  }
}
