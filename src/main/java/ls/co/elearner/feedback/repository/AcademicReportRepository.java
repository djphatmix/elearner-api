package ls.co.elearner.feedback.repository;

import ls.co.elearner.feedback.entity.AcademicReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AcademicReportRepository extends JpaRepository<AcademicReport, Long> {

    List<AcademicReport> findByLearnerIdOrderByCreatedAtDesc(Long learnerId);

    /**
     * Eagerly fetches the learner's profile and subject so callers can read them (e.g. to render a
     * PDF) without needing an open Hibernate session.
     */
    @Query("select r from AcademicReport r "
            + "join fetch r.learner l "
            + "join fetch l.profile "
            + "join fetch r.subject "
            + "where r.id = :reportId")
    Optional<AcademicReport> findByIdWithDetails(@Param("reportId") Long reportId);
}
