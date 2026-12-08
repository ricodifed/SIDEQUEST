package it.unina.sidequest.notification.service;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.ApiException;
import it.unina.sidequest.common.api.PageResponse;
import it.unina.sidequest.notification.api.NotificationView;
import it.unina.sidequest.notification.domain.Notification;
import it.unina.sidequest.notification.domain.NotificationType;
import it.unina.sidequest.notification.repository.NotificationRepository;
import it.unina.sidequest.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;

/**
 * Crea, legge e segna come lette le notifiche (R06). Ogni notifica viene prima salvata e
 * poi, a transazione confermata, inviata in tempo reale alle connessioni SSE del destinatario.
 */
@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final UserRepository users;
    private final SseHub hub;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, UserRepository users, SseHub hub, Clock clock) {
        this.notifications = notifications;
        this.users = users;
        this.hub = hub;
        this.clock = clock;
    }

    @Transactional
    public void notify(Long recipientId, NotificationType type, String message, Long missionId, Long participationId) {
        Notification saved = notifications.save(new Notification(users.getReferenceById(recipientId), type,
                truncate(message), missionId, participationId, clock.instant()));
        NotificationView view = NotificationView.of(saved);
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    hub.send(recipientId, view);
                }
            });
        } else {
            hub.send(recipientId, view);
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationView> list(SessionUser actor, Pageable pageable) {
        Page<Notification> page = notifications.findByRecipientIdOrderByCreatedAtDesc(actor.id(), pageable);
        return new PageResponse<>(page.map(NotificationView::of).getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public long unreadCount(SessionUser actor) {
        return notifications.countByRecipientIdAndReadAtIsNull(actor.id());
    }

    /** Solo il destinatario: per chiunque altro la notifica "non esiste" (404, non 403). */
    @Transactional
    public NotificationView markRead(SessionUser actor, Long notificationId) {
        Notification n = notifications.findById(notificationId)
                .filter(x -> x.isAddressedTo(actor.id()))
                .orElseThrow(() -> ApiException.notFound("Notifica"));
        n.markRead(clock.instant());
        return NotificationView.of(n);
    }

    @Transactional
    public int markAllRead(SessionUser actor) {
        return notifications.markAllRead(actor.id(), clock.instant());
    }

    private static String truncate(String message) {
        return message.length() <= 300 ? message : message.substring(0, 297) + "...";
    }
}
