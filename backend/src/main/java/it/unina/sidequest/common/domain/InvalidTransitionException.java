package it.unina.sidequest.common.domain;

/** Tentativo di cambiare stato lungo una transizione non prevista dallo statechart. */
public class InvalidTransitionException extends DomainRuleException {

    public InvalidTransitionException(Enum<?> from, Enum<?> to) {
        super("INVALID_TRANSITION",
                "Transizione non consentita: " + from.name() + " -> " + to.name());
    }
}
