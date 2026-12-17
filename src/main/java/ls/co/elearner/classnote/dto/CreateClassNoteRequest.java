package ls.co.elearner.classnote.dto;

import jakarta.validation.constraints.NotNull;

public record CreateClassNoteRequest(
        @NotNull Long groupId,
        @NotNull Long subjectId,
        String topic,
        String title,
        String body,
        NoteAttachmentDto attachment,
        Boolean indexing
) {
}
