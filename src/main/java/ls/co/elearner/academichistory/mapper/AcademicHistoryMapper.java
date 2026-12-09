package ls.co.elearner.academichistory.mapper;

import ls.co.elearner.academichistory.dto.AcademicHistoryResponse;
import ls.co.elearner.academichistory.dto.CreateAcademicHistoryRequest;
import ls.co.elearner.academichistory.entity.AcademicHistory;
import ls.co.elearner.learner.entity.Learner;

import java.time.Instant;

public final class AcademicHistoryMapper {

    private AcademicHistoryMapper() {
    }

    public static AcademicHistory toEntity(CreateAcademicHistoryRequest createAcademicHistoryRequest, Learner learner) {
        AcademicHistory academicHistory = new AcademicHistory();
        academicHistory.setLearner(learner);
        academicHistory.setPreviousSchoolName(createAcademicHistoryRequest.previousSchoolName());
        academicHistory.setPreviousSchoolAddress(createAcademicHistoryRequest.previousSchoolAddress());
        academicHistory.setPreviousSchoolContactNumber(createAcademicHistoryRequest.previousSchoolContactNumber());
        academicHistory.setLastGradeAttended(createAcademicHistoryRequest.lastGradeAttended());
        academicHistory.setAcademicAverage(createAcademicHistoryRequest.academicAverage());
        academicHistory.setUpdatedAt(Instant.now());
        return academicHistory;
    }

    public static AcademicHistoryResponse toResponse(AcademicHistory academicHistory) {
        return new AcademicHistoryResponse(
                academicHistory.getId(),
                academicHistory.getLearner().getId(),
                academicHistory.getPreviousSchoolName(),
                academicHistory.getPreviousSchoolAddress(),
                academicHistory.getPreviousSchoolContactNumber(),
                academicHistory.getLastGradeAttended(),
                academicHistory.getAcademicAverage(),
                academicHistory.getUpdatedAt()
        );
    }
}
