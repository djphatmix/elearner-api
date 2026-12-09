package ls.co.elearner.utils;

import ls.co.elearner.exception.IngestException;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Validation and cleaning shared by the notes and quiz features. Every value that reaches the script passes through here. */
public final class IngestInputs {

    public static final int MAXIMUM_TOPIC_LENGTH = 80;
    public static final int MAXIMUM_GRADE_LEVEL = 100;

    private static final Pattern IDENTIFIER_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final int MAXIMUM_TAIL_LENGTH = 2000;

    private IngestInputs() {
    }

    public static void requireIdentifier(String fieldName, String identifierValue) {
        if (identifierValue == null || !IDENTIFIER_PATTERN.matcher(identifierValue).matches()) {
            throw badRequest(fieldName + " must be 1 to 64 letters, digits, dashes or underscores");
        }
    }

    /** A grade level is the grade's place in the school's grade order, from 1 (lowest). */
    public static int requireGradeLevel(Integer gradeLevelValue) {
        if (gradeLevelValue == null || gradeLevelValue < 1 || gradeLevelValue > MAXIMUM_GRADE_LEVEL) {
            throw badRequest("gradeLevel must be a whole number from 1 to " + MAXIMUM_GRADE_LEVEL);
        }
        return gradeLevelValue;
    }

    /** A topic such as "Comprehension training": control characters removed, spaces collapsed, 1 to 80 characters. */
    public static String cleanTopicName(String topicValue) {
        String cleanedTopic = topicValue == null ? "" : topicValue.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
        if (cleanedTopic.isEmpty()) {
            throw badRequest("Topic is required");
        }
        if (cleanedTopic.length() > MAXIMUM_TOPIC_LENGTH) {
            throw badRequest("Topic must be " + MAXIMUM_TOPIC_LENGTH + " characters or fewer");
        }
        return cleanedTopic;
    }

    /** Drops control characters (they cannot be passed on a command line) and trims to a length. */
    public static String cleanText(String textValue, int maximumLength) {
        if (textValue == null) {
            return "";
        }
        String cleanedText = textValue.replaceAll("\\p{Cntrl}", " ").strip();
        return cleanedText.length() > maximumLength ? cleanedText.substring(0, maximumLength) : cleanedText;
    }

    public static IngestException badRequest(String message) {
        return new IngestException(HttpStatus.BAD_REQUEST, message);
    }

    public static String tailOfText(String text) {
        return text.length() <= MAXIMUM_TAIL_LENGTH ? text : text.substring(text.length() - MAXIMUM_TAIL_LENGTH);
    }

    /** Deletes a file or a directory tree. A leftover temporary file is not worth failing a request for. */
    public static void deleteRecursivelyQuietly(Path pathToDelete) {
        if (pathToDelete == null) {
            return;
        }
        try (Stream<Path> pathsToDelete = Files.walk(pathToDelete)) {
            pathsToDelete.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException ignoredException) {
            // Nothing to do here: the temporary files are cleaned up by the OS eventually.
        }
    }
}
