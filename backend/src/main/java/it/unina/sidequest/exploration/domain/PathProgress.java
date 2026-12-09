package it.unina.sidequest.exploration.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Progresso di un utente lungo un percorso (R19) e sblocco delle tappe.
 *
 * <p>Regola di sblocco (default della traccia): una tappa non ancora iniziata e' disponibile se e'
 * la prima o se la tappa precedente e' stata completata con successo. Le tappe che l'utente non
 * puo' svolgere per motivi non suoi (missione ritirata, missione creata da lui stesso) vengono
 * saltate: non bloccano la successiva e non entrano nel conteggio.
 */
public record PathProgress(List<StepState> states, int completed, int countable, Integer nextStep,
                           boolean pathCompleted, boolean blocked) {

    /** Esito dell'utente sulla missione di una tappa, ricavato dalle sue partecipazioni. */
    public enum Outcome {
        NOT_STARTED,
        IN_PROGRESS,
        COMPLETED,
        /** Non piu' completabile: tentativo fallito su una missione segreta (non si riprova, D9). */
        FAILED
    }

    /** Stato di una tappa per l'utente. */
    public enum StepState {
        COMPLETED,
        IN_PROGRESS,
        /** Sbloccata e non ancora iniziata. */
        AVAILABLE,
        /** La tappa precedente non e' ancora completata. */
        LOCKED,
        FAILED,
        /** La missione e' stata ritirata dal catalogo prima che l'utente la completasse: saltata. */
        WITHDRAWN,
        /** La missione e' dell'utente stesso, che non puo' accettarla: saltata. */
        OWN
    }

    /**
     * Dati di una tappa.
     *
     * @param missionAvailable la missione e' ancora pubblicata
     * @param ownMission       la missione e' stata creata dall'utente che guarda
     */
    public record StepInput(boolean missionAvailable, boolean ownMission, Outcome outcome) {
        public StepInput {
            Objects.requireNonNull(outcome, "outcome");
        }
    }

    public PathProgress {
        states = List.copyOf(states);
    }

    public static PathProgress evaluate(List<StepInput> steps) {
        Objects.requireNonNull(steps, "steps");
        List<StepState> states = new ArrayList<>(steps.size());
        // Le tappe saltate non contano per lo sblocco: decide l'ultima tappa svolgibile prima di questa.
        StepState previous = null;
        for (StepInput step : steps) {
            StepState state = stateOf(step, previous);
            states.add(state);
            if (!isSkipped(state)) {
                previous = state;
            }
        }
        int completed = (int) states.stream().filter(s -> s == StepState.COMPLETED).count();
        int countable = (int) states.stream().filter(s -> !isSkipped(s)).count();
        Integer next = null;
        for (int i = 0; i < states.size() && next == null; i++) {
            if (states.get(i) != StepState.COMPLETED && !isSkipped(states.get(i))) {
                next = i;
            }
        }
        boolean blocked = states.contains(StepState.FAILED);
        return new PathProgress(states, completed, countable, next, countable > 0 && completed == countable, blocked);
    }

    private static StepState stateOf(StepInput step, StepState previous) {
        if (step.outcome() == Outcome.COMPLETED) {
            return StepState.COMPLETED;
        }
        if (!step.missionAvailable()) {
            return StepState.WITHDRAWN;
        }
        if (step.ownMission()) {
            return StepState.OWN;
        }
        return switch (step.outcome()) {
            case IN_PROGRESS -> StepState.IN_PROGRESS;
            case FAILED -> StepState.FAILED;
            default -> previous == null || previous == StepState.COMPLETED
                    ? StepState.AVAILABLE
                    : StepState.LOCKED;
        };
    }

    private static boolean isSkipped(StepState state) {
        return state == StepState.WITHDRAWN || state == StepState.OWN;
    }

    /** Percentuale intera di completamento, 0 se il percorso non ha tappe svolgibili. */
    public int percent() {
        return countable == 0 ? 0 : Math.round(100f * completed / countable);
    }
}
