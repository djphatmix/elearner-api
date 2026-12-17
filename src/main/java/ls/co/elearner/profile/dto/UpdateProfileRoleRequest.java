package ls.co.elearner.profile.dto;

import jakarta.validation.constraints.NotNull;
import ls.co.elearner.profile.enums.Role;

public record UpdateProfileRoleRequest(
        @NotNull(message = "The role is required")
        Role role
) {
}
