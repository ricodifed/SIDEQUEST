package it.unina.sidequest.common.config;

import java.util.List;

/** Punto di estensione: un modulo opzionale (pacchetto) dichiara qui i propri endpoint GET consultabili senza login. */
public interface PublicEndpoints {

    List<String> publicGetPatterns();
}
