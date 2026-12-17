package ls.co.elearner.classnote.dto;

import java.time.Instant;

public record ClassNoteResponse(
        Long id,
        String title,
        String body,
        NoteAttachmentDto attachment,
        Long subjectId,
        String subjectName,
        String topic,
        String indexStatus,
        String indexMessage,
        String authorName,
        Instant createdAt,
        boolean mine
) {
}
