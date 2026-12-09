package ls.co.elearner.medicalrecord.mapper;

import ls.co.elearner.medicalrecord.dto.MedicalRecordResponse;
import ls.co.elearner.medicalrecord.entity.MedicalRecord;

public final class MedicalRecordMapper {

    private MedicalRecordMapper() {
    }

    public static MedicalRecordResponse toResponse(MedicalRecord medicalRecord) {
        return new MedicalRecordResponse(
                medicalRecord.getId(),
                medicalRecord.getLearner().getId(),
                medicalRecord.getBloodType(),
                medicalRecord.getAllergies(),
                medicalRecord.getConditions(),
                medicalRecord.getMedications(),
                medicalRecord.getNotes(),
                medicalRecord.getDoctorName(),
                medicalRecord.getDoctorContactNumber(),
                medicalRecord.getMedicalAidScheme(),
                medicalRecord.getMedicalAidNumber(),
                medicalRecord.getUpdatedAt()
        );
    }
}
