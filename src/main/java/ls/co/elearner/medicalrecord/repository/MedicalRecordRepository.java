package ls.co.elearner.medicalrecord.repository;

import ls.co.elearner.medicalrecord.entity.MedicalRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    @EntityGraph(attributePaths = "learner")
    Optional<MedicalRecord> findByLearnerId(Long learnerId);
}
