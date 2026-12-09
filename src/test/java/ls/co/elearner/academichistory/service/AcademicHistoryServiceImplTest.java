package ls.co.elearner.academichistory.service;

import ls.co.elearner.academichistory.dto.CreateAcademicHistoryRequest;
import ls.co.elearner.academichistory.dto.UpdateAcademicHistoryRequest;
import ls.co.elearner.academichistory.entity.AcademicHistory;
import ls.co.elearner.academichistory.repository.AcademicHistoryRepository;
import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AcademicHistoryServiceImplTest {

    @Mock
    private AcademicHistoryRepository academicHistoryRepository;

    @Mock
    private LearnerService learnerService;

    @InjectMocks
    private AcademicHistoryServiceImpl academicHistoryService;

    @Test
    void addAcademicHistoryThrowsWhenLearnerNotFound() {
        when(learnerService.getLearner(1L)).thenThrow(new ApiException("Learner with id 1 not found", HttpStatus.NOT_FOUND));

        CreateAcademicHistoryRequest request = new CreateAcademicHistoryRequest(
                "Sunrise Primary", "1 Main Road", "0821234567", "Grade 4", 72.5);

        ApiException exception = assertThrows(ApiException.class,
                () -> academicHistoryService.addAcademicHistory(1L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        verify(academicHistoryRepository, never()).save(any(AcademicHistory.class));
    }

    @Test
    void addAcademicHistoryRejectsDuplicateForLearner() {
        Learner learner = new Learner();
        when(learnerService.getLearner(1L)).thenReturn(learner);
        when(academicHistoryRepository.findByLearnerId(any())).thenReturn(Optional.of(new AcademicHistory()));

        CreateAcademicHistoryRequest request = new CreateAcademicHistoryRequest(null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> academicHistoryService.addAcademicHistory(1L, request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(academicHistoryRepository, never()).save(any(AcademicHistory.class));
    }

    @Test
    void getAcademicHistoryByLearnerIdThrowsWhenNotFound() {
        when(academicHistoryRepository.findByLearnerId(99L)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class,
                () -> academicHistoryService.getAcademicHistoryByLearnerId(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void updateAcademicHistoryUpdatesOnlyProvidedFields() {
        AcademicHistory academicHistory = new AcademicHistory();
        academicHistory.setPreviousSchoolName("Sunrise Primary");
        when(academicHistoryRepository.findByLearnerId(1L)).thenReturn(Optional.of(academicHistory));

        UpdateAcademicHistoryRequest request = new UpdateAcademicHistoryRequest(
                null, null, null, "Grade 5", null);

        academicHistoryService.updateAcademicHistory(1L, request);

        assertEquals("Sunrise Primary", academicHistory.getPreviousSchoolName());
        assertEquals("Grade 5", academicHistory.getLastGradeAttended());
        verify(academicHistoryRepository).save(academicHistory);
    }

    @Test
    void deleteAcademicHistoryRemovesRecord() {
        AcademicHistory academicHistory = new AcademicHistory();
        when(academicHistoryRepository.findByLearnerId(5L)).thenReturn(Optional.of(academicHistory));

        academicHistoryService.deleteAcademicHistory(5L);

        verify(academicHistoryRepository).delete(academicHistory);
    }
}
