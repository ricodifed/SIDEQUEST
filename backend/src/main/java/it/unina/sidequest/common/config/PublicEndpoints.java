package it.unina.sidequest.common.config;

import java.util.List;

/**
 * Punto di estensione: un modulo opzionale (pacchetto) dichiara qui i propri endpoint GET
 * consultabili senza login. Cosi' la configurazione di sicurezza del nucleo non conosce i
 * pacchetti: li raccoglie tutti come bean di questo tipo.
 */
public interface PublicEndpoints {

    List<String> publicGetPatterns();
}
