package ls.co.elearner.classnote.dto;

public record NoteAttachmentDto(
        String kind,
        String url,
        String name,
        String type,
        Long size,
        String key,
        String dataUrl
) {
}
