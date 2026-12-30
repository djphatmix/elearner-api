package ls.co.elearner.learner.mapper;

import ls.co.elearner.grade.entity.Group;
import ls.co.elearner.learner.dto.CreateLearnerRequest;
import ls.co.elearner.learner.dto.LearnerListItemResponse;
import ls.co.elearner.learner.dto.LearnerResponse;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.profile.entity.Profile;
import org.springframework.data.domain.Page;

import java.util.List;

public final class LearnerMapper {

    private LearnerMapper() {
    }

    public static Learner toLearner(CreateLearnerRequest createLearnerRequest, Profile profile,
                                    Group group) {
        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setGender(createLearnerRequest.gender());
        learner.setDateOfBirth(createLearnerRequest.dateOfBirth());
        learner.setGroup(group);
        return learner;
    }

    public static LearnerListItemResponse toListItemResponse(Learner learner) {
        return new LearnerListItemResponse(
                learner.getId(),
                learner.getProfile().getId(),
                learner.getProfile().getAccount().getId(),
                learner.getProfile().getFirstName(),
                learner.getProfile().getLastName(),
                learner.getProfile().getEmailAddress(),
                learner.getProfile().getContactNumber(),
                learner.getGender(),
                learner.getDateOfBirth(),
                learner.getGroup() == null ? null : learner.getGroup().getId(),
                learner.getGroup() == null ? null : learner.getGroup().getName(),
                learner.getGroup() == null ? null : learner.getGroup().getGrade().getId(),
                learner.getGroup() == null ? null : learner.getGroup().getGrade().getName(),
                learner.getCreatedAt(),
                learner.getCreatedBy(),
                learner.getStudentNumber(),
                learner.getProfile().getIdentificationType(),
                learner.getProfile().getIdentificationNumber()
        );
    }

    public static LearnerResponse toResponse(Page<Learner> page) {
        List<LearnerListItemResponse> learners = page.getContent().stream()
                .map(LearnerMapper::toListItemResponse)
                .toList();
        return new LearnerResponse(learners, page.getTotalElements(), page.getNumber(), page.getSize());
    }
}
