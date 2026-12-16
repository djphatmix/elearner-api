package ls.co.elearner.period.repository;

import java.time.LocalTime;
import ls.co.elearner.period.entity.Period;
import ls.co.elearner.period.entity.PeriodType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PeriodRepository extends JpaRepository<Period, Long> {

    List<Period> findByAccountId(Long accountId, Sort sort);

    Optional<Period> findByIdAndAccountId(Long id, Long accountId);

    long countByAccountIdAndPeriodType(Long accountId, PeriodType periodType);

    @Query("select count(p) > 0 from Period p where p.accountId = :accountId "
            + "and p.startTime < :endTime and :startTime < p.endTime")
    boolean existsOverlapping(@Param("accountId") Long accountId,
                              @Param("startTime") LocalTime startTime,
                              @Param("endTime") LocalTime endTime);

    @Query("select count(p) > 0 from Period p where p.accountId = :accountId and p.id <> :id "
            + "and p.startTime < :endTime and :startTime < p.endTime")
    boolean existsOverlappingExcludingId(@Param("accountId") Long accountId,
                                         @Param("id") Long id,
                                         @Param("startTime") LocalTime startTime,
                                         @Param("endTime") LocalTime endTime);
}
