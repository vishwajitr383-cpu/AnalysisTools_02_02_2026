package com.careerportal.app.service;

import com.careerportal.app.dto.NotificationResponse;
import com.careerportal.app.model.UserAccount;
import com.careerportal.app.model.UserNotification;
import com.careerportal.app.repository.UserNotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final UserNotificationRepository notifications;
    private final ApplicationEventPublisher events;

    public NotificationService(
            UserNotificationRepository notifications,
            ApplicationEventPublisher events
    ) {
        this.notifications = notifications;
        this.events = events;
    }

    @Transactional
    public void create(
            UserAccount user,
            String type,
            String title,
            String body,
            String payloadJson
    ) {
        notifications.save(new UserNotification(user, type, title, body, payloadJson));
        events.publishEvent(new NotificationCreatedEvent(
                user.getId(),
                user.getEmail(),
                title,
                body
        ));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(UUID userId) {
        return notifications.findAllByUserIdOrderByCreatedAtDesc(
                        userId,
                        PageRequest.of(0, 100)
                )
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return notifications.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markRead(UUID userId, UUID notificationId) {
        UserNotification notification = notifications.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        notification.markRead();
    }

    @Transactional
    public void clear(UUID userId) {
        notifications.deleteAllByUserId(userId);
    }

    @Transactional
    public void delete(UUID userId, UUID notificationId) {
        UserNotification notification = notifications.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found."));
        notifications.delete(notification);
    }
}
