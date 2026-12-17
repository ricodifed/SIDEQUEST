package it.unina.sidequest.participation.domain.verification;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** matches(expected, given): confronto testuale con trim e senza distinzione maiuscole/minuscole. */
class AutoTextVerifierTest {

    @ParameterizedTest(name = "''{0}'' vs ''{1}'' -> {2}")
    @CsvSource(nullValues = "NULL", value = {
            "Napoli,        Napoli,          true",
            "Napoli,        NAPOLI,          true",
            "Napoli,        '  napoli  ',    true",
            "Castel Nuovo,  castel nuovo,    true",
            "Castel Nuovo,  castelnuovo,     false",
            "Castel Nuovo,  'castel  nuovo', false",
            "Napoli,        Napol,           false",
            "Napoli,        '',              false",
            "Napoli,        NULL,            false",
            "NULL,          Napoli,          false"
    })
    void comparesTrimmedCaseInsensitiveText(String expected, String given, boolean result) {
        assertThat(AutoTextVerifier.matches(expected, given)).isEqualTo(result);
    }
}
