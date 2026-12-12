package ls.co.elearner.term.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ls.co.elearner.term.entity.Term;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TermRepository extends JpaRepository<Term, Long> {

    List<Term> findByAccountId(Long accountId, Sort sort);

    List<Term> findByAccountIdAndYear(Long accountId, Integer year, Sort sort);

    @Query("select count(t) > 0 from Term t where t.accountId = :accountId and t.year = :year "
            + "and t.startDate < :endDate and :startDate < t.endDate "
            + "and (:excludeId is null or t.id <> :excludeId)")
    boolean existsOverlapping(@Param("accountId") Long accountId,
                              @Param("year") Integer year,
                              @Param("startDate") LocalDate startDate,
                              @Param("endDate") LocalDateTime endDate,
                              @Param("excludeId") Long excludeId);
}
