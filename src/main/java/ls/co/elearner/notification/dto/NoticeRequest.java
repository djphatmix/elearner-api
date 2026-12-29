package ls.co.elearner.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NoticeRequest(
        @NotNull Audience audience,
        Long classId,
        @NotBlank @Size(max = 160) String title,
        @NotBlank String body) {

    public enum Audience { TEACHERS, CLASS, SCHOOL }
}
