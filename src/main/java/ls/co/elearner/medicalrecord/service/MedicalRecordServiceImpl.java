package ls.co.elearner.medicalrecord.service;

import ls.co.elearner.exception.ApiException;
import ls.co.elearner.learner.entity.Learner;
import ls.co.elearner.learner.service.LearnerService;
import ls.co.elearner.medicalrecord.dto.CreateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.dto.UpdateMedicalRecordRequest;
import ls.co.elearner.medicalrecord.entity.MedicalRecord;
import ls.co.elearner.medicalrecord.repository.MedicalRecordRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class MedicalRecordServiceImpl implements MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final LearnerService learnerService;

    public MedicalRecordServiceImpl(MedicalRecordRepository medicalRecordRepository,
                                     LearnerService learnerService) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.learnerService = learnerService;
    }

    @Override
    @Transactional
    public void addMedicalRecord(Long learnerId, CreateMedicalRecordRequest createMedicalRecordRequest) {
        Learner learner = learnerService.getLearner(learnerId);

        if (medicalRecordRepository.findByLearnerId(learner.getId()).isPresent()) {
            throw new ApiException("Learner already has a medical record", HttpStatus.CONFLICT);
        }

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setLearner(learner);
        medicalRecord.setBloodType(createMedicalRecordRequest.bloodType());
        medicalRecord.setAllergies(createMedicalRecordRequest.allergies());
        medicalRecord.setConditions(createMedicalRecordRequest.conditions());
        medicalRecord.setMedications(createMedicalRecordRequest.medications());
        medicalRecord.setNotes(createMedicalRecordRequest.notes());
        medicalRecord.setDoctorName(createMedicalRecordRequest.doctorName());
        medicalRecord.setDoctorContactNumber(createMedicalRecordRequest.doctorContactNumber());
        medicalRecord.setMedicalAidScheme(createMedicalRecordRequest.medicalAidScheme());
        medicalRecord.setMedicalAidNumber(createMedicalRecordRequest.medicalAidNumber());
        medicalRecord.setUpdatedAt(Instant.now());

        medicalRecordRepository.save(medicalRecord);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MedicalRecord> findMedicalRecordByLearnerId(Long learnerId) {
        return medicalRecordRepository.findByLearnerId(learnerId);
    }

    @Override
    @Transactional(readOnly = true)
    public MedicalRecord getMedicalRecordByLearnerId(Long learnerId) {
        return medicalRecordRepository.findByLearnerId(learnerId)
                .orElseThrow(() -> new ApiException(
                        "Medical record for learner with id " + learnerId + " not found", HttpStatus.NOT_FOUND));
    }

    @Override
    @Transactional
    public void updateMedicalRecord(Long learnerId, UpdateMedicalRecordRequest updateMedicalRecordRequest) {
        MedicalRecord medicalRecord = getMedicalRecordByLearnerId(learnerId);

        if (updateMedicalRecordRequest.bloodType() != null) {
            medicalRecord.setBloodType(updateMedicalRecordRequest.bloodType());
        }
        if (updateMedicalRecordRequest.allergies() != null) {
            medicalRecord.setAllergies(updateMedicalRecordRequest.allergies());
        }
        if (updateMedicalRecordRequest.conditions() != null) {
            medicalRecord.setConditions(updateMedicalRecordRequest.conditions());
        }
        if (updateMedicalRecordRequest.medications() != null) {
            medicalRecord.setMedications(updateMedicalRecordRequest.medications());
        }
        if (updateMedicalRecordRequest.notes() != null) {
            medicalRecord.setNotes(updateMedicalRecordRequest.notes());
        }
        if (updateMedicalRecordRequest.doctorName() != null) {
            medicalRecord.setDoctorName(updateMedicalRecordRequest.doctorName());
        }
        if (updateMedicalRecordRequest.doctorContactNumber() != null) {
            medicalRecord.setDoctorContactNumber(updateMedicalRecordRequest.doctorContactNumber());
        }
        if (updateMedicalRecordRequest.medicalAidScheme() != null) {
            medicalRecord.setMedicalAidScheme(updateMedicalRecordRequest.medicalAidScheme());
        }
        if (updateMedicalRecordRequest.medicalAidNumber() != null) {
            medicalRecord.setMedicalAidNumber(updateMedicalRecordRequest.medicalAidNumber());
        }
        medicalRecord.setUpdatedAt(Instant.now());

        medicalRecordRepository.save(medicalRecord);
    }

    @Override
    @Transactional
    public void deleteMedicalRecord(Long learnerId) {
        MedicalRecord medicalRecord = getMedicalRecordByLearnerId(learnerId);
        medicalRecordRepository.delete(medicalRecord);
    }
}
