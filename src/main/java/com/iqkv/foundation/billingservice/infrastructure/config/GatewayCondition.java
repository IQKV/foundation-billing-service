package com.iqkv.foundation.billingservice.infrastructure.config;

import java.util.Map;

import com.iqkv.foundation.billingservice.gateway.GatewayType;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * Spring {@link Condition} that matches when the active payment gateway type equals
 * the value declared on {@link ConditionalOnGateway}.
 *
 * <p>Reads {@code iqkv.payment.gateway.type} from the environment.
 * Defaults to {@code STRIPE} when the property is absent.
 */
public class GatewayCondition implements Condition {

  @Override
  public boolean matches(final ConditionContext context, final AnnotatedTypeMetadata metadata) {
    final Map<String, Object> attributes =
        metadata.getAnnotationAttributes(ConditionalOnGateway.class.getName());
    if (attributes == null) {
      return false;
    }

    final GatewayType required = (GatewayType) attributes.get("value");
    final String configured = context.getEnvironment()
        .getProperty("iqkv.payment.gateway.type", GatewayType.STRIPE.name());

    return required != null && required.name().equalsIgnoreCase(configured);
  }
}
