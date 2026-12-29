package ls.co.elearner.classnote.dto;

public record UploadUrlRequest(
        Long groupId,
        Long subjectId,
        String fileName,
        String contentType
) {
}
