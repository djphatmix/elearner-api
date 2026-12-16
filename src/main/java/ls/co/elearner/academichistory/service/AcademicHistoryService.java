package ls.co.elearner.academichistory.service;

import ls.co.elearner.academichistory.dto.CreateAcademicHistoryRequest;
import ls.co.elearner.academichistory.dto.UpdateAcademicHistoryRequest;
import ls.co.elearner.academichistory.entity.AcademicHistory;

import java.util.Optional;

public interface AcademicHistoryService {

    void addAcademicHistory(Long learnerId, CreateAcademicHistoryRequest createAcademicHistoryRequest);

    AcademicHistory getAcademicHistoryByLearnerId(Long learnerId);

    Optional<AcademicHistory> findAcademicHistoryByLearnerId(Long learnerId);

    void updateAcademicHistory(Long learnerId, UpdateAcademicHistoryRequest updateAcademicHistoryRequest);

    void deleteAcademicHistory(Long learnerId);
}
