package ls.co.elearner.medicalrecord.repository;

import ls.co.elearner.medicalrecord.entity.MedicalRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    @EntityGraph(attributePaths = "learner")
    Optional<MedicalRecord> findByLearnerId(Long learnerId);

    @Query("select m.learner.id from MedicalRecord m "
            + "where m.learner.id in :learnerIds and m.conditions is not null and trim(m.conditions) <> ''")
    List<Long> findLearnerIdsWithConditions(@Param("learnerIds") Collection<Long> learnerIds);
}
