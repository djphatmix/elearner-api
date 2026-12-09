package ls.co.elearner.medicalrecord.dto;

import ls.co.elearner.medicalrecord.entity.BloodType;

import java.time.Instant;

public record MedicalRecordResponse(
        Long id,
        Long learnerId,
        BloodType bloodType,
        String allergies,
        String conditions,
        String medications,
        String notes,
        String doctorName,
        String doctorContactNumber,
        String medicalAidScheme,
        String medicalAidNumber,
        Instant updatedAt
) {
}
