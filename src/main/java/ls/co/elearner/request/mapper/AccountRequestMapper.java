package ls.co.elearner.request.mapper;

import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.request.dto.RequestResponse;
import ls.co.elearner.request.entity.AccountRequest;

public final class AccountRequestMapper {

    private AccountRequestMapper() {
    }

    public static RequestResponse toResponse(AccountRequest accountRequest) {
        Learner learner = accountRequest.getLearner();
        return new RequestResponse(
                accountRequest.getId(),
                accountRequest.getKind(),
                accountRequest.getStatus(),
                accountRequest.getRequesterName(),
                accountRequest.getRequesterLogin(),
                accountRequest.getRole(),
                learnerName(learner),
                learnerClassLabel(learner),
                accountRequest.getRequestedAt(),
                accountRequest.getResolvedAt(),
                accountRequest.getRejectionReason(),
                learner == null ? null : learner.getId(),
                accountRequest.getTargetProfile() == null ? null : accountRequest.getTargetProfile().getId());
    }

    private static String learnerName(Learner learner) {
        if (learner == null) {
            return null;
        }
        return learner.getProfile().getFirstName() + " " + learner.getProfile().getLastName();
    }

    private static String learnerClassLabel(Learner learner) {
        if (learner == null || learner.getGroup() == null) {
            return null;
        }
        Group group = learner.getGroup();
        return group.getGrade().getName() + " " + group.getName();
    }
}
