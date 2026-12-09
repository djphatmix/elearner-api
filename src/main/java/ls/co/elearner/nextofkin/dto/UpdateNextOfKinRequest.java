package ls.co.elearner.nextofkin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import ls.co.elearner.nextofkin.entity.NextOfKinRelationship;

public record UpdateNextOfKinRequest(
        @Size(max = 160) String fullName,
        NextOfKinRelationship relationship,
        @Size(max = 40) String contactNumber,
        @Size(max = 40) String alternateContactNumber,
        @Email @Size(max = 120) String emailAddress,
        @Size(max = 255) String address
) {
}
