package ls.co.elearner.nextofkin.mapper;

import ls.co.elearner.nextofkin.dto.NextOfKinResponse;
import ls.co.elearner.nextofkin.entity.NextOfKin;

import java.util.List;

public final class NextOfKinMapper {

    private NextOfKinMapper() {
    }

    public static NextOfKinResponse toResponse(NextOfKin nextOfKin) {
        return new NextOfKinResponse(
                nextOfKin.getId(),
                nextOfKin.getLearner().getId(),
                nextOfKin.getLearner().getProfile().getFirstName(),
                nextOfKin.getLearner().getProfile().getLastName(),
                nextOfKin.getFullName(),
                nextOfKin.getRelationship(),
                nextOfKin.getContactNumber(),
                nextOfKin.getAlternateContactNumber(),
                nextOfKin.getEmailAddress(),
                nextOfKin.getAddress()
        );
    }

    public static List<NextOfKinResponse> toResponseList(List<NextOfKin> nextOfKinList) {
        return nextOfKinList.stream().map(NextOfKinMapper::toResponse).toList();
    }
}
