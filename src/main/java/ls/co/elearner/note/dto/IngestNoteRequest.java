package ls.co.elearner.note.dto;

import org.springframework.web.multipart.MultipartFile;

/**
 * One note to ingest for a class and subject. `body` is the note text, `file` is an optional txt, pdf, doc or
 * docx upload, and at least one of the two must be present. `noteId` replaces any earlier content of the same note.
 */
public record IngestNoteRequest(String schoolId, String classId, String classLabel, String gradeId, String gradeName,
                                Integer gradeLevel, String subjectId, String subjectName, String topic, String noteId,
                                String title, String authorName, String body, MultipartFile file) {
}
