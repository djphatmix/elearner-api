package ls.co.elearner.nextofkin.dto;

import ls.co.elearner.nextofkin.entity.NextOfKinRelationship;

public record NextOfKinResponse(
        Long id,
        Long learnerId,
        String learnerFirstName,
        String learnerLastName,
        String fullName,
        NextOfKinRelationship relationship,
        String contactNumber,
        String alternateContactNumber,
        String emailAddress,
        String address
) {
}
