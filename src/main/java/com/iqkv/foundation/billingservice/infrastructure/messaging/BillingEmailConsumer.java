package com.iqkv.foundation.billingservice.infrastructure.messaging;

import com.iqkv.foundation.billingservice.infrastructure.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes billing notification events from {@code iqkv.billing.notifications} and
 * dispatches them to {@link EmailService} for delivery.
 *
 * <p>Exceptions are swallowed here — failed messages are routed to the DLQ automatically
 * via the {@code x-dead-letter-exchange} queue argument, so rethrowing would cause
 * infinite redelivery before the TTL expires.
 */
@Component
public class BillingEmailConsumer {

  private static final Logger log = LoggerFactory.getLogger(BillingEmailConsumer.class);

  private final EmailService emailService;

  public BillingEmailConsumer(final EmailService emailService) {
    this.emailService = emailService;
  }

  @RabbitListener(queues = RabbitMQConfig.NOTIFICATIONS_QUEUE)
  public void handleNotification(final NotificationEvent event) {
    try {
      emailService.send(event);
    } catch (final Exception e) {
      // Do NOT rethrow — failed messages route to DLQ via x-dead-letter-exchange
      log.error("Failed to process billing notification: type={} recipient={}",
          event.getType(), event.getRecipientEmail(), e);
    }
  }
}
