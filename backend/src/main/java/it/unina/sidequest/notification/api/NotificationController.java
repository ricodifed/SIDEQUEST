package it.unina.sidequest.notification.api;

import it.unina.sidequest.auth.security.SessionUser;
import it.unina.sidequest.common.api.PageResponse;
import it.unina.sidequest.notification.service.NotificationService;
import it.unina.sidequest.notification.service.SseHub;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@Validated
@RequestMapping("/api/notifications")
@Tag(name = "Notifiche", description = "Notifiche persistite e stream in tempo reale (SSE)")
public class NotificationController {

    private final NotificationService service;
    private final SseHub hub;

    public NotificationController(NotificationService service, SseHub hub) {
        this.service = service;
        this.hub = hub;
    }

    /**
     * Stream Server-Sent Events. Il browser lo apre con {@code new EventSource('/api/notifications/stream')}:
     * essendo sulla stessa origine, il cookie di sessione viene inviato in automatico.
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Notifiche in tempo reale (text/event-stream, eventi 'ready' e 'notification')")
    public SseEmitter stream(@AuthenticationPrincipal SessionUser actor) {
        return hub.subscribe(actor.id());
    }

    @GetMapping
    @Operation(summary = "Le mie notifiche, dalla piu' recente")
    public PageResponse<NotificationView> list(@AuthenticationPrincipal SessionUser actor,
                                               @RequestParam(defaultValue = "0") @Min(0) @Max(PageResponse.MAX_PAGE) int page,
                                               @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(actor, PageRequest.of(page, size));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Numero di notifiche non lette")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal SessionUser actor) {
        return Map.of("unread", service.unreadCount(actor));
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Segna una notifica come letta")
    public NotificationView markRead(@AuthenticationPrincipal SessionUser actor, @PathVariable Long id) {
        return service.markRead(actor, id);
    }

    @PostMapping("/read-all")
    @Operation(summary = "Segna tutte le notifiche come lette")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal SessionUser actor) {
        return Map.of("updated", service.markAllRead(actor));
    }
}
