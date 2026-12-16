package ls.co.elearner.medicalrecord.service;

import ls.co.elearner.medicalrecord.dto.CreateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.dto.UpdateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.entity.MedicalRecord;

import java.util.Optional;

public interface MedicalRecordService {

    void addMedicalRecord(Long learnerId, CreateMedicalRecordRequest createMedicalRecordRequest);

    MedicalRecord getMedicalRecordByLearnerId(Long learnerId);

    Optional<MedicalRecord> findMedicalRecordByLearnerId(Long learnerId);

    void updateMedicalRecord(Long learnerId, UpdateMedicalRecordRequest updateMedicalRecordRequest);

    void deleteMedicalRecord(Long learnerId);
}
