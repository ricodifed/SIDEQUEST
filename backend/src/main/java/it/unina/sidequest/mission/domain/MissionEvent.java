package it.unina.sidequest.mission.domain;

/** Evento di dominio di una missione, pubblicato al salvataggio dell'aggregato. */
public record MissionEvent(Long missionId, String missionTitle, Long authorId, MissionStatus status) {
}
