package it.unina.sidequest.notification.domain;

import it.unina.sidequest.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

/**
 * Notifica persistita: viene inviata in tempo reale via SSE e resta consultabile via REST.
 * I riferimenti a missione e partecipazione sono id semplici, cosi' la notifica sopravvive
 * anche se l'oggetto cambia stato.
 */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Column(nullable = false, length = 300)
    private String message;

    @Column(name = "mission_id")
    private Long missionId;

    @Column(name = "participation_id")
    private Long participationId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected Notification() {
    }

    public Notification(User recipient, NotificationType type, String message,
                        Long missionId, Long participationId, Instant now) {
        this.recipient = Objects.requireNonNull(recipient, "recipient");
        this.type = Objects.requireNonNull(type, "type");
        if (message == null || message.isBlank() || message.length() > 300) {
            throw new IllegalArgumentException("message must be 1-300 characters");
        }
        this.message = message;
        this.missionId = missionId;
        this.participationId = participationId;
        this.createdAt = Objects.requireNonNull(now, "now");
    }

    /** Idempotente: segnare due volte come letta non cambia l'istante di lettura. */
    public void markRead(Instant now) {
        if (readAt == null) {
            readAt = now;
        }
    }

    public boolean isRead() {
        return readAt != null;
    }

    public boolean isAddressedTo(Long userId) {
        return userId != null && userId.equals(recipient.getId());
    }

    public Long getId() { return id; }
    public User getRecipient() { return recipient; }
    public NotificationType getType() { return type; }
    public String getMessage() { return message; }
    public Long getMissionId() { return missionId; }
    public Long getParticipationId() { return participationId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReadAt() { return readAt; }
}
