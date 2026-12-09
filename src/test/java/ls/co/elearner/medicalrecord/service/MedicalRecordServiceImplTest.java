package ls.co.elearner.medicalrecord.service;

import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.medicalrecord.dto.CreateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.dto.UpdateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.entity.BloodType;
import ls.co.elearner.medicalrecord.entity.MedicalRecord;
import ls.co.elearner.medicalrecord.repository.MedicalRecordRepository;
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
class MedicalRecordServiceImplTest {

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private LearnerService learnerService;

    @InjectMocks
    private MedicalRecordServiceImpl medicalRecordService;

    @Test
    void addMedicalRecordThrowsWhenLearnerNotFound() {
        when(learnerService.getLearner(1L)).thenThrow(new ApiException("Learner with id 1 not found", HttpStatus.NOT_FOUND));

        CreateMedicalRecordRequest request = new CreateMedicalRecordRequest(
                BloodType.O_POSITIVE, "Peanuts", null, null, null, "Dr Smith", "0821234567", null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> medicalRecordService.addMedicalRecord(1L, request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        verify(medicalRecordRepository, never()).save(any(MedicalRecord.class));
    }

    @Test
    void addMedicalRecordRejectsDuplicateForLearner() {
        Learner learner = new Learner();
        when(learnerService.getLearner(1L)).thenReturn(learner);
        when(medicalRecordRepository.findByLearnerId(any())).thenReturn(Optional.of(new MedicalRecord()));

        CreateMedicalRecordRequest request = new CreateMedicalRecordRequest(
                BloodType.O_POSITIVE, null, null, null, null, null, null, null, null);

        ApiException exception = assertThrows(ApiException.class,
                () -> medicalRecordService.addMedicalRecord(1L, request));

        assertEquals(HttpStatus.CONFLICT, exception.getHttpStatus());
        verify(medicalRecordRepository, never()).save(any(MedicalRecord.class));
    }

    @Test
    void getMedicalRecordByLearnerIdThrowsWhenNotFound() {
        when(medicalRecordRepository.findByLearnerId(99L)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class,
                () -> medicalRecordService.getMedicalRecordByLearnerId(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
    }

    @Test
    void updateMedicalRecordUpdatesOnlyProvidedFields() {
        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setAllergies("Peanuts");
        when(medicalRecordRepository.findByLearnerId(1L)).thenReturn(Optional.of(medicalRecord));

        UpdateMedicalRecordRequest request = new UpdateMedicalRecordRequest(
                null, null, "Asthma", null, null, null, null, null, null);

        medicalRecordService.updateMedicalRecord(1L, request);

        assertEquals("Peanuts", medicalRecord.getAllergies());
        assertEquals("Asthma", medicalRecord.getConditions());
        verify(medicalRecordRepository).save(medicalRecord);
    }

    @Test
    void deleteMedicalRecordRemovesRecord() {
        MedicalRecord medicalRecord = new MedicalRecord();
        when(medicalRecordRepository.findByLearnerId(5L)).thenReturn(Optional.of(medicalRecord));

        medicalRecordService.deleteMedicalRecord(5L);

        verify(medicalRecordRepository).delete(medicalRecord);
    }
}
