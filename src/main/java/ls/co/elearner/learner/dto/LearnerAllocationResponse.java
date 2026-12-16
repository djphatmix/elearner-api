package ls.co.elearner.learner.dto;

public record LearnerAllocationResponse(
        Long learnerId,
        Long groupId,
        Long gradeId
) {
}
