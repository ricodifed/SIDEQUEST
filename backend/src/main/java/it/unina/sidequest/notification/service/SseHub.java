package it.unina.sidequest.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Connessioni SSE aperte, per utente (un utente puo' avere piu' schede o dispositivi).
 * Le notifiche restano comunque salvate nel database: chi non e' connesso le ritrova
 * via REST, e il client le ricarica a ogni (ri)connessione.
 */
@Component
public class SseHub {

    private static final Logger log = LoggerFactory.getLogger(SseHub.class);

    private final Map<Long, Set<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final long timeoutMs;

    public SseHub(@Value("${sidequest.notifications.sse-timeout-ms:1800000}") long timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public SseEmitter subscribe(Long userId) {
        SseEmitter emitter = new SseEmitter(timeoutMs);
        // Tutto dentro compute: se intanto si chiude l'ultima connessione, remove() non puo' scartare
        // l'insieme a cui si sta aggiungendo questa.
        emitters.compute(userId, (id, open) -> {
            Set<SseEmitter> set = open == null ? ConcurrentHashMap.newKeySet() : open;
            set.add(emitter);
            return set;
        });
        Runnable remove = () -> remove(userId, emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        // Primo evento: il client sa di essere connesso e ricarica le notifiche perse.
        send(userId, emitter, SseEmitter.event().name("ready").data("ok"));
        return emitter;
    }

    public void send(Long userId, Object payload) {
        Set<SseEmitter> targets = emitters.getOrDefault(userId, Set.of());
        for (SseEmitter emitter : targets) {
            send(userId, emitter, SseEmitter.event().name("notification").data(payload));
        }
    }

    /** Un commento SSE ogni 25 secondi tiene aperte le connessioni attraverso proxy e nginx. */
    @Scheduled(fixedRate = 25_000, initialDelay = 25_000)
    public void heartbeat() {
        emitters.forEach((userId, set) -> set.forEach(e -> send(userId, e, SseEmitter.event().comment("ping"))));
    }

    private void send(Long userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
        try {
            emitter.send(event);
        } catch (IOException | IllegalStateException e) {
            log.debug("SSE connection of user {} closed", userId);
            remove(userId, emitter);
        }
    }

    private void remove(Long userId, SseEmitter emitter) {
        emitters.computeIfPresent(userId, (id, set) -> {
            set.remove(emitter);
            return set.isEmpty() ? null : set;
        });
    }
}
