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
                                    String admissionNumber, Group group) {
        Learner learner = new Learner();
        learner.setProfile(profile);
        learner.setAdmissionNumber(admissionNumber);
        learner.setGender(createLearnerRequest.gender());
        learner.setDateOfBirth(createLearnerRequest.dateOfBirth());
        learner.setPhoto(blankToNull(createLearnerRequest.photo()));
        learner.setGroup(group);
        return learner;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public static LearnerListItemResponse toListItemResponse(Learner learner) {
        return new LearnerListItemResponse(
                learner.getId(),
                learner.getProfile().getId(),
                learner.getProfile().getAccount().getId(),
                learner.getAdmissionNumber(),
                learner.getProfile().getFirstName(),
                learner.getProfile().getLastName(),
                learner.getProfile().getEmailAddress(),
                learner.getProfile().getContactNumber(),
                learner.getGender(),
                learner.getDateOfBirth(),
                learner.getPhoto(),
                learner.getGroup() == null ? null : learner.getGroup().getId(),
                learner.getGroup() == null ? null : learner.getGroup().getName(),
                learner.getGroup() == null ? null : learner.getGroup().getGrade().getName()
        );
    }

    public static LearnerResponse toResponse(Page<Learner> page) {
        List<LearnerListItemResponse> learners = page.getContent().stream()
                .map(LearnerMapper::toListItemResponse)
                .toList();
        return new LearnerResponse(learners, page.getTotalElements(), page.getNumber(), page.getSize());
    }
}
