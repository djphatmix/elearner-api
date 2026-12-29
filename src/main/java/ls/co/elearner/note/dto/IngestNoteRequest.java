package ls.co.elearner.note.dto;

/**
 * One note to ingest for a class and subject. `body` is the note text. `attachmentKey` is the S3 object key of an
 * optional txt, pdf, doc or docx file (uploaded directly to S3 by the browser), and `attachmentName` is its file name
 * (used for the extension). At least one of the two must be present. `classNoteId` is the saved class note this
 * content belongs to; the server loads it, checks the signed-in teacher wrote it, and takes the school, class,
 * subject and grade from it. The school, class, grade and subject fields sent by the browser are ignored.
 */
public record IngestNoteRequest(String schoolId, String classId, String classLabel, String gradeId, String gradeName,
                                Integer gradeLevel, String subjectId, String subjectName, String topic, String noteId,
                                String title, String authorName, String body, String attachmentKey, String attachmentName,
                                Long classNoteId) {
}
