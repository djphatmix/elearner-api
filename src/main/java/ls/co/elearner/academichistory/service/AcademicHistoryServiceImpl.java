package ls.co.elearner.academichistory.service;

import ls.co.elearner.academichistory.dto.CreateAcademicHistoryRequest;
import ls.co.elearner.academichistory.dto.UpdateAcademicHistoryRequest;
import ls.co.elearner.academichistory.entity.AcademicHistory;
import ls.co.elearner.academichistory.mapper.AcademicHistoryMapper;
import ls.co.elearner.academichistory.repository.AcademicHistoryRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class AcademicHistoryServiceImpl implements AcademicHistoryService {

    private final AcademicHistoryRepository academicHistoryRepository;
    private final LearnerService learnerService;

    public AcademicHistoryServiceImpl(AcademicHistoryRepository academicHistoryRepository,
                                      LearnerService learnerService) {
        this.academicHistoryRepository = academicHistoryRepository;
        this.learnerService = learnerService;
    }

    @Override
    @Transactional
    public void addAcademicHistory(Long learnerId, CreateAcademicHistoryRequest createAcademicHistoryRequest) {
        Learner learner = learnerService.getLearner(learnerId);

        if (academicHistoryRepository.findByLearnerId(learner.getId()).isPresent()) {
            throw new ApiException("Learner already has an academic history", HttpStatus.CONFLICT);
        }

        AcademicHistory academicHistory = AcademicHistoryMapper.toEntity(createAcademicHistoryRequest, learner);

        academicHistoryRepository.save(academicHistory);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AcademicHistory> findAcademicHistoryByLearnerId(Long learnerId) {
        return academicHistoryRepository.findByLearnerId(learnerId);
    }

    @Override
    @Transactional(readOnly = true)
    public AcademicHistory getAcademicHistoryByLearnerId(Long learnerId) {
        return academicHistoryRepository.findByLearnerId(learnerId)
                .orElseThrow(() -> new ApiException(
                        "Academic history for learner with id " + learnerId + " not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional
    public void updateAcademicHistory(Long learnerId, UpdateAcademicHistoryRequest updateAcademicHistoryRequest) {
        AcademicHistory academicHistory = getAcademicHistoryByLearnerId(learnerId);

        if (updateAcademicHistoryRequest.previousSchoolName() != null) {
            academicHistory.setPreviousSchoolName(updateAcademicHistoryRequest.previousSchoolName());
        }
        if (updateAcademicHistoryRequest.previousSchoolAddress() != null) {
            academicHistory.setPreviousSchoolAddress(updateAcademicHistoryRequest.previousSchoolAddress());
        }
        if (updateAcademicHistoryRequest.previousSchoolContactNumber() != null) {
            academicHistory.setPreviousSchoolContactNumber(updateAcademicHistoryRequest.previousSchoolContactNumber());
        }
        if (updateAcademicHistoryRequest.lastGradeAttended() != null) {
            academicHistory.setLastGradeAttended(updateAcademicHistoryRequest.lastGradeAttended());
        }
        if (updateAcademicHistoryRequest.academicAverage() != null) {
            academicHistory.setAcademicAverage(updateAcademicHistoryRequest.academicAverage());
        }
        academicHistory.setUpdatedAt(Instant.now());

        academicHistoryRepository.save(academicHistory);
    }

    @Override
    @Transactional
    public void deleteAcademicHistory(Long learnerId) {
        AcademicHistory academicHistory = getAcademicHistoryByLearnerId(learnerId);
        academicHistoryRepository.delete(academicHistory);
    }
}
