package ls.co.elearner.event.repository;

import ls.co.elearner.event.entity.Event;
import ls.co.elearner.event.enums.EventCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    Page<Event> findByAccountId(Long accountId, Pageable pageable);

    List<Event> findByAccountIdAndCategoryAndEndDateGreaterThanEqualAndStartDateLessThanEqual(
            Long accountId, EventCategory category, LocalDate from, LocalDate to);
}
