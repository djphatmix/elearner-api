package ls.co.elearner.grade.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class GradeLevelParserTest {

    @ParameterizedTest
    @CsvSource({
            "Grade 1, 1",
            "Grade 7, 7",
            "grade 4, 4",
            "Gr 6, 6",
            "Gr. 3, 3",
            "G5, 5",
            "6, 6",
            "  Grade 2  , 2",
            "Grade IV, 4",
            "gr vii, 7",
            "I, 1",
            "III, 3",
            "vi, 6"
    })
    void parsesLevelFromCommonNamings(String name, int expected) {
        assertEquals(expected, GradeLevelParser.parse(name));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Grade 0", "Grade 8", "Grade 12", "Reception", "Class A", "Grade", "Grade VIII", "IIII", "Grade 3A"})
    void returnsNullForUnparseableNames(String name) {
        assertNull(GradeLevelParser.parse(name));
    }

    @ParameterizedTest
    @NullAndEmptySource
    void returnsNullForBlankInput(String name) {
        assertNull(GradeLevelParser.parse(name));
    }

    @Test
    void returnsNullForNull() {
        assertNull(GradeLevelParser.parse(null));
    }
}
