package ls.co.elearner.medicalrecord.dto;

import jakarta.validation.constraints.Size;
import ls.co.elearner.medicalrecord.entity.BloodType;

public record UpdateMedicalRecordRequest(
        BloodType bloodType,
        @Size(max = 1000) String allergies,
        @Size(max = 1000) String conditions,
        @Size(max = 1000) String medications,
        @Size(max = 2000) String notes,
        @Size(max = 120) String doctorName,
        @Size(max = 40) String doctorContactNumber,
        @Size(max = 120) String medicalAidScheme,
        @Size(max = 60) String medicalAidNumber
) {
}
