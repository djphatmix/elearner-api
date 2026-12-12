package ls.co.elearner.profile.dto;

import jakarta.validation.constraints.NotNull;
import ls.co.elearner.account.enums.AccountStatus;

public record UpdateProfileStatusRequest(
        @NotNull(message = "The status is required")
        AccountStatus status
) {
}
