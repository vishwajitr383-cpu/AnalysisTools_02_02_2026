package com.careerportal.app.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.mail.MailException;

@Component
public class NotificationEmailListener {
    private static final Logger LOGGER = LoggerFactory.getLogger(NotificationEmailListener.class);
    private final EmailDeliveryService emailDelivery;

    public NotificationEmailListener(EmailDeliveryService emailDelivery) {
        this.emailDelivery = emailDelivery;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendEmail(NotificationCreatedEvent event) {
        if (!emailDelivery.isConfigured()) return;
        try {
            emailDelivery.sendNotification(event.email(), event.title(), event.body());
        } catch (MailException exception) {
            LOGGER.warn(
                    "Could not dispatch notification email for user {} ({})",
                    event.userId(),
                    exception.getClass().getSimpleName()
            );
        }
    }
}
