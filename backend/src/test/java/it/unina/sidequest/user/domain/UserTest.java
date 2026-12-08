package it.unina.sidequest.user.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class UserTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");

    @ParameterizedTest
    @CsvSource({
            "Mario@Example.COM, mario@example.com",
            "'  mario@example.com  ', mario@example.com",
            "mario@example.com, mario@example.com"
    })
    void emailIsNormalizedToTrimmedLowercase(String input, String expected) {
        assertThat(new User(input, "mario", "hash", Role.USER, NOW).getEmail()).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void blankNicknameIsRejected(String nickname) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new User("a@b.it", nickname, "hash", Role.USER, NOW));
    }

    @Test
    void updateProfileTurnsBlankOptionalFieldsIntoNull() {
        User user = new User("a@b.it", "mario", "hash", Role.USER, NOW);
        Instant later = NOW.plusSeconds(60);

        user.updateProfile("  luigi ", " ", "Rossi", "", later);

        assertThat(user.getNickname()).isEqualTo("luigi");
        assertThat(user.getFirstName()).isNull();
        assertThat(user.getLastName()).isEqualTo("Rossi");
        assertThat(user.getBio()).isNull();
        assertThat(user.getUpdatedAt()).isEqualTo(later);
    }
}
