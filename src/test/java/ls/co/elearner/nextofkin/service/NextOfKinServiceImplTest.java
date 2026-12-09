package ls.co.elearner.nextofkin.service;

import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.nextofkin.dto.CreateNextOfKinRequest;
import ls.co.elearner.nextofkin.dto.UpdateNextOfKinRequest;
import ls.co.elearner.nextofkin.entity.NextOfKin;
import ls.co.elearner.nextofkin.entity.NextOfKinRelationship;
import ls.co.elearner.nextofkin.repository.NextOfKinRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NextOfKinServiceImplTest {

    @Mock
    private NextOfKinRepository nextOfKinRepository;

    @Mock
    private LearnerService learnerService;

    @InjectMocks
    private NextOfKinServiceImpl nextOfKinService;

    @Test
    void addNextOfKinThrowsWhenLearnerNotFound() {
        when(learnerService.getLearner(1L)).thenThrow(new ApiException("Learner with id 1 not found", HttpStatus.NOT_FOUND));

        CreateNextOfKinRequest request = new CreateNextOfKinRequest(
                "Jane Doe", NextOfKinRelationship.MOTHER, "0821234567", null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> nextOfKinService.addNextOfKin(1L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        verify(nextOfKinRepository, never()).save(any(NextOfKin.class));
    }

    @Test
    void addNextOfKinAllowsMultipleContactsForSameLearner() {
        Learner learner = new Learner();
        when(learnerService.getLearner(1L)).thenReturn(learner);

        CreateNextOfKinRequest request = new CreateNextOfKinRequest(
                "Jane Doe", NextOfKinRelationship.MOTHER, "0821234567", null, null, null);

        nextOfKinService.addNextOfKin(1L, request);
        nextOfKinService.addNextOfKin(1L, request);

        verify(nextOfKinRepository, org.mockito.Mockito.times(2)).save(any(NextOfKin.class));
    }

    @Test
    void listNextOfKinReturnsAllContactsForLearner() {
        NextOfKin kin = new NextOfKin();
        when(nextOfKinRepository.findByLearnerId(1L)).thenReturn(List.of(kin));

        List<NextOfKin> result = nextOfKinService.listNextOfKin(1L);

        assertEquals(1, result.size());
    }

    @Test
    void updateNextOfKinThrowsWhenContactBelongsToDifferentLearner() {
        Learner otherLearner = new Learner();
        otherLearner.setId(2L);
        NextOfKin kin = new NextOfKin();
        kin.setLearner(otherLearner);
        when(nextOfKinRepository.findById(10L)).thenReturn(Optional.of(kin));

        UpdateNextOfKinRequest request = new UpdateNextOfKinRequest(
                "New Name", null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> nextOfKinService.updateNextOfKin(1L, 10L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void deleteNextOfKinRemovesContact() {
        Learner learner = new Learner();
        learner.setId(1L);
        NextOfKin kin = new NextOfKin();
        kin.setLearner(learner);
        when(nextOfKinRepository.findById(10L)).thenReturn(Optional.of(kin));

        nextOfKinService.deleteNextOfKin(1L, 10L);

        verify(nextOfKinRepository).delete(kin);
    }
}
