package ls.co.elearner.grade.service;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GradeLevelParser {

    private static final Pattern ARABIC = Pattern.compile("^(?:grade|gr\\.?|g\\.?)?\\s*([1-7])$", Pattern.CASE_INSENSITIVE);
    private static final Pattern ROMAN = Pattern.compile("^(?:grade|gr\\.?)?\\s*(I{1,3}|IV|V|VI|VII)$", Pattern.CASE_INSENSITIVE);
    private static final Map<String, Integer> ROMAN_VALUES = Map.of("I", 1, "II", 2, "III", 3, "IV", 4, "V", 5, "VI", 6, "VII", 7);

    private GradeLevelParser() {
    }

    static Integer parse(String name) {
        if (name == null) {
            return null;
        }
        String trimmed = name.trim();
        Matcher arabic = ARABIC.matcher(trimmed);
        if (arabic.matches()) {
            return Integer.parseInt(arabic.group(1));
        }
        Matcher roman = ROMAN.matcher(trimmed);
        if (roman.matches()) {
            return ROMAN_VALUES.get(roman.group(1).toUpperCase(Locale.ROOT));
        }
        return null;
    }
}
