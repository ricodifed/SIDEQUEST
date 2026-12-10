package it.unina.sidequest.common.domain;

/** Tentativo di cambiare stato lungo una transizione non prevista dallo statechart. */
public class InvalidTransitionException extends DomainRuleException {

    private final transient Enum<?> from;
    private final transient Enum<?> to;

    public InvalidTransitionException(Enum<?> from, Enum<?> to) {
        super("INVALID_TRANSITION",
                "Operazione non possibile nello stato attuale: ricarica la pagina per vederlo");
        this.from = from;
        this.to = to;
    }

    /** Per i log: gli utenti leggono {@link #getMessage()}. */
    @Override
    public String toString() {
        return super.toString() + " [" + from + " -> " + to + "]";
    }
}
