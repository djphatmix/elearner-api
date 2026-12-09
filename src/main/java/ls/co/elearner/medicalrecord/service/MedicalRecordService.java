package ls.co.elearner.medicalrecord.service;

import ls.co.elearner.medicalrecord.dto.CreateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.dto.UpdateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.entity.MedicalRecord;

public interface MedicalRecordService {

    void addMedicalRecord(Long learnerId, CreateMedicalRecordRequest createMedicalRecordRequest);

    MedicalRecord getMedicalRecordByLearnerId(Long learnerId);

    void updateMedicalRecord(Long learnerId, UpdateMedicalRecordRequest updateMedicalRecordRequest);

    void deleteMedicalRecord(Long learnerId);
}
