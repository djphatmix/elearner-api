package ls.co.elearner.nextofkin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ls.co.elearner.nextofkin.entity.NextOfKinRelationship;

public record CreateNextOfKinRequest(
        @NotBlank(message = "Full name is required") @Size(max = 160) String fullName,
        @NotNull(message = "Relationship is required") NextOfKinRelationship relationship,
        @NotBlank(message = "Contact number is required") @Size(max = 40) String contactNumber,
        @Size(max = 40) String alternateContactNumber,
        @Email @Size(max = 120) String emailAddress,
        @Size(max = 255) String address
) {
}
