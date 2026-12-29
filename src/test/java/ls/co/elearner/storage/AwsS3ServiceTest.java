package ls.co.elearner.storage;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class AwsS3ServiceTest {

    @Test
    void buildAttachmentKeyNestsBySchoolSubjectGradeAndClass() {
        String key = AwsS3Service.buildAttachmentKey("SCH123", "Mathematics", "Grade 3", "Grade 3 A", "Notes.pdf");

        assertTrue(key.startsWith("sch123/mathematics/grade-3/grade-3-a/"), key);
        assertTrue(key.endsWith("-notes.pdf"), key);
    }

    @Test
    void buildAttachmentKeyUsesFallbacksForMissingSegments() {
        String key = AwsS3Service.buildAttachmentKey(null, " ", null, null, null);

        assertTrue(key.startsWith("school/subject/grade/class/"), key);
        assertFalse(key.contains("//"), key);
        assertEquals(5, key.split("/").length);
    }

    @Test
    void folderPrefixSanitizesEachSegment() {
        String prefix = AwsS3Service.folderPrefix("SCH 123", "Life Sciences!", "Grade 3", "Class  A");

        assertEquals("sch-123/life-sciences/grade-3/class-a/", prefix);
    }
}
