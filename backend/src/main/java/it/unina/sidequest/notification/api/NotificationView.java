package it.unina.sidequest.notification.api;

import it.unina.sidequest.notification.domain.Notification;
import it.unina.sidequest.notification.domain.NotificationType;

import java.time.Instant;

/** Notifica come la vede il destinatario, sia via REST sia nello stream SSE. */
public record NotificationView(Long id, NotificationType type, String message, Long missionId,
                               Long participationId, Instant createdAt, boolean read) {

    public static NotificationView of(Notification n) {
        return new NotificationView(n.getId(), n.getType(), n.getMessage(), n.getMissionId(),
                n.getParticipationId(), n.getCreatedAt(), n.isRead());
    }
}
