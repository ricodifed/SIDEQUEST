package it.unina.sidequest.common.domain;

/**
 * Violazione di una regola di dominio (per esempio "non puoi accettare la tua missione").
 * Il codice e' stabile e leggibile dal front-end; il messaggio e' per le persone.
 */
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
