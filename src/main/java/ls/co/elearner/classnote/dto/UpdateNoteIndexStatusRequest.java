package ls.co.elearner.classnote.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateNoteIndexStatusRequest(
        @NotNull String status,
        String message
) {
}
