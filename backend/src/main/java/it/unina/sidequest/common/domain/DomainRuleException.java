package it.unina.sidequest.common.domain;

/** Violazione di una regola di dominio (per esempio "non puoi accettare la tua missione"). */
public class DomainRuleException extends RuntimeException {

    private final String code;

    public DomainRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
