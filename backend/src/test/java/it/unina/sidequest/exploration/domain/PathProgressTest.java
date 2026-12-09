package it.unina.sidequest.exploration.domain;

import it.unina.sidequest.exploration.domain.PathProgress.Outcome;
import it.unina.sidequest.exploration.domain.PathProgress.StepInput;
import it.unina.sidequest.exploration.domain.PathProgress.StepState;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * evaluate(steps): stato di ogni tappa e progresso complessivo.
 *
 * <p>Ogni tappa e' scritta come prefisso facoltativo + esito: W = missione ritirata,
 * O = missione dell'utente; N = non iniziata, I = in corso, C = completata, F = fallita.
 * Classi coperte: percorso intatto, completamento parziale e totale, tappa in corso, fallita,
 * ritirata (completata prima o no), propria, completamento fuori ordine, nessuna tappa svolgibile.
 */
class PathProgressTest {

    private static List<StepInput> parse(String spec) {
        return Arrays.stream(spec.split(";")).map(token -> {
            boolean withdrawn = token.startsWith("W");
            boolean own = token.startsWith("O");
            Outcome outcome = switch (token.charAt(token.length() - 1)) {
                case 'I' -> Outcome.IN_PROGRESS;
                case 'C' -> Outcome.COMPLETED;
                case 'F' -> Outcome.FAILED;
                default -> Outcome.NOT_STARTED;
            };
            return new StepInput(!withdrawn, own, outcome);
        }).toList();
    }

    @ParameterizedTest(name = "[{0}] -> {1}")
    @CsvSource(delimiter = '|', value = {
            "N;N;N   | AVAILABLE,LOCKED,LOCKED       | 0 | 3 | 0    | false | false",
            "C;N;N   | COMPLETED,AVAILABLE,LOCKED    | 1 | 3 | 1    | false | false",
            "C;C;C   | COMPLETED,COMPLETED,COMPLETED | 3 | 3 |      | true  | false",
            "C;I;N   | COMPLETED,IN_PROGRESS,LOCKED  | 1 | 3 | 1    | false | false",
            "C;F;N   | COMPLETED,FAILED,LOCKED       | 1 | 3 | 1    | false | true",
            "WN;N    | WITHDRAWN,AVAILABLE           | 0 | 1 | 1    | false | false",
            "WC;N    | COMPLETED,AVAILABLE           | 1 | 2 | 1    | false | false",
            "C;WN    | COMPLETED,WITHDRAWN           | 1 | 1 |      | true  | false",
            "ON;N    | OWN,AVAILABLE                 | 0 | 1 | 1    | false | false",
            "N;WN;N  | AVAILABLE,WITHDRAWN,LOCKED    | 0 | 2 | 0    | false | false",
            "N;ON;N  | AVAILABLE,OWN,LOCKED          | 0 | 2 | 0    | false | false",
            "C;WN;N  | COMPLETED,WITHDRAWN,AVAILABLE | 1 | 2 | 2    | false | false",
            "N;C     | AVAILABLE,COMPLETED           | 1 | 2 | 0    | false | false",
            "WN;WN   | WITHDRAWN,WITHDRAWN           | 0 | 0 |      | false | false"
    })
    void statesAndProgress(String spec, String expectedStates, int completed, int countable, Integer next,
                           boolean pathCompleted, boolean blocked) {
        PathProgress progress = PathProgress.evaluate(parse(spec.trim()));

        assertThat(progress.states()).containsExactlyElementsOf(
                Arrays.stream(expectedStates.trim().split(",")).map(StepState::valueOf).toList());
        assertThat(progress.completed()).isEqualTo(completed);
        assertThat(progress.countable()).isEqualTo(countable);
        assertThat(progress.nextStep()).isEqualTo(next);
        assertThat(progress.pathCompleted()).isEqualTo(pathCompleted);
        assertThat(progress.blocked()).isEqualTo(blocked);
    }

    @ParameterizedTest(name = "{0} su {1} -> {2}%")
    @CsvSource({"0, 3, 0", "1, 3, 33", "2, 3, 67", "3, 3, 100", "0, 0, 0"})
    void percentIsRoundedAndSafeWithNoCountableSteps(int completed, int countable, int percent) {
        assertThat(new PathProgress(List.of(), completed, countable, null, false, false).percent()).isEqualTo(percent);
    }
}
